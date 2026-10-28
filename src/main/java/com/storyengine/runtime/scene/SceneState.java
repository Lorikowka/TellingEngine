package com.storyengine.runtime.scene;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Типизированное в будущем хранилище состояния сцены.
 * Пока значения хранятся в памяти; сериализацию подключим отдельным адаптером.
 */
public final class SceneState {
    private final Map<String, Object> values = new HashMap<>();

    public void set(String key, Object value) {
        validateKey(key);
        values.put(key, value);
    }

    public Object get(String key) {
        validateKey(key);
        return values.get(key);
    }

    public boolean has(String key) {
        validateKey(key);
        return values.containsKey(key);
    }

    public boolean getBoolean(String key, boolean fallback) {
        Object value = get(key);
        return value instanceof Boolean bool ? bool : fallback;
    }

    public int getInt(String key, int fallback) {
        Object value = get(key);
        return value instanceof Number number ? number.intValue() : fallback;
    }

    public String getString(String key, String fallback) {
        Object value = get(key);
        return value instanceof String string ? string : fallback;
    }

    public Map<String, Object> snapshot() {
        return Collections.unmodifiableMap(new HashMap<>(values));
    }

    private static void validateKey(String key) {
        Objects.requireNonNull(key, "state key");
        if (key.isBlank() || key.length() > 128 || !key.matches("[A-Za-z0-9_.:-]+")) {
            throw new IllegalArgumentException("Invalid scene state key: " + key);
        }
    }
}
