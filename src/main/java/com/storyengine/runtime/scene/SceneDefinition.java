package com.storyengine.runtime.scene;

import java.util.List;
import java.util.Objects;

/** Неизменяемое описание сцены, пригодное для результата Kotlin-компиляции/IR. */
public record SceneDefinition(String id, List<SceneStep> steps) {
    public SceneDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(steps, "steps");
        if (id.isBlank() || !id.matches("[a-z0-9_.:/-]+")) {
            throw new IllegalArgumentException("Invalid scene id: " + id);
        }
        steps = List.copyOf(steps);
    }
}
