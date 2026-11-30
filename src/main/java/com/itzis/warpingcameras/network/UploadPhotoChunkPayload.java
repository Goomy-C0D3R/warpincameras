package com.itzis.warpingcameras.network;

import java.util.UUID;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** One chunk of a full-resolution photo being uploaded from client to server. */
public record UploadPhotoChunkPayload(
        int hand, UUID photoId, UUID transferId, int index, int total, byte[] data)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<UploadPhotoChunkPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "upload_photo_chunk"));

    public static final StreamCodec<FriendlyByteBuf, UploadPhotoChunkPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.hand());
                buf.writeUUID(payload.photoId());
                buf.writeUUID(payload.transferId());
                buf.writeVarInt(payload.index());
                buf.writeVarInt(payload.total());
                buf.writeByteArray(payload.data());
            },
            buf -> new UploadPhotoChunkPayload(
                    buf.readVarInt(),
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
