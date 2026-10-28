package com.storyengine.runtime.scene;

/** Один атомарный шаг сцены. Шаг не должен блокировать поток сервера. */
@FunctionalInterface
public interface SceneStep {
    StepResult tick(SceneContext context, long gameTick);
}
