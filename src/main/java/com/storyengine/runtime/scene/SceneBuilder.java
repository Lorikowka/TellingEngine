package com.storyengine.runtime.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** Программный строитель сцены; Kotlin DSL будет тонкой обёрткой над ним. */
public final class SceneBuilder {
    private final String id;
    private final List<SceneStep> steps = new ArrayList<>();

    public SceneBuilder(String id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public SceneBuilder step(SceneStep step) {
        steps.add(Objects.requireNonNull(step, "step"));
        return this;
    }

    public SceneBuilder action(Consumer<SceneContext> action) {
        return step(SceneSteps.action(action));
    }

    public SceneBuilder waitTicks(long ticks) {
        return step(SceneSteps.waitTicks(ticks));
    }

    public SceneBuilder waitUntil(SceneCondition condition) {
        return step(SceneSteps.waitUntil(condition));
    }

    public SceneBuilder choice(String id, Consumer<ChoiceBuilder> definition) {
        ChoiceBuilder builder = new ChoiceBuilder(id);
        definition.accept(builder);
        return step(builder.build());
    }

    public SceneBuilder ifThen(SceneCondition condition, Consumer<SceneBuilder> thenBranch) {
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(thenBranch, "thenBranch");
        SceneBuilder branch = new SceneBuilder(id + ".branch");
        thenBranch.accept(branch);
        return step(new ConditionalStep(condition, branch.steps, List.of()));
    }

    public SceneBuilder ifThenElse(SceneCondition condition,
                                   Consumer<SceneBuilder> thenBranch,
                                   Consumer<SceneBuilder> elseBranch) {
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(thenBranch, "thenBranch");
        Objects.requireNonNull(elseBranch, "elseBranch");
        SceneBuilder positive = new SceneBuilder(id + ".then");
        SceneBuilder negative = new SceneBuilder(id + ".else");
        thenBranch.accept(positive);
        elseBranch.accept(negative);
        return step(new ConditionalStep(condition, positive.steps, negative.steps));
    }

    public SceneBuilder set(String key, Object value) {
        return action(context -> context.state().set(key, value));
    }

    public SceneBuilder setBoolean(String key, boolean value) {
        return set(key, value);
    }

    public SceneBuilder setInt(String key, int value) {
        return set(key, value);
    }

    public SceneDefinition build() {
        return new SceneDefinition(id, steps);
    }
}
