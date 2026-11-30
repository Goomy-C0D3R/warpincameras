package com.itzis.warpingcameras.network;

import java.util.UUID;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client sets the label of a photo, either inside a camera or on a held Photo item. */
public record SetPhotoLabelPayload(int hand, UUID photoId, String label, boolean itemMode)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SetPhotoLabelPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "set_photo_label"));

    public static final StreamCodec<FriendlyByteBuf, SetPhotoLabelPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.hand());
                buf.writeBoolean(payload.itemMode());
                buf.writeUUID(payload.photoId());
                buf.writeUtf(payload.label() == null ? "" : payload.label());
            },
            buf -> {
                int hand = buf.readVarInt();
                boolean itemMode = buf.readBoolean();
                UUID photoId = buf.readUUID();
                String label = buf.readUtf();
                return new SetPhotoLabelPayload(hand, photoId, label, itemMode);
            });

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
