package com.itzis.warpingcameras.network;

import java.util.UUID;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** A small preview image for a photo, sent before the full-resolution chunks. */
public record UploadPhotoThumbnailPayload(int hand, UUID photoId, UUID transferId, byte[] data)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<UploadPhotoThumbnailPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "upload_photo_thumbnail"));

    public static final StreamCodec<FriendlyByteBuf, UploadPhotoThumbnailPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.hand());
                buf.writeUUID(payload.photoId());
                buf.writeUUID(payload.transferId());
                buf.writeByteArray(payload.data());
            },
            buf -> new UploadPhotoThumbnailPayload(
                    buf.readVarInt(), buf.readUUID(), buf.readUUID(), buf.readByteArray()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
