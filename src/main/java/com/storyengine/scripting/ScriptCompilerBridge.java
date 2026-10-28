package com.storyengine.scripting;

import java.util.Objects;
import java.util.List;
import java.util.function.Supplier;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;

/** Optional scripting integration registered by the compiler mod during mod construction. */
public final class ScriptCompilerBridge {
    private static volatile Supplier<List<String>> loader;
    private static volatile AsyncLoader asyncLoader;

    @FunctionalInterface
    public interface AsyncLoader {
        void reload(MinecraftServer server, Consumer<List<String>> callback);
    }

    private ScriptCompilerBridge() { }

    public static synchronized void register(Supplier<List<String>> newLoader, AsyncLoader newAsyncLoader) {
        Objects.requireNonNull(newLoader, "newLoader");
        Objects.requireNonNull(newAsyncLoader, "newAsyncLoader");
        if (loader != null) {
            throw new IllegalStateException("A TellingEngine script compiler is already registered");
        }
        loader = newLoader;
        asyncLoader = newAsyncLoader;
    }

    public static boolean loadAll() {
        Supplier<List<String>> registered = loader;
        if (registered != null) {
            registered.get();
            return true;
        }
        return false;
    }

    public static List<String> reload() {
        Supplier<List<String>> registered = loader;
        return registered == null ? List.of("Kotlin compiler mod is not loaded") : registered.get();
    }

    public static void reloadAsync(MinecraftServer server, Consumer<List<String>> callback) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(callback, "callback");
        AsyncLoader registered = asyncLoader;
        if (registered == null) {
            server.execute(() -> callback.accept(List.of("Kotlin compiler mod is not loaded")));
        } else {
            registered.reload(server, callback);
        }
    }
}
