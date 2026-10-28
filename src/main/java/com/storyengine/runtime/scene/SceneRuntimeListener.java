package com.storyengine.runtime.scene;

/** Адаптер событий runtime; Minecraft-слой может подключить сеть, GUI и журналирование. */
public interface SceneRuntimeListener {
    default void onStarted(SceneInstance instance) { }

    default void onChoiceRequired(SceneInstance instance, SceneChoiceRequest request) { }

    default void onFinished(SceneInstance instance) { }
}
