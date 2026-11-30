package com.itzis.warpingcameras.network;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client asks the server for the list of photos currently on the held camera. */
public record RequestAlbumPayload(int hand) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<RequestAlbumPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "request_album"));

    public static final StreamCodec<FriendlyByteBuf, RequestAlbumPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeVarInt(payload.hand()),
            buf -> new RequestAlbumPayload(buf.readVarInt()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
