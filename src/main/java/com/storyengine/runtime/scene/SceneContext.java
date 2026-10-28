package com.storyengine.runtime.scene;

import java.util.Objects;
import java.util.HashMap;
import java.util.Map;
import java.util.LinkedHashMap;

/** Контекст выполнения. Minecraft-зависимости будут добавляться адаптерами поверх него. */
public final class SceneContext {
    private final String sceneId;
    private final SceneState state;
    private final String ownerId;
    private final Map<Object, Object> locals = new HashMap<>();
    private final Map<String, SceneChoiceRequest> pendingChoices = new LinkedHashMap<>();

    public SceneContext(String sceneId, SceneState state) {
        this(sceneId, state, null);
    }

    public SceneContext(String sceneId, SceneState state, String ownerId) {
        this.sceneId = Objects.requireNonNull(sceneId, "sceneId");
        this.state = Objects.requireNonNull(state, "state");
        this.ownerId = ownerId;
    }

    public String sceneId() {
        return sceneId;
    }

    public SceneState state() {
        return state;
    }

    public String ownerId() {
        return ownerId;
    }

    @SuppressWarnings("unchecked")
    public <T> T local(Object key) {
        return (T) locals.get(key);
    }

    public void local(Object key, Object value) {
        locals.put(Objects.requireNonNull(key, "local key"), value);
    }

    public void awaitChoice(SceneChoiceRequest request) {
        pendingChoices.put(request.id(), Objects.requireNonNull(request, "request"));
    }

    public Map<String, SceneChoiceRequest> pendingChoices() {
        return Map.copyOf(pendingChoices);
    }

    public boolean submitChoice(String choiceId, String optionId) {
        SceneChoiceRequest request = pendingChoices.get(choiceId);
        if (request == null || !request.options().containsKey(optionId)) {
            return false;
        }
        pendingChoices.remove(choiceId);
        local("choice:" + choiceId, optionId);
        return true;
    }

    public String submittedChoice(String choiceId) {
        return (String) locals.get("choice:" + choiceId);
    }
}
