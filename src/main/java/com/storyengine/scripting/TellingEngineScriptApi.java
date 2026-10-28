package com.storyengine.scripting;

import com.storyengine.StoryEngineMod;
import com.storyengine.runtime.scene.SceneBuilder;
import com.storyengine.runtime.scene.SceneDefinition;
import com.storyengine.runtime.scene.SceneInstance;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Публичный фасад для будущих Kotlin-сценариев.
 *
 * <p>Скрипт получает только этот API и не должен обращаться к Forge напрямую.
 * Реальный Kotlin host будет добавлен отдельным адаптером.</p>
 */
public final class TellingEngineScriptApi {
    public SceneDefinition scene(String id, Consumer<SceneBuilder> definition) {
        Objects.requireNonNull(definition, "definition");
        SceneBuilder builder = new SceneBuilder(id);
        definition.accept(builder);
        return builder.build();
    }

    public void register(SceneDefinition definition) {
        StoryEngineMod.SCENE_REGISTRY.replace(Objects.requireNonNull(definition, "definition"));
    }

    public SceneInstance start(String sceneId, UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return StoryEngineMod.SCENE_RUNTIME.start(playerId.toString(), StoryEngineMod.SCENE_REGISTRY, sceneId);
    }

    public SceneInstance start(String sceneId, String playerId) {
        return start(sceneId, UUID.fromString(Objects.requireNonNull(playerId, "playerId")));
    }
}
