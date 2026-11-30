package com.itzis.warpingcameras.network;

import java.util.UUID;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client asks for a photo's small preview image. */
public record RequestThumbnailPayload(UUID photoId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RequestThumbnailPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "request_thumbnail"));

    public static final StreamCodec<FriendlyByteBuf, RequestThumbnailPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeUUID(payload.photoId()),
            buf -> new RequestThumbnailPayload(buf.readUUID()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
