package com.storyengine.runtime.scene;

import java.util.List;
import java.util.Objects;

/** Выполняет одну из двух последовательностей шагов без блокировки игрового тика. */
final class ConditionalStep implements SceneStep {
    private final SceneCondition condition;
    private final List<SceneStep> whenTrue;
    private final List<SceneStep> whenFalse;

    ConditionalStep(SceneCondition condition, List<SceneStep> whenTrue, List<SceneStep> whenFalse) {
        this.condition = Objects.requireNonNull(condition, "condition");
        this.whenTrue = List.copyOf(whenTrue);
        this.whenFalse = List.copyOf(whenFalse);
    }

    @Override
    public StepResult tick(SceneContext context, long gameTick) {
        @SuppressWarnings("unchecked")
        List<SceneStep> selected = context.local(this);
        if (selected == null) {
            selected = condition.test(context) ? whenTrue : whenFalse;
            context.local(this, selected);
            context.local(this + ":index", 0);
        }

        int index = context.local(this + ":index");
        if (index >= selected.size()) {
            return StepResult.COMPLETE;
        }
        StepResult result = selected.get(index).tick(context, gameTick);
        if (result == StepResult.COMPLETE) {
            context.local(this + ":index", index + 1);
            return index + 1 >= selected.size() ? StepResult.COMPLETE : StepResult.RUNNING;
        }
        return result;
    }
}
