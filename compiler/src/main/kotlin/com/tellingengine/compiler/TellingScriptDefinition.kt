package com.tellingengine.compiler

import com.storyengine.scripting.TellingDsl

import kotlin.script.experimental.annotations.KotlinScript
import kotlin.script.experimental.api.ScriptCompilationConfiguration
import kotlin.script.experimental.api.defaultImports
import kotlin.script.experimental.jvm.dependenciesFromCurrentContext
import kotlin.script.experimental.jvm.jvm

/** Тип .se.kts для TellingEngine. */
@KotlinScript(
    displayName = "TellingEngine scene",
    fileExtension = "se.kts",
    compilationConfiguration = TellingScriptCompilationConfiguration::class
)
abstract class TellingScript {
    fun scene(id: String, definition: java.util.function.Consumer<com.storyengine.runtime.scene.SceneBuilder>): com.storyengine.runtime.scene.SceneDefinition =
        TellingDsl.scene(id, definition)

    fun chat(context: com.storyengine.runtime.scene.SceneContext, text: String): Boolean =
        com.storyengine.scripting.ScriptChat.send(context, text)

    fun com.storyengine.runtime.scene.SceneBuilder.chat(text: String): com.storyengine.runtime.scene.SceneBuilder =
        action { context -> com.storyengine.scripting.ScriptChat.send(context, text) }

    fun com.storyengine.runtime.scene.SceneBuilder.chat(
        text: (com.storyengine.runtime.scene.SceneContext) -> String
    ): com.storyengine.runtime.scene.SceneBuilder =
        action { context -> com.storyengine.scripting.ScriptChat.send(context, text(context)) }
}

/** Конфигурация компиляции с API TellingEngine в default imports. */
object TellingScriptCompilationConfiguration : ScriptCompilationConfiguration({
    defaultImports(*TellingScriptDefaults.imports().toTypedArray())
    jvm {
        dependenciesFromCurrentContext(wholeClasspath = true)
    }
})
