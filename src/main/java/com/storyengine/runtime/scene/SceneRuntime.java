package com.storyengine.runtime.scene;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

/** Планировщик сцен. Не знает о Forge, NPC или конкретном скриптовом движке. */
public final class SceneRuntime {
    private static final int DEFAULT_MAX_STEPS_PER_TICK = 32;
    private final Map<UUID, SceneInstance> active = new LinkedHashMap<>();
    private final Map<UUID, Set<String>> reportedChoices = new HashMap<>();
    private final java.util.List<SceneRuntimeListener> listeners = new ArrayList<>();
    private final int maxStepsPerTick;

    public SceneRuntime() {
        this(DEFAULT_MAX_STEPS_PER_TICK);
    }

    public SceneRuntime(int maxStepsPerTick) {
        if (maxStepsPerTick < 1 || maxStepsPerTick > 1024) {
            throw new IllegalArgumentException("maxStepsPerTick must be between 1 and 1024");
        }
        this.maxStepsPerTick = maxStepsPerTick;
    }

    public synchronized SceneInstance start(SceneDefinition definition) {
        return start(null, definition);
    }

    public synchronized SceneInstance start(String ownerId, SceneDefinition definition) {
        SceneInstance instance = new SceneInstance(definition, new SceneState(), ownerId);
        active.put(instance.instanceId(), instance);
        for (SceneRuntimeListener listener : listeners) {
            listener.onStarted(instance);
        }
        return instance;
    }

    public synchronized SceneInstance start(SceneRegistry registry, String sceneId) {
        return start(registry.find(sceneId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown scene: " + sceneId)));
    }

    public synchronized SceneInstance start(String ownerId, SceneRegistry registry, String sceneId) {
        return start(ownerId, registry.find(sceneId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown scene: " + sceneId)));
    }

    public synchronized SceneInstance find(UUID instanceId) {
        return active.get(instanceId);
    }

    public synchronized boolean submitChoice(UUID instanceId, String ownerId, String choiceId, String optionId) {
        SceneInstance instance = active.get(instanceId);
        if (instance == null || !java.util.Objects.equals(instance.ownerId(), ownerId)) {
            return false;
        }
        return instance.submitChoice(choiceId, optionId);
    }

    public synchronized void addListener(SceneRuntimeListener listener) {
        listeners.add(java.util.Objects.requireNonNull(listener, "listener"));
    }

    public synchronized void markChoiceReported(UUID instanceId, String choiceId) {
        SceneInstance instance = active.get(instanceId);
        if (instance != null && instance.pendingChoices().containsKey(choiceId)) {
            reportedChoices.computeIfAbsent(instanceId, ignored -> new HashSet<>()).add(choiceId);
        }
    }

    public synchronized void resendChoicesForOwner(String ownerId) {
        for (SceneInstance instance : active.values()) {
            if (java.util.Objects.equals(ownerId, instance.ownerId())) {
                reportedChoices.remove(instance.instanceId());
            }
        }
    }

    public synchronized void tick(long gameTick) {
        for (SceneInstance instance : new ArrayList<>(active.values())) {
            instance.tick(gameTick, maxStepsPerTick);
            if (instance.status() != SceneStatus.COMPLETED
                    && instance.status() != SceneStatus.CANCELLED
                    && instance.status() != SceneStatus.FAILED) {
                for (SceneChoiceRequest request : instance.pendingChoices().values()) {
                    Set<String> sent = reportedChoices.get(instance.instanceId());
                    if (sent == null || !sent.contains(request.id())) {
                        for (SceneRuntimeListener listener : listeners) {
                            listener.onChoiceRequired(instance, request);
                        }
                    }
                }
            }
            Set<String> pendingIds = instance.pendingChoices().keySet();
            Set<String> reported = reportedChoices.get(instance.instanceId());
            if (reported != null) {
                reported.retainAll(pendingIds);
            }
            if (instance.status() == SceneStatus.COMPLETED
                    || instance.status() == SceneStatus.CANCELLED
                    || instance.status() == SceneStatus.FAILED) {
                active.remove(instance.instanceId());
                reportedChoices.remove(instance.instanceId());
                for (SceneRuntimeListener listener : listeners) {
                    listener.onFinished(instance);
                }
            }
        }
    }

    public synchronized boolean cancel(UUID instanceId) {
        SceneInstance instance = active.get(instanceId);
        if (instance == null) {
            return false;
        }
        instance.cancel();
        active.remove(instanceId);
        reportedChoices.remove(instanceId);
        for (SceneRuntimeListener listener : listeners) {
            listener.onFinished(instance);
        }
        return true;
    }

    public synchronized void clear() {
        for (UUID instanceId : new ArrayList<>(active.keySet())) {
            cancel(instanceId);
        }
        reportedChoices.clear();
    }

    public synchronized Collection<SceneInstance> activeScenes() {
        return ListCopy.copy(active.values());
    }

    private static final class ListCopy {
        private ListCopy() { }

        static <T> Collection<T> copy(Collection<T> source) {
            return java.util.List.copyOf(source);
        }
    }
}
