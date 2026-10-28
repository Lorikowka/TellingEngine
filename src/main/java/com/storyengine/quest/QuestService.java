package com.storyengine.quest;

import com.storyengine.StoryEngineMod;
import com.storyengine.network.QuestNetworking;
import com.storyengine.player.IPlayerQuestData;
import com.storyengine.player.PlayerQuestDataCapability;
import com.storyengine.trigger.event.EventTriggerHooks;
import net.minecraft.server.level.ServerPlayer;

/** Server-thread quest transitions. State is committed before rewards and event callbacks. */
public final class QuestService {
    private QuestService() {}

    private static IPlayerQuestData data(ServerPlayer player) {
        return player == null ? null : player.getCapability(PlayerQuestDataCapability.QUEST_DATA).orElse(null);
    }

    public static boolean start(ServerPlayer player, String id) {
        IPlayerQuestData data = data(player);
        QuestData quest = StoryEngineMod.QUEST_MANAGER.getQuest(id).orElse(null);
        if (data == null || quest == null || data.getStatus(id) != QuestStatus.NOT_STARTED
                || !prerequisitesMet(data, quest)) return false;
        data.setStatus(id, QuestStatus.ACTIVE);
        changed(player);
        return true;
    }

    public static boolean completeTask(ServerPlayer player, String id, String taskId,
                                       boolean autoStart, boolean rewards) {
        IPlayerQuestData data = data(player);
        QuestData quest = StoryEngineMod.QUEST_MANAGER.getQuest(id).orElse(null);
        if (data == null || quest == null || quest.getTasks().stream().noneMatch(t -> taskId.equals(t.getId()))) return false;
        QuestStatus status = data.getStatus(id);
        if (status == QuestStatus.NOT_STARTED && autoStart && prerequisitesMet(data, quest)) {
            data.setStatus(id, QuestStatus.ACTIVE);
        }
        if (data.getStatus(id) != QuestStatus.ACTIVE || data.isTaskCompleted(id, taskId)) return false;
        data.completeTask(id, taskId);
        if (!finishIfReady(player, quest, data, rewards)) changed(player);
        return true;
    }

    /** Force-completion for operator commands/API; preserves the API's no-reward option. */
    public static boolean complete(ServerPlayer player, String id, boolean rewards) {
        IPlayerQuestData data = data(player);
        QuestData quest = StoryEngineMod.QUEST_MANAGER.getQuest(id).orElse(null);
        if (data == null || quest == null || data.getStatus(id) == QuestStatus.COMPLETED) return false;
        finish(player, quest, data, rewards);
        return true;
    }

    public static void progress(ServerPlayer player, QuestData quest, QuestTask task, int value, int goal) {
        IPlayerQuestData data = data(player);
        if (data == null || data.getStatus(quest.getId()) != QuestStatus.ACTIVE
                || data.isTaskCompleted(quest.getId(), task.getId())) return;
        value = Math.max(0, Math.min(value, goal));
        boolean updated = data.getTaskProgress(quest.getId(), task.getId()) != value;
        data.setTaskProgress(quest.getId(), task.getId(), value);
        if (value >= goal) {
            data.completeTask(quest.getId(), task.getId());
            updated = true;
        }
        if (updated && !finishIfReady(player, quest, data, true)) changed(player);
    }

    private static boolean finishIfReady(ServerPlayer player, QuestData quest, IPlayerQuestData data, boolean rewards) {
        if (quest.getTasks().isEmpty() || !quest.getTasks().stream()
                .allMatch(t -> data.isTaskCompleted(quest.getId(), t.getId()))) return false;
        finish(player, quest, data, rewards);
        return true;
    }

    private static boolean prerequisitesMet(IPlayerQuestData data, QuestData quest) {
        return quest.getPrerequisites().stream()
                .filter(id -> id != null && !id.isBlank())
                .allMatch(id -> data.getStatus(id) == QuestStatus.COMPLETED);
    }

    private static void finish(ServerPlayer player, QuestData quest, IPlayerQuestData data, boolean rewards) {
        data.setStatus(quest.getId(), QuestStatus.COMPLETED);
        try {
            if (rewards) quest.getRewards().grant(player);
            QuestNetworking.sendQuestStatusMessage(player, "Квест '" + quest.getTitle() + "' выполнен");
        } finally {
            changed(player);
        }
    }

    private static void changed(ServerPlayer player) {
        QuestNetworking.requestSync(player);
        EventTriggerHooks.fireQuestChanged(player, player.getLevel());
    }
}
