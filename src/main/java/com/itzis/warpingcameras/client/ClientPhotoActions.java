package com.itzis.warpingcameras.client;

import com.itzis.warpingcameras.item.PhotoItem;
import com.itzis.warpingcameras.photo.PhotoMeta;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Client-side actions for Photo items. */
public final class ClientPhotoActions {

    private ClientPhotoActions() {}

    public static void openItemLabel(InteractionHand hand) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        PhotoMeta meta = PhotoItem.getMeta(stack);
        if (meta == null) {
            return;
        }
        Minecraft.getInstance().setScreen(new PhotoLabelScreen(hand, meta.id(), meta.label(), true));
    }
}
