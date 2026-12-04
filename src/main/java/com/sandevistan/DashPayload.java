package com.sandevistan;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Клиент -> сервер: рывок. Направление задаётся WASD (вперёд/вбок). */
public record DashPayload(float forward, float sideways) implements CustomPayload {
    public static final CustomPayload.Id<DashPayload> ID =
            new CustomPayload.Id<>(Identifier.of("sandevistan", "dash"));

    public static final PacketCodec<RegistryByteBuf, DashPayload> CODEC =
            PacketCodec.of(DashPayload::write, DashPayload::read);

    private void write(RegistryByteBuf buf) {
        buf.writeFloat(forward);
        buf.writeFloat(sideways);
    }

    private static DashPayload read(RegistryByteBuf buf) {
        return new DashPayload(buf.readFloat(), buf.readFloat());
    }

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() {
        return ID;
    }
}
