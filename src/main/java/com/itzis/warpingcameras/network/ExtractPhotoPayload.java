package com.itzis.warpingcameras.network;

import java.util.UUID;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client asks to take a photo out of the held camera and turn it into a Photo item. */
public record ExtractPhotoPayload(int hand, UUID photoId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<ExtractPhotoPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "extract_photo"));

    public static final StreamCodec<FriendlyByteBuf, ExtractPhotoPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.hand());
                buf.writeUUID(payload.photoId());
            },
            buf -> new ExtractPhotoPayload(buf.readVarInt(), buf.readUUID()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
