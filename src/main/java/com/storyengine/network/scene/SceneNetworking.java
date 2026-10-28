package com.storyengine.network.scene;

import com.storyengine.StoryEngineMod;
import com.storyengine.network.PacketLimits;
import com.storyengine.network.QuestNetworking;
import com.storyengine.runtime.scene.SceneChoiceRequest;
import com.storyengine.runtime.scene.SceneInstance;
import com.storyengine.runtime.scene.SceneRuntimeListener;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/** Сетевой адаптер scene runtime. Вся проверка выбора выполняется на сервере. */
public final class SceneNetworking {
    private static final int CHOICE_PACKET_ID = 15;
    private static final int SUBMIT_PACKET_ID = 16;
    private static final int MAX_TEXT_LENGTH = 512;
    private static final int MAX_OPTIONS = 32;
    private static boolean registered;

    private SceneNetworking() { }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        QuestNetworking.CHANNEL.registerMessage(CHOICE_PACKET_ID, S2CSceneChoicePacket.class,
                S2CSceneChoicePacket::encode, S2CSceneChoicePacket::decode, S2CSceneChoicePacket::handle);
        QuestNetworking.CHANNEL.registerMessage(SUBMIT_PACKET_ID, C2SSubmitSceneChoicePacket.class,
                C2SSubmitSceneChoicePacket::encode, C2SSubmitSceneChoicePacket::decode, C2SSubmitSceneChoicePacket::handle);
        StoryEngineMod.SCENE_RUNTIME.addListener(new SceneRuntimeListener() {
            @Override
            public void onChoiceRequired(SceneInstance instance, SceneChoiceRequest request) {
                if (instance.ownerId() == null) {
                    return;
                }
                try {
                    UUID owner = UUID.fromString(instance.ownerId());
                    if (ServerLifecycleHooks.getCurrentServer() != null) {
                        ServerPlayer player = ServerLifecycleHooks.getCurrentServer().getPlayerList().getPlayer(owner);
                        if (player != null) {
                            sendChoice(player, instance, request);
                            StoryEngineMod.SCENE_RUNTIME.markChoiceReported(instance.instanceId(), request.id());
                        }
                    }
                } catch (IllegalArgumentException ignored) {
                    // Некорректный ownerId не должен ломать серверный tick.
                }
            }
        });
    }

    private static void sendChoice(ServerPlayer player, SceneInstance instance, SceneChoiceRequest request) {
        QuestNetworking.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2CSceneChoicePacket(instance.instanceId(), request));
    }

    private static String readLimited(FriendlyByteBuf buffer) {
        return buffer.readUtf(MAX_TEXT_LENGTH);
    }

    private static void writeLimited(FriendlyByteBuf buffer, String value) {
        String safe = value == null ? "" : value;
        if (safe.length() > MAX_TEXT_LENGTH) {
            throw new IllegalArgumentException("Scene packet string is too long");
        }
        buffer.writeUtf(safe);
    }

    public static final class S2CSceneChoicePacket {
        public final UUID instanceId;
        public final String choiceId;
        public final String title;
        public final List<Option> options;

        public S2CSceneChoicePacket(UUID instanceId, SceneChoiceRequest request) {
            this.instanceId = instanceId;
            this.choiceId = request.id();
            this.title = request.title();
            List<Option> copy = new ArrayList<>();
            for (var option : request.options().entrySet()) {
                copy.add(new Option(option.getKey(), option.getValue()));
            }
            this.options = List.copyOf(copy);
        }

        private S2CSceneChoicePacket(UUID instanceId, String choiceId, String title, List<Option> options) {
            this.instanceId = instanceId;
            this.choiceId = choiceId;
            this.title = title;
            this.options = List.copyOf(options);
        }

        public static void encode(S2CSceneChoicePacket packet, FriendlyByteBuf buffer) {
            buffer.writeUUID(packet.instanceId);
            writeLimited(buffer, packet.choiceId);
            writeLimited(buffer, packet.title);
            buffer.writeInt(PacketLimits.checkedSize(packet.options.size(), MAX_OPTIONS));
            for (Option option : packet.options) {
                writeLimited(buffer, option.id());
                writeLimited(buffer, option.label());
            }
        }

        public static S2CSceneChoicePacket decode(FriendlyByteBuf buffer) {
            UUID instanceId = buffer.readUUID();
            String choiceId = readLimited(buffer);
            String title = readLimited(buffer);
            int count = PacketLimits.checkedSize(buffer.readInt(), MAX_OPTIONS);
            List<Option> options = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                options.add(new Option(readLimited(buffer), readLimited(buffer)));
            }
            return new S2CSceneChoicePacket(instanceId, choiceId, title, options);
        }

        public static void handle(S2CSceneChoicePacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                if (context.getDirection() == NetworkDirection.PLAY_TO_CLIENT) {
                    com.storyengine.client.SceneChoiceScreen.open(packet);
                }
            });
            context.setPacketHandled(true);
        }

        public record Option(String id, String label) { }
    }

    public static final class C2SSubmitSceneChoicePacket {
        public final UUID instanceId;
        public final String choiceId;
        public final String optionId;

        public C2SSubmitSceneChoicePacket(UUID instanceId, String choiceId, String optionId) {
            this.instanceId = instanceId;
            this.choiceId = choiceId;
            this.optionId = optionId;
        }

        public static void encode(C2SSubmitSceneChoicePacket packet, FriendlyByteBuf buffer) {
            buffer.writeUUID(packet.instanceId);
            writeLimited(buffer, packet.choiceId);
            writeLimited(buffer, packet.optionId);
        }

        public static C2SSubmitSceneChoicePacket decode(FriendlyByteBuf buffer) {
            return new C2SSubmitSceneChoicePacket(buffer.readUUID(), readLimited(buffer), readLimited(buffer));
        }

        public static void handle(C2SSubmitSceneChoicePacket packet, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player != null && !player.level.isClientSide) {
                    StoryEngineMod.SCENE_RUNTIME.submitChoice(packet.instanceId,
                            player.getUUID().toString(), packet.choiceId, packet.optionId);
                }
            });
            context.setPacketHandled(true);
        }
    }
}
