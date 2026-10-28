package com.storyengine.scripting;

import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Каталог исходников сценариев TellingEngine. Проверяет имена и размер файлов.
 * Если установлен отдельный мод компилятора, найденные файлы выполняются как
 * доверенный Kotlin-код с доступом к JVM.
 */
public final class ScriptCatalog {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Pattern SCRIPT_NAME = Pattern.compile("[A-Za-z0-9_./-]+\\.se\\.kts");
    private static final long MAX_SCRIPT_BYTES = 512L * 1024L;

    private ScriptCatalog() {
    }

    public static Path directory() {
        return FMLPaths.CONFIGDIR.get().resolve("telling_engine").resolve("scripts");
    }

    /** Создаёт каталог и возвращает валидные относительные пути сценариев. */
    public static List<String> scan() {
        Path root = directory().toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
            List<String> scripts = new ArrayList<>();
            try (var stream = Files.walk(root)) {
                stream.filter(Files::isRegularFile)
                        .sorted(Comparator.comparing(Path::toString))
                        .forEach(file -> addIfValid(root, file, scripts));
            }
            LOGGER.info("[TellingEngine] Найдено сценариев: {} в {}", scripts.size(), root);
            return List.copyOf(scripts);
        } catch (IOException exception) {
            LOGGER.error("[TellingEngine] Не удалось просканировать каталог сценариев {}", root, exception);
            return List.of();
        }
    }

    /** Читает скрипт только по относительному пути из каталога scripts. */
    public static String read(String relativeName) throws IOException {
        if (relativeName == null || relativeName.isBlank()) {
            throw new IOException("Invalid script path");
        }
        Path root = directory().toAbsolutePath().normalize();
        Path file = root.resolve(relativeName).normalize();
        if (!file.startsWith(root) || !SCRIPT_NAME.matcher(relativeName.replace('\\', '/')).matches()) {
            throw new IOException("Invalid script path");
        }
        if (!Files.isRegularFile(file) || Files.size(file) > MAX_SCRIPT_BYTES) {
            throw new IOException("Script is missing or too large");
        }
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private static void addIfValid(Path root, Path file, List<String> result) {
        Path relative = root.relativize(file.toAbsolutePath().normalize());
        String name = relative.toString().replace('\\', '/');
        try {
            if (!SCRIPT_NAME.matcher(name).matches()) {
                return;
            }
            if (Files.size(file) > MAX_SCRIPT_BYTES) {
                LOGGER.warn("[TellingEngine] Сценарий пропущен: размер больше 512 KiB: {}", name);
                return;
            }
            // UTF-8 проверяется заранее, чтобы ошибка кодировки не возникала в runtime.
            Files.readString(file, StandardCharsets.UTF_8);
            result.add(name);
        } catch (IOException exception) {
            LOGGER.warn("[TellingEngine] Сценарий пропущен: не удалось прочитать {}", name, exception);
        }
    }
}
