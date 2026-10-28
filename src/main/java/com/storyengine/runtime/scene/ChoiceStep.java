package com.storyengine.runtime.scene;

import java.util.List;
import java.util.Map;
import java.util.Objects;

final class ChoiceStep implements SceneStep {
    private final SceneChoiceRequest request;
    private final Map<String, SceneDefinition> branches;

    ChoiceStep(SceneChoiceRequest request, Map<String, SceneDefinition> branches) {
        this.request = Objects.requireNonNull(request, "request");
        this.branches = Map.copyOf(branches);
    }

    @Override
    public StepResult tick(SceneContext context, long gameTick) {
        String selected = context.submittedChoice(request.id());
        if (selected == null) {
            if (!context.pendingChoices().containsKey(request.id())) {
                context.awaitChoice(request);
            }
            return StepResult.WAITING_FOR_INPUT;
        }

        SceneDefinition branch = branches.get(selected);
        if (branch == null) {
            throw new IllegalStateException("Choice branch is missing: " + selected);
        }
        int index = context.local(this) == null ? 0 : context.local(this);
        List<SceneStep> steps = branch.steps();
        if (index >= steps.size()) {
            return StepResult.COMPLETE;
        }
        StepResult result = steps.get(index).tick(context, gameTick);
        if (result == StepResult.COMPLETE) {
            context.local(this, index + 1);
            return index + 1 >= steps.size() ? StepResult.COMPLETE : StepResult.RUNNING;
        }
        return result;
    }
}
