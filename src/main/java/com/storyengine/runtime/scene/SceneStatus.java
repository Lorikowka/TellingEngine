package com.storyengine.runtime.scene;

/** Состояние экземпляра сюжетной сцены. */
public enum SceneStatus {
    CREATED,
    RUNNING,
    WAITING,
    WAITING_FOR_INPUT,
    COMPLETED,
    FAILED,
    CANCELLED
}
