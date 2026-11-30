package com.itzis.warpingcameras.network;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client asks to insert the Photo item in a specific inventory slot into the held camera. */
public record InsertPhotoPayload(int hand, int slot) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<InsertPhotoPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "insert_photo"));

    public static final StreamCodec<FriendlyByteBuf, InsertPhotoPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.hand());
                buf.writeVarInt(payload.slot());
            },
            buf -> new InsertPhotoPayload(buf.readVarInt(), buf.readVarInt()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
