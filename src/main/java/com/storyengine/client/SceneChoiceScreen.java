package com.storyengine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.storyengine.network.QuestNetworking;
import com.storyengine.network.scene.SceneNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Минимальный GUI выбора сцены; сервер остаётся источником истины. */
public final class SceneChoiceScreen extends Screen {
    private final SceneNetworking.S2CSceneChoicePacket packet;
    private final List<Rect> buttons = new ArrayList<>();

    private SceneChoiceScreen(SceneNetworking.S2CSceneChoicePacket packet) {
        super(Component.literal(packet.title));
        this.packet = packet;
    }

    public static void open(SceneNetworking.S2CSceneChoicePacket packet) {
        if (packet != null) {
            Minecraft.getInstance().setScreen(new SceneChoiceScreen(packet));
        }
    }

    @Override
    protected void init() {
        buttons.clear();
        int width = Math.min(360, this.width - 40);
        int x = (this.width - width) / 2;
        int y = Math.max(40, (this.height - packet.options.size() * 28) / 2);
        for (int i = 0; i < packet.options.size(); i++) {
            buttons.add(new Rect(x, y + i * 28, width, 22, i));
        }
    }

    @Override
    public void render(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(poseStack);
        int titleWidth = font.width(packet.title);
        font.draw(poseStack, packet.title, (width - titleWidth) / 2f, 20, 0xFFFFFFFF);
        for (Rect rect : buttons) {
            boolean hover = rect.contains(mouseX, mouseY);
            fill(poseStack, rect.x, rect.y, rect.x + rect.width, rect.y + rect.height,
                    hover ? 0xFF4A6A8A : 0xFF263747);
            String label = packet.options.get(rect.index).label();
            font.draw(poseStack, label, rect.x + 8, rect.y + 7, 0xFFFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (Rect rect : buttons) {
                if (rect.contains(mouseX, mouseY)) {
                    submit(rect.index);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode >= 49 && keyCode <= 57) {
            int index = keyCode - 49;
            if (index < packet.options.size()) {
                submit(index);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void submit(int index) {
        if (index < 0 || index >= packet.options.size()) {
            return;
        }
        SceneNetworking.S2CSceneChoicePacket.Option option = packet.options.get(index);
        QuestNetworking.CHANNEL.sendToServer(new SceneNetworking.C2SSubmitSceneChoicePacket(
                packet.instanceId, packet.choiceId, option.id()));
        Minecraft.getInstance().setScreen(null);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record Rect(int x, int y, int width, int height, int index) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
        }
    }
}
