package com.tellingengine.compiler;

import com.mojang.logging.LogUtils;
import com.storyengine.scripting.ScriptCatalog;
import com.storyengine.scripting.TellingDsl;
import com.storyengine.StoryEngineMod;
import com.storyengine.runtime.scene.SceneDefinition;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.ModList;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardCopyOption;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Загружает Kotlin compiler после старта Forge в отдельном classloader. */
public final class KotlinScriptHost {
    private static final org.slf4j.Logger LOGGER = LogUtils.getLogger();
    private static final String RUNNER = "com.tellingengine.compiler.TellingScriptRunner";
    private static final String RUNTIME_RESOURCE = "/telling_engine/compiler_runtime/";
    private static final ExecutorService COMPILER = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "TellingEngine-script-compiler");
        thread.setDaemon(true);
        return thread;
    });
    private static Set<String> scriptSceneIds = Set.of();
    private static boolean bundledRuntimePrepared;

    private KotlinScriptHost() { }

    public static List<String> loadAll() {
        Compilation result = compileAll();
        if (result.errors().isEmpty()) {
            apply(result.scenes());
        }
        return result.errors();
    }

    public static void reloadAsync(MinecraftServer server, Consumer<List<String>> callback) {
        COMPILER.execute(() -> {
            Compilation result = compileAll();
            server.execute(() -> {
                if (result.errors().isEmpty()) {
                    apply(result.scenes());
                }
                callback.accept(result.errors());
            });
        });
    }

    private static Compilation compileAll() {
        long started = System.nanoTime();
        List<String> scripts = ScriptCatalog.scan();
        if (scripts.isEmpty()) {
            return new Compilation(List.of(), List.of());
        }
        List<SceneDefinition> captured = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        TellingDsl.beginCapture();
        Path libraries = ScriptCatalog.directory().resolveSibling("lib").toAbsolutePath().normalize();
        try {
            prepareBundledRuntime(libraries);
            // Kotlin's scripting compiler cannot always infer jar locations from Forge's
            // class loaders. Give it the concrete library files before it initializes.
            configureKotlinLibrary("kotlin.java.stdlib.jar", libraries, "kotlin-stdlib-");
            configureKotlinLibrary("kotlin.java.reflect.jar", libraries, "kotlin-reflect-");
            configureKotlinLibrary("kotlin.script.runtime.jar", libraries, "kotlin-script-runtime-");
            try (var stream = Files.list(libraries)) {
                String compilerClasspath = stream.filter(path -> Files.isRegularFile(path)
                                && path.getFileName().toString().endsWith(".jar"))
                        .sorted()
                        .map(Path::toString)
                        .collect(Collectors.joining(java.io.File.pathSeparator));
                System.setProperty("kotlin.compiler.classpath", compilerClasspath);
            }
            List<URL> urls = new ArrayList<>();
            if (Files.isDirectory(libraries)) {
                try (var stream = Files.list(libraries)) {
                    stream.filter(path -> path.getFileName().toString().endsWith(".jar"))
                            .sorted()
                            .forEach(path -> addUrl(urls, path));
                }
            }
            URL codeSource = KotlinScriptHost.class.getProtectionDomain().getCodeSource().getLocation();
            urls.add(codeSource);
            urls.add(TellingDsl.class.getProtectionDomain().getCodeSource().getLocation());
            addInstalledModJar(urls, "telling_engine_compiler");
            addInstalledModJar(urls, "story_engine");
            addKotlinClassesDirectory(urls, codeSource);
            addForgeDevelopmentClasses(urls);
            Path devKotlinClasses = Path.of(System.getProperty("user.dir"))
                    .resolve("..").resolve("build").resolve("classes").resolve("kotlin").resolve("main")
                    .toAbsolutePath().normalize();
            if (Files.isDirectory(devKotlinClasses)) {
                addUrl(urls, devKotlinClasses);
            }
            // The compiler's script classpath is separate from its own runtime classpath.
            // Forge's module loader is not reliably discoverable by Kotlin, so include
            // the script API classes and the same local jars explicitly.
            String scriptClasspath = urls.stream()
                    .filter(url -> "file".equals(url.getProtocol()))
                    .map(url -> Path.of(java.net.URI.create(url.toExternalForm())).toString())
                    .distinct()
                    .collect(Collectors.joining(java.io.File.pathSeparator));
            System.setProperty("kotlin.script.classpath", scriptClasspath);
            LOGGER.debug("[TellingEngine] Script compilation classpath: {}", scriptClasspath);

            try (ChildFirstScriptClassLoader loader = new ChildFirstScriptClassLoader(
                    urls.toArray(URL[]::new), KotlinScriptHost.class.getClassLoader())) {
                Thread thread = Thread.currentThread();
                ClassLoader previous = thread.getContextClassLoader();
                thread.setContextClassLoader(loader);
                try {
                    Class<?> runner = Class.forName(RUNNER, true, loader);
                    Method eval = runner.getMethod("eval", java.io.File.class);
                    Path root = ScriptCatalog.directory().toAbsolutePath().normalize();
                    for (String relative : scripts) {
                        Path file = root.resolve(relative).normalize();
                        @SuppressWarnings("unchecked")
                        List<String> errors = (List<String>) eval.invoke(null, file.toFile());
                        if (errors.isEmpty()) {
                            LOGGER.info("[TellingEngine] Loaded Kotlin scene script: {}", relative);
                        } else {
                            errors.forEach(error -> {
                                failures.add(relative + ": " + error);
                                LOGGER.error("[TellingEngine] {}: {}", relative, error);
                            });
                        }
                    }
                } finally {
                    thread.setContextClassLoader(previous);
                }
            }
        } catch (InvocationTargetException exception) {
            LOGGER.error("[TellingEngine] Kotlin script execution failed", exception.getCause());
            failures.add("Kotlin script execution failed: " + exception.getCause());
        } catch (ReflectiveOperationException | IOException | LinkageError exception) {
            LOGGER.error("[TellingEngine] Kotlin scripting runtime is unavailable; scripts were not loaded", exception);
            failures.add("Kotlin scripting runtime is unavailable: " + exception);
        } catch (RuntimeException exception) {
            LOGGER.error("[TellingEngine] Kotlin script compilation failed", exception);
            failures.add("Kotlin script compilation failed: " + exception);
        } finally {
            captured.addAll(TellingDsl.endCapture());
        }
        Set<String> ids = new LinkedHashSet<>();
        for (SceneDefinition scene : captured) {
            if (!ids.add(scene.id())) {
                failures.add("Duplicate scene id: " + scene.id());
            }
        }
        LOGGER.info("[TellingEngine] Compiled {} scene scripts in {} ms ({} errors)",
                scripts.size(), (System.nanoTime() - started) / 1_000_000L, failures.size());
        return new Compilation(List.copyOf(captured), List.copyOf(failures));
    }

    private static void apply(List<SceneDefinition> scenes) {
        Set<String> current = new LinkedHashSet<>();
        scenes.forEach(scene -> current.add(scene.id()));
        for (String old : scriptSceneIds) {
            if (!current.contains(old)) {
                StoryEngineMod.SCENE_REGISTRY.remove(old);
            }
        }
        scenes.forEach(StoryEngineMod.SCENE_REGISTRY::replace);
        scriptSceneIds = Set.copyOf(current);
        LOGGER.info("[TellingEngine] Applied {} scene definitions", scenes.size());
    }

    private record Compilation(List<SceneDefinition> scenes, List<String> errors) { }

    private static void addUrl(List<URL> urls, Path path) {
        try {
            urls.add(path.toUri().toURL());
        } catch (IOException exception) {
            LOGGER.warn("[TellingEngine] Cannot add scripting library {}", path, exception);
        }
    }

    private static void addInstalledModJar(List<URL> urls, String modId) {
        var modFile = ModList.get().getModFileById(modId);
        if (modFile != null) {
            Path path = modFile.getFile().getFilePath();
            if (Files.isRegularFile(path)) {
                addUrl(urls, path);
            }
        }
    }

    private static synchronized void prepareBundledRuntime(Path libraries) throws IOException {
        if (bundledRuntimePrepared) {
            return;
        }
        try (InputStream index = KotlinScriptHost.class.getResourceAsStream(RUNTIME_RESOURCE + "index.txt")) {
            if (index == null) {
                // Development runs supply the jars through the Gradle copy task.
                return;
            }
            Files.createDirectories(libraries);
            String contents = new String(index.readAllBytes(), StandardCharsets.UTF_8);
            for (String name : contents.split("\\R")) {
                if (name.isBlank()) {
                    continue;
                }
                if (!name.matches("[A-Za-z0-9_.-]+\\.jar")) {
                    throw new IOException("Invalid bundled Kotlin library name: " + name);
                }
                try (InputStream library = KotlinScriptHost.class.getResourceAsStream(RUNTIME_RESOURCE + name)) {
                    if (library == null) {
                        throw new IOException("Bundled Kotlin library is missing: " + name);
                    }
                    Files.copy(library, libraries.resolve(name), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            bundledRuntimePrepared = true;
        }
    }

    private static void configureKotlinLibrary(String property, Path libraries, String prefix) throws IOException {
        if (!Files.isDirectory(libraries)) {
            throw new IOException("Kotlin scripting library directory is missing: " + libraries);
        }
        try (var stream = Files.list(libraries)) {
            Path library = stream.filter(path -> Files.isRegularFile(path)
                            && path.getFileName().toString().startsWith(prefix)
                            && path.getFileName().toString().endsWith(".jar"))
                    .findFirst()
                    .orElseThrow(() -> new IOException("Kotlin scripting library is missing: " + prefix + "*.jar in " + libraries));
            System.setProperty(property, library.toString());
        }
    }

    private static void addKotlinClassesDirectory(List<URL> urls, URL codeSource) {
        try {
            Path javaClasses = Path.of(codeSource.toURI());
            if (Files.isDirectory(javaClasses)) {
                Path classesRoot = javaClasses.getParent().getParent();
                Path kotlinClasses = classesRoot.resolve("kotlin").resolve("main");
                if (Files.isDirectory(kotlinClasses)) {
                    addUrl(urls, kotlinClasses);
                }
            }
        } catch (URISyntaxException | RuntimeException ignored) {
            // In a packaged mod the code source is a jar and already contains Kotlin classes.
        }
    }

    private static void addForgeDevelopmentClasses(List<URL> urls) {
        String modClasses = System.getenv("MOD_CLASSES");
        if (modClasses == null || modClasses.isBlank()) {
            return;
        }
        for (String entry : modClasses.split(";")) {
            int separator = entry.indexOf("%%");
            if (separator < 0) {
                continue;
            }
            String modId = entry.substring(0, separator);
            if (!modId.equals("story_engine") && !modId.equals("telling_engine_compiler")) {
                continue;
            }
            Path path = Path.of(entry.substring(separator + 2));
            if (Files.exists(path)) {
                addUrl(urls, path);
            }
        }
    }

    private static final class ChildFirstScriptClassLoader extends URLClassLoader {
        private ChildFirstScriptClassLoader(URL[] urls, ClassLoader parent) {
            super(urls, parent);
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            if (name.startsWith("kotlin.")
                    || name.startsWith("org.jetbrains.kotlin.")
                    || name.startsWith("org.jetbrains.jps.")
                    || name.startsWith("kotlinx.")
                    || name.equals(RUNNER)
                    || name.startsWith(RUNNER + "$")
                    || name.equals("com.tellingengine.compiler.TellingScript")
                    || name.startsWith("com.tellingengine.compiler.TellingScript$")
                    || name.equals("com.tellingengine.compiler.TellingScriptCompilationConfiguration")
                    || name.startsWith("com.tellingengine.compiler.TellingScriptCompilationConfiguration$")) {
                synchronized (getClassLoadingLock(name)) {
                    Class<?> loaded = findLoadedClass(name);
                    if (loaded == null) {
                        loaded = findClass(name);
                    }
                    if (resolve) {
                        resolveClass(loaded);
                    }
                    return loaded;
                }
            }
            return super.loadClass(name, resolve);
        }
    }
}
