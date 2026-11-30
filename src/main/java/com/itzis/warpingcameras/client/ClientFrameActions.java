package com.itzis.warpingcameras.client;

import com.itzis.warpingcameras.block.entity.PhotoFrameBlockEntity;
import com.itzis.warpingcameras.network.FillFramePayload;
import com.itzis.warpingcameras.photo.PhotoMeta;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public final class ClientFrameActions {

    private ClientFrameActions() {}

    public static void openFillChooser(BlockPos pos) {
        Minecraft.getInstance().setScreen(new PhotoChooserScreen(
                Component.translatable("screen.warpingcameras.choose_photo"),
                slot -> {
                    PacketDistributor.sendToServer(new FillFramePayload(pos, slot));
                    return null;
                },
                null));
    }

    public static void startEnter(BlockPos pos) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            return;
        }
        if (ClientEnterAnimation.isActive()) {
            return;
        }
        if (minecraft.level.getBlockEntity(pos) instanceof PhotoFrameBlockEntity frame) {
            PhotoMeta meta = frame.getPhoto();
            if (meta == null) {
                return;
            }
            ClientPhotoCache.Entry entry = ClientPhotoCache.get(meta.id());
            if (entry == null) {
                entry = ClientPhotoCache.getThumb(meta.id());
            }
            ClientEnterAnimation.start(entry, pos);
        }
    }
}
