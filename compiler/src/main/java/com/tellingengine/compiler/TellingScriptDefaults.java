package com.tellingengine.compiler;

import java.util.List;

/** Удобные импорты для сценариев; они не ограничивают доступ к JVM API. */
public final class TellingScriptDefaults {
    private static final List<String> DEFAULT_IMPORTS = List.of(
            "com.storyengine.runtime.scene.SceneConditions.*",
            "com.storyengine.runtime.scene.SceneBuilder",
            "com.storyengine.runtime.scene.SceneCondition",
            "com.storyengine.runtime.scene.SceneDefinition"
    );

    private TellingScriptDefaults() { }

    public static List<String> imports() {
        return DEFAULT_IMPORTS;
    }
}
