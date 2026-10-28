package com.storyengine.runtime.scene;

import java.util.Objects;

/** Часто используемые безопасные условия сценария. */
public final class SceneConditions {
    private SceneConditions() {
    }

    public static SceneCondition stateEquals(String key, Object expected) {
        return context -> Objects.equals(context.state().get(key), expected);
    }

    public static SceneCondition stateBoolean(String key, boolean expected) {
        return context -> context.state().getBoolean(key, !expected) == expected;
    }

    public static SceneCondition not(SceneCondition condition) {
        Objects.requireNonNull(condition, "condition");
        return context -> !condition.test(context);
    }

    public static SceneCondition all(SceneCondition first, SceneCondition second) {
        Objects.requireNonNull(first, "first");
        Objects.requireNonNull(second, "second");
        return context -> first.test(context) && second.test(context);
    }
}
