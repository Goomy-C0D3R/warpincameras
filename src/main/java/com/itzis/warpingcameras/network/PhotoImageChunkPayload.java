package com.itzis.warpingcameras.network;

import java.util.UUID;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** One chunk of a full-resolution photo being sent from server to client for viewing. */
public record PhotoImageChunkPayload(UUID photoId, UUID transferId, int index, int total, byte[] data)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PhotoImageChunkPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "photo_image_chunk"));

    public static final StreamCodec<FriendlyByteBuf, PhotoImageChunkPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.photoId());
                buf.writeUUID(payload.transferId());
                buf.writeVarInt(payload.index());
                buf.writeVarInt(payload.total());
                buf.writeByteArray(payload.data());
            },
            buf -> new PhotoImageChunkPayload(
                    buf.readUUID(),
                    buf.readUUID(),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    buf.readByteArray()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
