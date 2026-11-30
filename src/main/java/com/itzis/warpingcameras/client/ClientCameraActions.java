package com.itzis.warpingcameras.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

/** Client-side entry point for using the camera. */
public final class ClientCameraActions {

    private ClientCameraActions() {}

    public static void onUse(InteractionHand hand, boolean sneaking) {
        if (sneaking) {
            Minecraft.getInstance().setScreen(new PhotoAlbumScreen(hand));
        } else {
            PhotoCapture.captureAndSend(hand);
        }
    }
}
