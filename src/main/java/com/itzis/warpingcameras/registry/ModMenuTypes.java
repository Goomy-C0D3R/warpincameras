package com.itzis.warpingcameras.registry;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.gui.PhotoAlbumMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenuTypes {

    private ModMenuTypes() {}

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, WarpingCameras.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<PhotoAlbumMenu>> PHOTO_ALBUM =
            MENUS.register(
                    "photo_album", () -> new MenuType<>(PhotoAlbumMenu::new, FeatureFlags.VANILLA_SET));
}
