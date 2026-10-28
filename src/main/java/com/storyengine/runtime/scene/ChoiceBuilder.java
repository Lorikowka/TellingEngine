package com.storyengine.runtime.scene;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/** Строитель одного выбора и его веток. */
public final class ChoiceBuilder {
    private final String id;
    private String title = "";
    private final Map<String, String> labels = new LinkedHashMap<>();
    private final Map<String, SceneDefinition> branches = new LinkedHashMap<>();

    public ChoiceBuilder(String id) {
        this.id = Objects.requireNonNull(id, "id");
    }

    public ChoiceBuilder title(String title) {
        this.title = Objects.requireNonNull(title, "title");
        return this;
    }

    public ChoiceBuilder option(String optionId, String label, Consumer<SceneBuilder> branch) {
        Objects.requireNonNull(optionId, "optionId");
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(branch, "branch");
        if (labels.containsKey(optionId)) {
            throw new IllegalArgumentException("Duplicate choice option: " + optionId);
        }
        SceneBuilder branchBuilder = new SceneBuilder(id + "." + optionId);
        branch.accept(branchBuilder);
        labels.put(optionId, label);
        branches.put(optionId, branchBuilder.build());
        return this;
    }

    ChoiceStep build() {
        return new ChoiceStep(new SceneChoiceRequest(id, title, labels), branches);
    }
}
