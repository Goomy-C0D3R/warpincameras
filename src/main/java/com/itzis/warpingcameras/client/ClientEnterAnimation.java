package com.itzis.warpingcameras.client;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import com.itzis.warpingcameras.network.TeleportFramePayload;
import com.mojang.math.Axis;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Super-Mario-64-style "enter the painting" transition: the photo spins and zooms in while the
 * screen whites out, then we send the teleport partway through so the world swap is hidden.
 */
public final class ClientEnterAnimation {

    private static final long ZOOM_MS = 650L;
    private static final long HOLD_MS = 820L;
    private static final long TOTAL_MS = 1250L;
    private static final long TELEPORT_DELAY_MS = 420L;

    private static ClientPhotoCache.Entry entry;
    private static long start = -1L;

    private ClientEnterAnimation() {}

    public static boolean isActive() {
        return start >= 0L;
    }

    public static void start(ClientPhotoCache.Entry target, BlockPos pos) {
        if (start >= 0L) {
            return;
        }
        entry = target;
        start = Util.getMillis();
        CompletableFuture.delayedExecutor(TELEPORT_DELAY_MS, TimeUnit.MILLISECONDS)
                .execute(() -> Minecraft.getInstance().execute(() -> {
                    try {
                        if (Minecraft.getInstance().getConnection() != null) {
                            PacketDistributor.sendToServer(new TeleportFramePayload(pos));
                        }
                    } catch (Throwable ignored) {
                        // player left / no connection
                    }
                }));
    }

    public static void render(GuiGraphics graphics, int width, int height) {
        if (start < 0L) {
            return;
        }
        long elapsed = Util.getMillis() - start;
        if (elapsed >= TOTAL_MS) {
            start = -1L;
            entry = null;
            return;
        }

        if (elapsed < ZOOM_MS) {
            float progress = (float) elapsed / (float) ZOOM_MS;
            if (entry != null) {
                float base = Math.min(width, height) * 0.28F;
                float aspect = (float) entry.width() / (float) entry.height();
                float drawWidth = aspect >= 1.0F ? base : base * aspect;
                float drawHeight = aspect >= 1.0F ? base / aspect : base;
                float scale = 1.0F + progress * 4.0F;
                float spin = progress * 720.0F;
                var pose = graphics.pose();
                pose.pushPose();
                pose.translate(width / 2.0F, height / 2.0F, 0.0F);
                pose.mulPose(Axis.ZP.rotationDegrees(spin));
                pose.scale(scale, scale, 1.0F);
                int w = Math.max(1, (int) drawWidth);
                int h = Math.max(1, (int) drawHeight);
                graphics.blit(
                        entry.location(),
                        -w / 2,
                        -h / 2,
                        w,
                        h,
                        0.0F,
                        0.0F,
                        entry.width(),
                        entry.height(),
                        entry.width(),
                        entry.height());
                pose.popPose();
            }
            int alpha = (int) (progress * 255.0F);
            graphics.fill(0, 0, width, height, (alpha << 24) | 0xFFFFFF);
            return;
        }

        float fade;
        if (elapsed < HOLD_MS) {
            fade = 1.0F;
        } else {
            fade = 1.0F - (float) (elapsed - HOLD_MS) / (float) (TOTAL_MS - HOLD_MS);
        }
        fade = Math.max(0.0F, Math.min(1.0F, fade));
        int alpha = (int) (fade * 255.0F);
        graphics.fill(0, 0, width, height, (alpha << 24) | 0xFFFFFF);
    }
}
