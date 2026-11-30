package com.itzis.warpingcameras.network;

import java.util.UUID;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server sends a photo's small preview image (single packet, always small). */
public record PhotoThumbnailPayload(UUID photoId, byte[] data) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<PhotoThumbnailPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "photo_thumbnail"));

    public static final StreamCodec<FriendlyByteBuf, PhotoThumbnailPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeUUID(payload.photoId());
                buf.writeByteArray(payload.data());
            },
            buf -> new PhotoThumbnailPayload(buf.readUUID(), buf.readByteArray()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
