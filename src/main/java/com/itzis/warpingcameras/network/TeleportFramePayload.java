package com.itzis.warpingcameras.network;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client enters a filled Photo Frame: server teleports the player and destroys the frame. */
public record TeleportFramePayload(BlockPos pos) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<TeleportFramePayload> TYPE =
            new CustomPacketPayload.Type<>(
                    ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "teleport_frame"));

    public static final StreamCodec<FriendlyByteBuf, TeleportFramePayload> STREAM_CODEC = StreamCodec.of(
            (buf, payload) -> buf.writeBlockPos(payload.pos()),
            buf -> new TeleportFramePayload(buf.readBlockPos()));

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
