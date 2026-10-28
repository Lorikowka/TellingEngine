package com.storyengine.player;

import com.mojang.logging.LogUtils;
import com.storyengine.quest.QuestStatus;
import com.storyengine.trigger.event.EventTriggerHooks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.LazyOptional;

import java.util.Collections;
import java.util.Map;
import org.slf4j.Logger;

public final class PlayerQuestDataHelper {
    private static final Logger LOGGER = LogUtils.getLogger();

    private PlayerQuestDataHelper() {
    }

    public static boolean hasData(Player player) {
        if (player == null) {
            return false;
        }
        LazyOptional<IPlayerQuestData> opt = player.getCapability(PlayerQuestDataCapability.QUEST_DATA);
        return opt.isPresent();
    }

    public static QuestStatus getStatus(Player player, String questId) {
        if (!hasData(player)) {
            return QuestStatus.NOT_STARTED;
        }
        return player.getCapability(PlayerQuestDataCapability.QUEST_DATA)
                .map(d -> d.getStatus(questId))
                .orElse(QuestStatus.NOT_STARTED);
    }

    public static void setStatus(ServerPlayer player, String questId, QuestStatus status) {
        if (!hasData(player)) {
            return;
        }
        if (getStatus(player, questId) == status) return;
        player.getCapability(PlayerQuestDataCapability.QUEST_DATA).ifPresent(d -> d.setStatus(questId, status));
        sync(player);
        EventTriggerHooks.fireQuestChanged(player, (ServerLevel) player.getLevel());
    }

    public static void reset(ServerPlayer player, String questId) {
        if (!hasData(player)) {
            return;
        }
        player.getCapability(PlayerQuestDataCapability.QUEST_DATA).ifPresent(d -> d.reset(questId));
        sync(player);
        EventTriggerHooks.fireQuestChanged(player, (ServerLevel) player.getLevel());
    }

    public static void clearAll(ServerPlayer player) {
        if (!hasData(player)) {
            return;
        }
        player.getCapability(PlayerQuestDataCapability.QUEST_DATA).ifPresent(IPlayerQuestData::clear);
        sync(player);
        EventTriggerHooks.fireQuestChanged(player, (ServerLevel) player.getLevel());
    }

    public static CompoundTag serializeNbt(Player player) {
        if (!hasData(player)) {
            return new CompoundTag();
        }
        CompoundTag tag = new CompoundTag();
        player.getCapability(PlayerQuestDataCapability.QUEST_DATA).ifPresent(d -> {
            if (d instanceof net.minecraftforge.common.util.INBTSerializable) {
                try {
                    Object nbt = ((net.minecraftforge.common.util.INBTSerializable<?>) d).serializeNBT();
                    if (nbt instanceof CompoundTag) {
                        tag.merge((CompoundTag) nbt);
                    }
                } catch (Exception e) {
                    LOGGER.error("[StoryEngine] Не удалось сериализовать quest capability игрока {}",
                            player.getUUID(), e);
                }
            }
        });
        return tag;
    }

    public static void deserializeNbt(ServerPlayer player, CompoundTag tag) {
        if (!hasData(player)) {
            return;
        }
        player.getCapability(PlayerQuestDataCapability.QUEST_DATA).ifPresent(d -> {
            if (d instanceof net.minecraftforge.common.util.INBTSerializable) {
                try {
                    ((net.minecraftforge.common.util.INBTSerializable<net.minecraft.nbt.Tag>) d).deserializeNBT(tag);
                } catch (Exception e) {
                    LOGGER.error("[StoryEngine] Не удалось загрузить quest capability игрока {}",
                            player.getUUID(), e);
                }
            }
        });
        sync(player);
        EventTriggerHooks.fireQuestChanged(player, (ServerLevel) player.getLevel());
    }

    public static boolean isTaskCompleted(Player player, String questId, String taskId) {
        if (!hasData(player)) {
            return false;
        }
        return player.getCapability(PlayerQuestDataCapability.QUEST_DATA)
                .map(d -> d.isTaskCompleted(questId, taskId))
                .orElse(false);
    }

    public static void completeTask(ServerPlayer player, String questId, String taskId) {
        if (!hasData(player)) {
            return;
        }
        if (isTaskCompleted(player, questId, taskId)) return;
        player.getCapability(PlayerQuestDataCapability.QUEST_DATA).ifPresent(d -> d.completeTask(questId, taskId));
        sync(player);
        EventTriggerHooks.fireQuestChanged(player, (ServerLevel) player.getLevel());
    }

    public static int getTaskProgress(Player player, String questId, String taskId) {
        if (!hasData(player)) {
            return 0;
        }
        return player.getCapability(PlayerQuestDataCapability.QUEST_DATA)
                .map(d -> d.getTaskProgress(questId, taskId))
                .orElse(0);
    }

    public static void setTaskProgressQuiet(ServerPlayer player, String questId, String taskId, int progress) {
        if (!hasData(player)) {
            return;
        }
        player.getCapability(PlayerQuestDataCapability.QUEST_DATA).ifPresent(d -> d.setTaskProgress(questId, taskId, progress));
    }

    public static Map<String, Map<String, Integer>> getAllTaskProgress(Player player) {
        if (!hasData(player)) {
            return Collections.emptyMap();
        }
        return player.getCapability(PlayerQuestDataCapability.QUEST_DATA)
                .map(IPlayerQuestData::getAllTaskProgress)
                .orElse(Collections.emptyMap());
    }

    private static void sync(ServerPlayer player) {
        if (player.level.isClientSide) {
            return;
        }
        com.storyengine.network.QuestNetworking.requestSync(player);
    }
}
