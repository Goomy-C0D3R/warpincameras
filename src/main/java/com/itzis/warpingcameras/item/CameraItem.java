package com.itzis.warpingcameras.item;

import java.util.List;

import com.itzis.warpingcameras.client.ClientCameraActions;
import com.itzis.warpingcameras.photo.CameraPhotos;
import com.itzis.warpingcameras.registry.ModDataComponents;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Right-click to snap a photo. Sneak + right-click to open the photo album. Each teleport uses one
 * charge, and the camera breaks when its last charge is spent.
 */
public class CameraItem extends Item {

    private final CameraTier tier;

    public CameraItem(CameraTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public CameraTier getTier() {
        return this.tier;
    }

    public int teleportsLeft(ItemStack stack) {
        return stack.getOrDefault(
                ModDataComponents.CAMERA_CHARGES.get(), this.tier.maxTeleports());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            ClientCameraActions.onUse(hand, player.isShiftKeyDown());
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int charges = teleportsLeft(stack);
        int photos = stack
                .getOrDefault(ModDataComponents.CAMERA_PHOTOS.get(), CameraPhotos.EMPTY)
                .photos()
                .size();
        tooltip.add(Component.translatable("tooltip.warpingcameras.tier", Component.translatable(this.tier.nameKey())));
        tooltip.add(Component.translatable("tooltip.warpingcameras.teleports", charges, this.tier.maxTeleports()));
        tooltip.add(Component.translatable("tooltip.warpingcameras.photos", photos, CameraPhotos.MAX_PHOTOS));
    }
}
