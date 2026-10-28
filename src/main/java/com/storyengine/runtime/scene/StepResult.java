package com.storyengine.runtime.scene;

/** Результат одного шага сцены за игровой тик. */
public enum StepResult {
    RUNNING,
    COMPLETE,
    WAITING,
    WAITING_FOR_INPUT
}
