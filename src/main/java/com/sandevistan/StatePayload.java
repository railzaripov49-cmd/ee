package com.sandevistan;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.UUID;

/** Сервер -> клиент: состояние импланта игрока (включён ли, сколько энергии). */
public record StatePayload(UUID uuid, boolean active, float energy) implements CustomPayload {
    public static final CustomPayload.Id<StatePayload> ID =
            new CustomPayload.Id<>(Identifier.of("sandevistan", "state"));

    public static final PacketCodec<RegistryByteBuf, StatePayload> CODEC =
            PacketCodec.of(StatePayload::write, StatePayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeUuid(uuid);
        buf.writeBoolean(active);
        buf.writeFloat(energy);
    }

    private static StatePayload read(RegistryByteBuf buf) {
        return new StatePayload(buf.readUuid(), buf.readBoolean(), buf.readFloat());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
