package com.itzis.warpingcameras.network;

import java.util.UUID;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client asks the server to teleport the player to the location of a stored photo. */
public record TeleportToPhotoPayload(int hand, UUID photoId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<TeleportToPhotoPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "teleport_to_photo"));

    public static final StreamCodec<FriendlyByteBuf, TeleportToPhotoPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.hand());
                buf.writeUUID(payload.photoId());
            },
            buf -> new TeleportToPhotoPayload(buf.readVarInt(), buf.readUUID()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
