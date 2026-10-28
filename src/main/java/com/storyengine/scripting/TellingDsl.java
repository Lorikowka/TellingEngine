package com.storyengine.scripting;

import com.storyengine.runtime.scene.SceneBuilder;
import com.storyengine.runtime.scene.SceneDefinition;

import java.util.Objects;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Статический фасад, который будет добавлен в default imports Kotlin script host.
 * Поэтому сценарии смогут писать scene(...) без import com.storyengine.*.
 */
public final class TellingDsl {
    private static final TellingEngineScriptApi API = new TellingEngineScriptApi();
    private static final ThreadLocal<List<SceneDefinition>> CAPTURE = new ThreadLocal<>();

    private TellingDsl() { }

    public static SceneDefinition scene(String id, Consumer<SceneBuilder> definition) {
        SceneDefinition result = API.scene(id, Objects.requireNonNull(definition, "definition"));
        List<SceneDefinition> captured = CAPTURE.get();
        if (captured == null) {
            API.register(result);
        } else {
            captured.add(result);
        }
        return result;
    }

    public static void beginCapture() {
        if (CAPTURE.get() != null) {
            throw new IllegalStateException("Script capture is already active on this thread");
        }
        CAPTURE.set(new ArrayList<>());
    }

    public static List<SceneDefinition> endCapture() {
        List<SceneDefinition> captured = CAPTURE.get();
        CAPTURE.remove();
        return captured == null ? List.of() : List.copyOf(captured);
    }
}
