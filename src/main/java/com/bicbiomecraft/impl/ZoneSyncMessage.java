package com.bicbiomecraft.impl;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ZoneSyncMessage(int chunkX, int chunkZ, int zoneOrdinal) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ZoneSyncMessage> TYPE =
        new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(BicBiomeCraft.MODID, "zone_sync"));

    public static final StreamCodec<ByteBuf, ZoneSyncMessage> STREAM_CODEC =
        StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ZoneSyncMessage::chunkX,
            ByteBufCodecs.VAR_INT, ZoneSyncMessage::chunkZ,
            ByteBufCodecs.VAR_INT, ZoneSyncMessage::zoneOrdinal,
            ZoneSyncMessage::new);

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
