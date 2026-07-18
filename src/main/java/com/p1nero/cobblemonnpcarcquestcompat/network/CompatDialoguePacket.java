package com.p1nero.cobblemonnpcarcquestcompat.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server-safe Arc Quest dialogue node payload used on dedicated servers. */
public record CompatDialoguePacket(
        String dialogueId,
        Component speaker,
        Component text,
        Component[] choices,
        boolean terminal,
        boolean autoNext,
        int delayMs,
        int entityId,
        boolean close
) implements CustomPacketPayload {
    public static final Type<CompatDialoguePacket> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath("cobblemonnpcarcquestcompat", "arc_quest_dialogue"));

    public static final StreamCodec<RegistryFriendlyByteBuf, CompatDialoguePacket> STREAM_CODEC =
            StreamCodec.ofMember(CompatDialoguePacket::encode, CompatDialoguePacket::decode);

    public CompatDialoguePacket(String dialogueId, Component speaker, Component text,
                                Component[] choices, boolean terminal, boolean autoNext,
                                int delayMs, int entityId) {
        this(dialogueId, speaker, text, choices, terminal, autoNext, delayMs, entityId, false);
    }

    public static CompatDialoguePacket closePacket() {
        return new CompatDialoguePacket("", Component.empty(), Component.empty(),
                new Component[0], true, false, 0, -1, true);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private void encode(RegistryFriendlyByteBuf buffer) {
        buffer.writeUtf(dialogueId);
        ComponentSerialization.STREAM_CODEC.encode(buffer, speaker);
        ComponentSerialization.STREAM_CODEC.encode(buffer, text);
        buffer.writeVarInt(choices.length);
        for (Component choice : choices) ComponentSerialization.STREAM_CODEC.encode(buffer, choice);
        buffer.writeBoolean(terminal);
        buffer.writeBoolean(autoNext);
        buffer.writeVarInt(Math.max(0, delayMs));
        buffer.writeInt(entityId);
        buffer.writeBoolean(close);
    }

    private static CompatDialoguePacket decode(RegistryFriendlyByteBuf buffer) {
        String dialogueId = buffer.readUtf();
        Component speaker = ComponentSerialization.STREAM_CODEC.decode(buffer);
        Component text = ComponentSerialization.STREAM_CODEC.decode(buffer);
        int count = buffer.readVarInt();
        Component[] choices = new Component[count];
        for (int i = 0; i < count; i++) choices[i] = ComponentSerialization.STREAM_CODEC.decode(buffer);
        return new CompatDialoguePacket(dialogueId, speaker, text, choices,
                buffer.readBoolean(), buffer.readBoolean(), buffer.readVarInt(), buffer.readInt(), buffer.readBoolean());
    }
}
