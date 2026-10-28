package com.storyengine.quest;

import com.google.gson.JsonParseException;
import net.minecraft.resources.ResourceLocation;
import java.util.HashSet;
import java.util.Set;

/** Validate author content before it reaches the tracker or packet encoder. */
public final class QuestValidation {
    private QuestValidation() {}

    public static void validate(QuestData quest) {
        if (quest.getId() == null || quest.getId().isBlank()) fail("Missing quest id");
        if (quest.getTasks().size() > 256) fail("Quest has more than 256 tasks: " + quest.getId());
        Set<String> ids = new HashSet<>();
        for (QuestTask task : quest.getTasks()) {
            if (task == null) fail("Null task in quest " + quest.getId());
            if (task.getId() == null || task.getId().isBlank() || !ids.add(task.getId())) {
                fail("Missing or duplicate task id in quest " + quest.getId());
            }
            if (task instanceof ItemQuestTask t) {
                target(t.getTarget()); positive(t.getCount());
            } else if (task instanceof BlockBreakQuestTask t) {
                target(t.getBlockId()); positive(t.getCount());
            } else if (task instanceof KillEntityQuestTask t) {
                target(t.getEntityType()); positive(t.getCount());
            } else if (task instanceof LocationQuestTask t) {
                target(t.getDimension());
                if (!Double.isFinite(t.getX()) || !Double.isFinite(t.getY()) || !Double.isFinite(t.getZ())
                        || !Double.isFinite(t.getRadius()) || t.getRadius() < 0) fail("Invalid location task");
            }
        }
    }

    private static void target(String id) {
        if (id == null || ResourceLocation.tryParse(id) == null) fail("Invalid target resource id: " + id);
    }
    private static void positive(int count) { if (count <= 0) fail("Task count must be positive"); }
    private static void fail(String message) { throw new JsonParseException(message); }
}
