package com.storyengine.quest;

import com.storyengine.StoryEngineMod;
import com.storyengine.player.IPlayerQuestData;
import com.storyengine.player.PlayerQuestDataCapability;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Event-driven kill/block tracking; inventory/location sampling every 10 ticks per player. */
public final class QuestProgressTracker {
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || Math.floorMod(player.tickCount + player.getId(), 10) != 0) return;
        IPlayerQuestData data = player.getCapability(PlayerQuestDataCapability.QUEST_DATA).orElse(null);
        if (data == null) return;
        for (String id : data.getActiveQuestIds()) {
            QuestData quest = StoryEngineMod.QUEST_MANAGER.getQuest(id).orElse(null);
            if (quest == null) continue;
            for (QuestTask task : quest.getTasks()) {
                if (data.getStatus(id) != QuestStatus.ACTIVE) break;
                if (data.isTaskCompleted(id, task.getId())) continue;
                if (task instanceof LocationQuestTask loc) {
                    if (player.level.dimension().location().toString().equals(loc.getDimension())
                            && player.distanceToSqr(loc.getX(), loc.getY(), loc.getZ()) <= loc.getRadius() * loc.getRadius()) {
                        QuestService.completeTask(player, id, task.getId(), false, true);
                    }
                } else if (task instanceof ItemQuestTask itemTask) {
                    ResourceLocation key = ResourceLocation.tryParse(itemTask.getTarget());
                    if (key == null || !Registry.ITEM.containsKey(key)) continue;
                    Item item = Registry.ITEM.get(key);
                    int count = countItems(player, item, itemTask.getCount());
                    if (count >= itemTask.getCount() && itemTask.isConsume()) {
                        consumeItems(player, item, itemTask.getCount());
                    }
                    QuestService.progress(player, quest, task, count, itemTask.getCount());
                }
            }
        }
    }

    private static int countItems(ServerPlayer player, Item item, int limit) {
        int count = 0;
        for (var stacks : java.util.List.of(player.getInventory().items, player.getInventory().offhand)) {
            for (ItemStack stack : stacks) {
                if (stack.is(item)) count += stack.getCount();
                if (count >= limit) return limit;
            }
        }
        return count;
    }

    private static void consumeItems(ServerPlayer player, Item item, int remaining) {
        for (var stacks : java.util.List.of(player.getInventory().items, player.getInventory().offhand)) {
            for (ItemStack stack : stacks) {
                if (!stack.is(item)) continue;
                int removed = Math.min(remaining, stack.getCount());
                stack.shrink(removed);
                remaining -= removed;
                if (remaining == 0) {
                    player.getInventory().setChanged();
                    return;
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!event.isCanceled() && event.getPlayer() instanceof ServerPlayer player) {
            advanceCounter(player, Registry.BLOCK.getKey(event.getState().getBlock()).toString(), false);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onKill(LivingDeathEvent event) {
        if (!event.isCanceled() && event.getSource().getEntity() instanceof ServerPlayer player) {
            advanceCounter(player, Registry.ENTITY_TYPE.getKey(event.getEntity().getType()).toString(), true);
        }
    }

    private static void advanceCounter(ServerPlayer player, String target, boolean kill) {
        IPlayerQuestData data = player.getCapability(PlayerQuestDataCapability.QUEST_DATA).orElse(null);
        if (data == null) return;
        for (String id : data.getActiveQuestIds()) {
            QuestData quest = StoryEngineMod.QUEST_MANAGER.getQuest(id).orElse(null);
            if (quest == null) continue;
            for (QuestTask task : quest.getTasks()) {
                int goal;
                if (kill && task instanceof KillEntityQuestTask t && target.equals(t.getEntityType())) goal = t.getCount();
                else if (!kill && task instanceof BlockBreakQuestTask t && target.equals(t.getBlockId())) goal = t.getCount();
                else continue;
                int old = data.getTaskProgress(id, task.getId());
                QuestService.progress(player, quest, task, old < goal ? old + 1 : goal, goal);
            }
        }
    }
}
