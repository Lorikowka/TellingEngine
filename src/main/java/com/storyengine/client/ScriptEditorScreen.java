package com.storyengine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.storyengine.scripting.ScriptCatalog;
import com.storyengine.scripting.ScriptCompilerBridge;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** In-game editor for trusted local .se.kts files. */
public final class ScriptEditorScreen extends Screen {
    private static final Pattern TOKEN = Pattern.compile("//[^\\n]*|\"(?:\\\\.|[^\"\\\\])*\"|\\b(?:scene|choice|title|option|set|chat|it|branch|fun|val|var|if|else|true|false)\\b");
    private static final int MAX_CHARS = 256 * 1024;
    private final Screen parent;
    private final String name;
    private MultiLineEditBox editor;
    private int editorWidth;
    private String initial = "";
    private String status = "";
    private String[] previewLines = new String[0];
    private boolean dirty;
    private boolean saving;
    private boolean confirmDiscard;
    private boolean unreadable;

    public ScriptEditorScreen(Screen parent, String name) {
        super(Component.literal("Сценарий " + name));
        this.parent = parent;
        this.name = name;
        try {
            initial = ScriptCatalog.read(name);
        } catch (IOException exception) {
            if (Files.exists(ScriptCatalog.directory().resolve(name))) {
                unreadable = true;
                status = "Не удалось прочитать сценарий: " + exception.getMessage();
            } else {
                String id = name.substring(name.lastIndexOf('/') + 1, name.length() - ".se.kts".length());
                initial = "scene(\"" + id + "\") {\n"
                        + "    it.choice(\"start\") {\n"
                        + "        it.title(\"Choose an answer\")\n"
                        + "        it.option(\"continue\", \"Continue\") { branch ->\n"
                        + "            branch.set(\"route\", \"continue\")\n"
                        + "        }\n"
                        + "    }\n"
                        + "}\n";
            }
        }
    }

    @Override
    protected void init() {
        String editing = editor == null ? initial : editor.getValue();
        editorWidth = Math.max(130, (width * 2) / 3 - 20);
        int editorHeight = Math.max(60, height - 105);
        editor = new MultiLineEditBox(font, 12, 34, editorWidth, editorHeight,
                Component.literal("Kotlin сценарий"), Component.literal("Напиши сцену .se.kts"));
        editor.setCharacterLimit(MAX_CHARS);
        editor.setValue(editing);
        dirty = !editing.equals(initial);
        previewLines = editing.split("\\R", -1);
        editor.setValueListener(value -> {
            dirty = !value.equals(initial);
            confirmDiscard = false;
            previewLines = value.split("\\R", -1);
        });
        addRenderableWidget(editor);
        addRenderableWidget(new Button(12, height - 48, 100, 20, Component.literal("Сохранить"), button -> save()));
        addRenderableWidget(new Button(118, height - 48, 70, 20, Component.literal("Назад"), button -> onClose()));
        setInitialFocus(editor);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_S && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
            save();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void save() {
        if (unreadable) {
            status = "Нельзя перезаписать файл, который не удалось прочитать";
            return;
        }
        if (saving) {
            return;
        }
        String contents = editor.getValue();
        byte[] bytes = contents.getBytes(StandardCharsets.UTF_8);
        if (bytes.length > 512 * 1024) {
            status = "Размер файла превышает 512 КиБ";
            return;
        }
        Path root = ScriptCatalog.directory().toAbsolutePath().normalize();
        Path file = root.resolve(name).normalize();
        if (!file.startsWith(root) || !name.matches("[A-Za-z0-9_/-]+\\.se\\.kts") || name.contains("..")) {
            status = "Недопустимый путь сценария";
            return;
        }
        if (minecraft.level != null && minecraft.getSingleplayerServer() == null) {
            status = "Редактор сохраняет только локальные сценарии одиночной игры";
            return;
        }
        try {
            Files.createDirectories(file.getParent());
            Path temporary = Files.createTempFile(file.getParent(), ".telling-", ".tmp");
            try {
                Files.write(temporary, bytes);
                try {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (java.nio.file.AtomicMoveNotSupportedException exception) {
                    Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } finally {
                Files.deleteIfExists(temporary);
            }
            initial = contents;
            dirty = false;
        } catch (IOException exception) {
            status = "Ошибка сохранения: " + exception.getMessage();
            return;
        }
        var server = minecraft.getSingleplayerServer();
        if (server == null) {
            status = "Сохранено. Сценарий скомпилируется при входе в мир.";
            return;
        }
        saving = true;
        status = "Компиляция...";
        ScriptCompilerBridge.reloadAsync(server, result -> minecraft.execute(() -> {
            saving = false;
            if (minecraft.screen == this) {
                status = result.isEmpty() ? "Сохранено и применено" : "Ошибка компиляции: " + firstLine(result.get(0));
            }
        }));
    }

    private static String firstLine(String text) {
        int newline = text.indexOf('\n');
        return newline < 0 ? text : text.substring(0, newline);
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(poseStack);
        font.draw(poseStack, name + (dirty ? " *" : ""), 12, 13, 0xFFFFFFFF);
        super.render(poseStack, mouseX, mouseY, partialTick);
        int x = 22 + editorWidth;
        int previewWidth = width - x - 12;
        if (previewWidth > 65) {
            font.draw(poseStack, "Подсветка", x, 36, 0xFFAAAAFF);
            int maxLines = Math.min(previewLines.length, Math.max(0, (height - 155) / 11));
            for (int i = 0; i < maxLines; i++) {
                String line = previewLines[i];
                int maxChars = Math.max(4, previewWidth / 6 - 4);
                if (line.length() > maxChars) {
                    line = line.substring(0, maxChars);
                }
                font.draw(poseStack, String.format("%02d", i + 1), x, 50 + i * 11, 0xFF777777);
                font.draw(poseStack, colorize(line), x + 18, 50 + i * 11, 0xFFFFFFFF);
            }
            int y = Math.max(75, height - 102);
            font.draw(poseStack, "Подсказки API", x, y, 0xFFAAAAFF);
            font.draw(poseStack, "scene(id) { ... }", x, y + 11, 0xFF77DDFF);
            font.draw(poseStack, "it.choice(id) { ... }", x, y + 22, 0xFF77DDFF);
            font.draw(poseStack, "it.option(id, text)", x, y + 33, 0xFF77DDFF);
            font.draw(poseStack, "branch.set(key, value)", x, y + 44, 0xFF77DDFF);
            font.draw(poseStack, "it.chat(text)", x, y + 55, 0xFF77DDFF);
        }
        if (!status.isEmpty()) {
            String shown = status.length() > 110 ? status.substring(0, 110) + "..." : status;
            font.draw(poseStack, shown, 12, height - 73, status.startsWith("Ошибка")
                    ? 0xFFFF7777 : 0xFF99DD99);
        }
        font.draw(poseStack, "Ctrl+S: сохранить и собрать. Esc: назад.", 12, height - 16, 0xFFAAAAAA);
    }

    private static Component colorize(String source) {
        MutableComponent result = Component.empty();
        Matcher matcher = TOKEN.matcher(source);
        int last = 0;
        while (matcher.find()) {
            if (matcher.start() > last) {
                result.append(Component.literal(source.substring(last, matcher.start())));
            }
            String token = matcher.group();
            int color = token.startsWith("//") ? 0xFF777777 : token.startsWith("\"") ? 0xFFFFC078 : 0xFF8FC7FF;
            result.append(Component.literal(token).withStyle(style -> style.withColor(TextColor.fromRgb(color))));
            last = matcher.end();
        }
        if (last < source.length()) {
            result.append(Component.literal(source.substring(last)));
        }
        return result;
    }

    @Override
    public void onClose() {
        if (dirty && !confirmDiscard) {
            confirmDiscard = true;
            status = "Есть несохранённые изменения. Нажми Назад или Esc ещё раз, чтобы выйти.";
            return;
        }
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
