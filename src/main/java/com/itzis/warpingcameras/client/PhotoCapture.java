package com.itzis.warpingcameras.client;

import java.util.UUID;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.network.PhotoTransfer;
import com.itzis.warpingcameras.network.UploadPhotoChunkPayload;
import com.itzis.warpingcameras.network.UploadPhotoThumbnailPayload;
import com.itzis.warpingcameras.photo.PhotoMeta;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Grabs the current frame from the game's framebuffer (no screenshot file on disk) at full
 * resolution. A small thumbnail is produced instantly for preview, while the full-res PNG is
 * encoded off the render thread.
 */
public final class PhotoCapture {

    private static final int THUMBNAIL_WIDTH = 256;

    private PhotoCapture() {}

    public static void captureAndSend(InteractionHand hand) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null) {
            return;
        }

        NativeImage image;
        try {
            image = Screenshot.takeScreenshot(minecraft.getMainRenderTarget());
        } catch (Throwable t) {
            WarpingCameras.LOGGER.error("Failed to capture photo", t);
            return;
        }

        ClientEvents.triggerFlash();

        UUID photoId = UUID.randomUUID();
        PhotoMeta localMeta = new PhotoMeta(
                photoId,
                player.level().dimension(),
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYRot(),
                player.getXRot(),
                System.currentTimeMillis(),
                "");
        ClientCaptures.add(localMeta);

        byte[] thumbPng = buildThumbnail(photoId, image);
        UUID transferId = UUID.randomUUID();
        if (thumbPng != null) {
            PacketDistributor.sendToServer(new UploadPhotoThumbnailPayload(
                    hand.ordinal(), photoId, transferId, thumbPng));
        }

        final NativeImage captured = image;
        Util.ioPool().execute(() -> {
            byte[] png;
            try {
                png = captured.asByteArray();
            } catch (Throwable t) {
                WarpingCameras.LOGGER.error("Failed to encode photo", t);
                return;
            } finally {
                captured.close();
            }
            if (png.length == 0) {
                return;
            }
            Minecraft.getInstance().execute(() -> {
                ClientPhotoCache.cacheLocal(photoId, png);
                sendChunks(hand, photoId, transferId, png);
            });
        });
    }

    private static byte[] buildThumbnail(UUID photoId, NativeImage source) {
        NativeImage thumb = null;
        try {
            int sw = source.getWidth();
            int sh = source.getHeight();
            int dw = Math.min(THUMBNAIL_WIDTH, sw);
            int dh = Math.max(1, (int) Math.round((double) sh * dw / sw));
            thumb = new NativeImage(dw, dh, false);
            for (int y = 0; y < dh; y++) {
                int sy = Math.min(sh - 1, (int) ((long) y * sh / dh));
                for (int x = 0; x < dw; x++) {
                    int sx = Math.min(sw - 1, (int) ((long) x * sw / dw));
                    thumb.setPixelRGBA(x, y, source.getPixelRGBA(sx, sy));
                }
            }
            byte[] png = thumb.asByteArray();
            ClientPhotoCache.cacheThumbTexture(photoId, thumb);
            return png;
        } catch (Throwable t) {
            WarpingCameras.LOGGER.error("Failed to build thumbnail", t);
            if (thumb != null) {
                thumb.close();
            }
            return null;
        }
    }

    private static void sendChunks(InteractionHand hand, UUID photoId, UUID transferId, byte[] png) {
        int total = PhotoTransfer.chunkCount(png.length);
        for (int i = 0; i < total; i++) {
            PacketDistributor.sendToServer(new UploadPhotoChunkPayload(
                    hand.ordinal(), photoId, transferId, i, total, PhotoTransfer.chunk(png, i)));
        }
    }
}
