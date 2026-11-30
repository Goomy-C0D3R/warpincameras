package com.itzis.warpingcameras.registry;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.item.CameraItem;
import com.itzis.warpingcameras.item.CameraTier;
import com.itzis.warpingcameras.item.PhotoItem;

import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    private ModItems() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(WarpingCameras.MODID);

    public static final DeferredHolder<Item, CameraItem> CAMERA = ITEMS.register(
            "camera", () -> new CameraItem(CameraTier.BASIC, new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, CameraItem> ADVANCED_CAMERA = ITEMS.register(
            "advanced_camera", () -> new CameraItem(CameraTier.ADVANCED, new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, CameraItem> ELITE_CAMERA = ITEMS.register(
            "elite_camera", () -> new CameraItem(CameraTier.ELITE, new Item.Properties().stacksTo(1)));

    public static final DeferredHolder<Item, PhotoItem> PHOTO =
            ITEMS.register("photo", () -> new PhotoItem(new Item.Properties().stacksTo(1)));
}
