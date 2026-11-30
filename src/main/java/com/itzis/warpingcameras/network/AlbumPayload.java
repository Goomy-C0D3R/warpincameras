package com.itzis.warpingcameras.network;

import java.util.ArrayList;
import java.util.List;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.photo.PhotoMeta;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Server sends the list of photos on the camera (plus its remaining teleports) to the client. */
public record AlbumPayload(
        int hand, List<PhotoMeta> photos, int remainingTeleports, int maxTeleports)
        implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<AlbumPayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "album"));

    public static final StreamCodec<FriendlyByteBuf, AlbumPayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeVarInt(payload.hand());
                buf.writeVarInt(payload.photos().size());
                for (PhotoMeta meta : payload.photos()) {
                    PhotoMeta.STREAM_CODEC.encode(buf, meta);
                }
                buf.writeVarInt(payload.remainingTeleports());
                buf.writeVarInt(payload.maxTeleports());
            },
            buf -> {
                int hand = buf.readVarInt();
                int size = buf.readVarInt();
                List<PhotoMeta> list = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    list.add(PhotoMeta.STREAM_CODEC.decode(buf));
                }
                int remaining = buf.readVarInt();
                int max = buf.readVarInt();
                return new AlbumPayload(hand, list, remaining, max);
            });

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
