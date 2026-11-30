package com.itzis.warpingcameras.network;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client asks to put the Photo item from a specific inventory slot into a Photo Frame. */
public record FillFramePayload(BlockPos pos, int slot) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<FillFramePayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "fill_frame"));

    public static final StreamCodec<FriendlyByteBuf, FillFramePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> {
                buf.writeBlockPos(payload.pos());
                buf.writeVarInt(payload.slot());
            },
            buf -> new FillFramePayload(buf.readBlockPos(), buf.readVarInt()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
