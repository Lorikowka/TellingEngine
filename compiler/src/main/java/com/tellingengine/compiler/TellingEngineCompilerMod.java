package com.tellingengine.compiler;

import com.storyengine.scripting.ScriptCompilerBridge;
import net.minecraftforge.fml.common.Mod;

/** Installs the optional Kotlin compiler into the TellingEngine scene API. */
@Mod("telling_engine_compiler")
public final class TellingEngineCompilerMod {
    public TellingEngineCompilerMod() {
        ScriptCompilerBridge.register(KotlinScriptHost::loadAll, KotlinScriptHost::reloadAsync);
    }
}
