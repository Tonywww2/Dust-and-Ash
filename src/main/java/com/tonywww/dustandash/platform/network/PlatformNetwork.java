package com.tonywww.dustandash.platform.network;

import com.tonywww.dustandash.platform.PlatformIdentifier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
//? if forge {
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;
//?} else {
/*import com.tonywww.dustandash.platform.Platform;
import com.tonywww.dustandash.platform.client.ClientHooks;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
*///?}

/**
 * Messages between client and server. Declare each one in a static field while the mod is constructed; the declaration
 * holds its reader, its writer and, for a client message, a place for the handler that client code fills in.
 * <p>
 * The wire format is what released versions use: on Forge one channel {@code dustandash:main} with ids in the order of
 * declaration, on NeoForge one payload per name, where client messages of the same name are told apart by a number in the
 * order of declaration. Handlers run on the main thread of the receiving side.
 */
public final class PlatformNetwork {
    private static final String PROTOCOL = "3";
    private static final List<Message<?>> MESSAGES = new ArrayList<>();

    private PlatformNetwork() {
    }

    /** A declared message. */
    public static final class Message<M> {
        private final String payload;
        private final int index;
        private final Class<M> type;
        private final BiConsumer<M, FriendlyByteBuf> writer;
        private final Function<FriendlyByteBuf, M> reader;
        /** Set for messages to the server. */
        @Nullable
        private final BiConsumer<M, ServerPlayer> serverHandler;
        /** Set by client code for messages to the client. */
        private Consumer<M> clientHandler = message -> {
        };

        private Message(String payload, Class<M> type, BiConsumer<M, FriendlyByteBuf> writer, Function<FriendlyByteBuf, M> reader,
                        @Nullable BiConsumer<M, ServerPlayer> serverHandler) {
            this.payload = payload;
            this.index = (int) MESSAGES.stream().filter(message -> message.payload.equals(payload)).count();
            this.type = type;
            this.writer = writer;
            this.reader = reader;
            this.serverHandler = serverHandler;
        }

        /** What the client does with the message. Call from client code while the mod is constructed. */
        public void handleOnClient(Consumer<M> handler) {
            this.clientHandler = handler;
        }

        public void sendToServer(M message) {
            PlatformNetwork.sendToServer(this, message);
        }

        public void sendToPlayer(ServerPlayer player, M message) {
            PlatformNetwork.sendToPlayer(player, this, message);
        }
    }

    /** Declares a message from the client. The handler has to check what the sender may do. */
    public static <M> Message<M> toServer(String payload, Class<M> type, BiConsumer<M, FriendlyByteBuf> writer,
                                          Function<FriendlyByteBuf, M> reader, BiConsumer<M, ServerPlayer> handler) {
        return add(new Message<>(payload, type, writer, reader, handler));
    }

    /** Declares a message to a client; see {@link Message#handleOnClient}. */
    public static <M> Message<M> toClient(String payload, Class<M> type, BiConsumer<M, FriendlyByteBuf> writer, Function<FriendlyByteBuf, M> reader) {
        return add(new Message<>(payload, type, writer, reader, null));
    }

    private static <M> Message<M> add(Message<M> message) {
        MESSAGES.add(message);
        return message;
    }

    //? if forge {
    private static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
        .named(PlatformIdentifier.id("main"))
        .serverAcceptedVersions(PROTOCOL::equals)
        .clientAcceptedVersions(PROTOCOL::equals)
        .networkProtocolVersion(() -> PROTOCOL)
        .simpleChannel();

    /** Called by the loader entrypoint during common setup. */
    public static void register() {
        for (int id = 0; id < MESSAGES.size(); id++) {
            register(id, MESSAGES.get(id));
        }
    }

    private static <M> void register(int id, Message<M> message) {
        CHANNEL.messageBuilder(message.type, id, message.serverHandler != null ? NetworkDirection.PLAY_TO_SERVER : NetworkDirection.PLAY_TO_CLIENT)
            .encoder(message.writer)
            .decoder(message.reader)
            .consumerMainThread((value, context) -> receive(message, value, context))
            .add();
    }

    private static <M> void receive(Message<M> message, M value, Supplier<NetworkEvent.Context> context) {
        if (message.serverHandler == null) {
            message.clientHandler.accept(value);
        } else if (context.get().getSender() != null) {
            message.serverHandler.accept(value, context.get().getSender());
        }
        context.get().setPacketHandled(true);
    }

    private static <M> void sendToServer(Message<M> message, M value) {
        CHANNEL.send(PacketDistributor.SERVER.noArg(), value);
    }

    private static <M> void sendToPlayer(ServerPlayer player, Message<M> message, M value) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), value);
    }
    //?} else {
    /*/^* A message on its way: which one it is and its content. ^/
    private record Envelope(Message<?> message, Object value) implements CustomPacketPayload {
        @Override
        public Type<Envelope> type() {
            return payloadType(message.payload);
        }

        @SuppressWarnings("unchecked")
        private void write(FriendlyByteBuf buffer) {
            ((Message<Object>) message).writer.accept(value, buffer);
        }

        @SuppressWarnings("unchecked")
        private void receive(IPayloadContext context) {
            if (message.serverHandler == null) {
                ((Message<Object>) message).clientHandler.accept(value);
            } else if (context.player() instanceof ServerPlayer sender) {
                ((Message<Object>) message).serverHandler.accept(value, sender);
            }
        }
    }

    private static CustomPacketPayload.Type<Envelope> payloadType(String payload) {
        return new CustomPacketPayload.Type<>(PlatformIdentifier.id(payload));
    }

    /^* Called by the loader entrypoint. ^/
    public static void bind(IEventBus modBus) {
        modBus.addListener(PlatformNetwork::register);
    }

    private static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar(PROTOCOL);
        for (Message<?> message : MESSAGES) {
            if (message.serverHandler != null) {
                StreamCodec<RegistryFriendlyByteBuf, Envelope> codec = StreamCodec.of(
                    (buffer, envelope) -> envelope.write(buffer),
                    buffer -> new Envelope(message, message.reader.apply(buffer)));
                registrar.playToServer(payloadType(message.payload), codec, Envelope::receive);
            } else if (message.index == 0) {
                List<Message<?>> group = MESSAGES.stream().filter(other -> other.payload.equals(message.payload)).toList();
                StreamCodec<RegistryFriendlyByteBuf, Envelope> codec = StreamCodec.of((buffer, envelope) -> {
                    buffer.writeVarInt(envelope.message.index);
                    envelope.write(buffer);
                }, buffer -> {
                    int index = buffer.readVarInt();
                    if (index < 0 || index >= group.size()) {
                        throw new IllegalArgumentException("Unknown " + message.payload + " message " + index);
                    }
                    return new Envelope(group.get(index), group.get(index).reader.apply(buffer));
                });
                registrar.playToClient(payloadType(message.payload), codec, Envelope::receive);
            }
        }
    }

    private static <M> void sendToServer(Message<M> message, M value) {
        if (Platform.isPhysicalClient()) {
            ClientHooks.sendToServer(new Envelope(message, value));
        }
    }

    private static <M> void sendToPlayer(ServerPlayer player, Message<M> message, M value) {
        PacketDistributor.sendToPlayer(player, new Envelope(message, value));
    }
    *///?}
}
