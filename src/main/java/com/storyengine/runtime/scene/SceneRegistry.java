package com.storyengine.runtime.scene;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Реестр проверенных описаний сцен. */
public final class SceneRegistry {
    private final Map<String, SceneDefinition> definitions = new LinkedHashMap<>();

    public synchronized void register(SceneDefinition definition) {
        String id = definition.id();
        if (definitions.putIfAbsent(id, definition) != null) {
            throw new IllegalArgumentException("Scene already registered: " + id);
        }
    }

    public synchronized void replace(SceneDefinition definition) {
        definitions.put(definition.id(), definition);
    }

    public synchronized void remove(String id) {
        definitions.remove(id);
    }

    public synchronized Optional<SceneDefinition> find(String id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public synchronized boolean contains(String id) {
        return definitions.containsKey(id);
    }

    public synchronized Collection<SceneDefinition> all() {
        return List.copyOf(definitions.values());
    }

    public synchronized void clear() {
        definitions.clear();
    }
}
