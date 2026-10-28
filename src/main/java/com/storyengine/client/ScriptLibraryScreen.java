package com.storyengine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.storyengine.scripting.ScriptCatalog;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Local script browser for the profile being edited. */
public final class ScriptLibraryScreen extends Screen {
    private final Screen parent;
    private final int page;
    private List<String> scripts = List.of();
    private EditBox newName;
    private String status = "";

    public ScriptLibraryScreen(Screen parent) {
        this(parent, 0);
    }

    private ScriptLibraryScreen(Screen parent, int page) {
        super(Component.literal("Сценарии TellingEngine"));
        this.parent = parent;
        this.page = Math.max(0, page);
    }

    @Override
    protected void init() {
        scripts = ScriptCatalog.scan();
        int rowCount = Math.max(1, (height - 112) / 24);
        int start = Math.min(page * rowCount, scripts.size());
        int end = Math.min(scripts.size(), start + rowCount);
        for (int i = start; i < end; i++) {
            String name = scripts.get(i);
            addRenderableWidget(new Button(20, 38 + (i - start) * 24, width - 40, 20,
                    Component.literal(name), button -> minecraft.setScreen(new ScriptEditorScreen(this, name))));
        }
        int bottom = height - 48;
        newName = new EditBox(font, 20, bottom, Math.max(90, width - 170), 20, Component.literal("Имя сценария"));
        newName.setMaxLength(100);
        newName.setSuggestion("example.se.kts");
        addRenderableWidget(newName);
        addRenderableWidget(new Button(width - 140, bottom, 120, 20, Component.literal("Создать"), button -> create()));
        addRenderableWidget(new Button(20, height - 24, 65, 20, Component.literal("Назад"), button -> onClose()));
        Button previous = new Button(width - 160, height - 24, 65, 20, Component.literal("<"),
                button -> minecraft.setScreen(new ScriptLibraryScreen(parent, page - 1)));
        previous.active = page > 0;
        addRenderableWidget(previous);
        Button next = new Button(width - 90, height - 24, 65, 20, Component.literal(">"),
                button -> minecraft.setScreen(new ScriptLibraryScreen(parent, page + 1)));
        next.active = end < scripts.size();
        addRenderableWidget(next);
    }

    private void create() {
        String name = newName.getValue().trim().replace('\\', '/');
        if (!name.matches("[A-Za-z0-9_/-]+\\.se\\.kts") || name.contains("..") || name.startsWith("/")) {
            status = "Имя должно заканчиваться на .se.kts и содержать латиницу, цифры, _ или -";
            return;
        }
        if (scripts.contains(name)) {
            status = "Сценарий уже существует — открой его из списка";
            return;
        }
        minecraft.setScreen(new ScriptEditorScreen(this, name));
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(poseStack);
        drawCenteredString(poseStack, font, "Сценарии: config/telling_engine/scripts", width / 2, 14, 0xFFFFFF);
        super.render(poseStack, mouseX, mouseY, partialTick);
        if (!status.isEmpty()) {
            font.draw(poseStack, status, 20, height - 62, 0xFFFF7777);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
