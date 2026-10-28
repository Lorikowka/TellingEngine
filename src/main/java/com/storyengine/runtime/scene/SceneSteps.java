package com.storyengine.runtime.scene;

import java.util.Objects;
import java.util.function.Consumer;

/** Базовые шаги, на которых позже будет построен Kotlin DSL. */
public final class SceneSteps {
    private SceneSteps() {
    }

    public static SceneStep action(Consumer<SceneContext> action) {
        Objects.requireNonNull(action, "action");
        return (context, ignoredTick) -> {
            action.accept(context);
            return StepResult.COMPLETE;
        };
    }

    public static SceneStep waitTicks(long ticks) {
        if (ticks < 0) {
            throw new IllegalArgumentException("ticks must not be negative");
        }
        return new SceneStep() {
            @Override
            public StepResult tick(SceneContext context, long gameTick) {
                Long startedAt = context.local(this);
                if (startedAt == null) {
                    context.local(this, gameTick);
                    startedAt = gameTick;
                }
                return gameTick - startedAt >= ticks ? StepResult.COMPLETE : StepResult.WAITING;
            }
        };
    }

    public static SceneStep waitUntil(SceneCondition condition) {
        Objects.requireNonNull(condition, "condition");
        return (context, ignoredTick) -> condition.test(context)
                ? StepResult.COMPLETE
                : StepResult.WAITING;
    }
}
