package com.itzis.warpingcameras.item;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.itzis.warpingcameras.client.ClientPhotoActions;
import com.itzis.warpingcameras.photo.PhotoMeta;
import com.itzis.warpingcameras.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A single physical photo. Holds one {@link PhotoMeta} and can be shared between players. */
public class PhotoItem extends Item {

    public PhotoItem(Properties properties) {
        super(properties);
    }

    public static PhotoMeta getMeta(ItemStack stack) {
        return stack.get(ModDataComponents.PHOTO_META.get());
    }

    public static ItemStack create(PhotoMeta meta) {
        ItemStack stack = new ItemStack(com.itzis.warpingcameras.registry.ModItems.PHOTO.get());
        stack.set(ModDataComponents.PHOTO_META.get(), meta);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        PhotoMeta meta = getMeta(stack);
        if (meta != null && meta.hasLabel()) {
            return Component.literal(meta.label()).withStyle(ChatFormatting.AQUA);
        }
        return super.getName(stack);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide && getMeta(stack) != null) {
            ClientPhotoActions.openItemLabel(hand);
        }
        return InteractionResultHolder.success(stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        PhotoMeta meta = getMeta(stack);
        if (meta == null) {
            tooltip.add(Component.translatable("tooltip.warpingcameras.empty_photo"));
            return;
        }
        tooltip.add(Component.translatable(
                "screen.warpingcameras.coords", format(meta.x()), format(meta.y()), format(meta.z())));
        tooltip.add(Component.translatable(
                "screen.warpingcameras.dimension", meta.dimension().location().getPath()));
        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(meta.timestamp()));
        tooltip.add(Component.translatable("screen.warpingcameras.taken", date));
        tooltip.add(Component.translatable("tooltip.warpingcameras.right_click_label"));
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
