package com.storyengine.runtime.scene;

@FunctionalInterface
public interface SceneCondition {
    boolean test(SceneContext context);
}
