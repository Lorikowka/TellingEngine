package com.storyengine.player;

import com.storyengine.quest.QuestStatus;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PlayerStateRegressionTest {
    @Test void resettingSeveralTriggersPreservesStoryFlags() {
        PlayerDialogueData data = new PlayerDialogueData();
        data.setFlag("trigger_done:a", true);
        data.setFlag("story:met_npc", true);
        data.setFlag("trigger_done:b", true);
        assertEquals(2, data.clearFlagsWithPrefix("trigger_done:"));
        assertTrue(data.getFlag("story:met_npc"));
        assertFalse(data.getFlag("trigger_done:a"));
        assertFalse(data.getFlag("trigger_done:b"));
        assertEquals(0, data.clearFlagsWithPrefix("trigger_done:"));
    }
    @Test void activeQuestIterationSurvivesCompletionCallbacks() {
        PlayerQuestData data = new PlayerQuestData();
        data.setStatus("a", QuestStatus.ACTIVE);
        data.setStatus("b", QuestStatus.ACTIVE);
        data.setStatus("old", QuestStatus.COMPLETED);
        var active = data.getActiveQuestIds();
        for (String id : active) data.setStatus(id, QuestStatus.COMPLETED);
        assertEquals(2, active.size());
        assertTrue(data.getActiveQuestIds().isEmpty());
    }
    @Test void explicitResetClearsTasksAndCounters() {
        PlayerQuestData data = new PlayerQuestData();
        data.setStatus("a", QuestStatus.COMPLETED);
        data.completeTask("a", "task");
        data.setTaskProgress("a", "task", 7);
        data.reset("a");
        assertEquals(QuestStatus.NOT_STARTED, data.getStatus("a"));
        assertFalse(data.isTaskCompleted("a", "task"));
        assertEquals(0, data.getTaskProgress("a", "task"));
    }
}
