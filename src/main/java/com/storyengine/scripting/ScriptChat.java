package com.storyengine.scripting;

import com.storyengine.runtime.scene.SceneContext;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.Objects;
import java.util.UUID;

/** Server-side chat output for a player-owned scene. */
public final class ScriptChat {
    private ScriptChat() { }

    public static boolean send(SceneContext context, String text) {
        Objects.requireNonNull(context, "context");
        Objects.requireNonNull(text, "text");
        if (text.length() > 1024) {
            throw new IllegalArgumentException("Chat message must not exceed 1024 characters");
        }
        String ownerId = context.ownerId();
        if (ownerId == null) {
            throw new IllegalStateException("Chat requires a player-owned scene");
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return false;
        }
        UUID id = UUID.fromString(ownerId);
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        if (player == null) {
            return false;
        }
        player.sendSystemMessage(Component.literal(text));
        return true;
    }
}
