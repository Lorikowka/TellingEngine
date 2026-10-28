package com.storyengine.runtime.scene;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/** Данные выбора, которые можно безопасно отправить клиенту. */
public record SceneChoiceRequest(String id, String title, Map<String, String> options) {
    private static final int MAX_TEXT_LENGTH = 512;
    private static final int MAX_OPTIONS = 32;

    public SceneChoiceRequest {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(options, "options");
        if (id.isBlank() || id.length() > MAX_TEXT_LENGTH || title.length() > MAX_TEXT_LENGTH
                || options.isEmpty() || options.size() > MAX_OPTIONS) {
            throw new IllegalArgumentException("Choice payload is outside the allowed limits");
        }
        for (Map.Entry<String, String> option : options.entrySet()) {
            if (option.getKey() == null || option.getValue() == null
                    || option.getKey().isBlank() || option.getKey().length() > MAX_TEXT_LENGTH
                    || option.getValue().length() > MAX_TEXT_LENGTH) {
                throw new IllegalArgumentException("Choice option is invalid");
            }
        }
        options = Map.copyOf(new LinkedHashMap<>(options));
    }
}
