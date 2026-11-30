package com.itzis.warpingcameras;

import org.slf4j.Logger;

import com.itzis.warpingcameras.network.ModPayloads;
import com.itzis.warpingcameras.registry.ModBlockEntities;
import com.itzis.warpingcameras.registry.ModBlocks;
import com.itzis.warpingcameras.registry.ModDataComponents;
import com.itzis.warpingcameras.registry.ModItems;
import com.itzis.warpingcameras.registry.ModMenuTypes;
import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(WarpingCameras.MODID)
public class WarpingCameras {

    public static final String MODID = "warpingcameras";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB =
            CREATIVE_TABS.register("warpingcameras", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.warpingcameras"))
                    .icon(() -> new ItemStack(ModItems.CAMERA.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.CAMERA.get());
                        output.accept(ModItems.ADVANCED_CAMERA.get());
                        output.accept(ModItems.ELITE_CAMERA.get());
                        output.accept(ModBlocks.PHOTO_FRAME_ITEM.get());
                        output.accept(ModBlocks.PHOTO_ALBUM_ITEM.get());
                        output.accept(ModItems.PHOTO.get());
                    })
                    .build());

    public WarpingCameras(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.BLOCK_ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenuTypes.MENUS.register(modEventBus);
        CREATIVE_TABS.register(modEventBus);
        modEventBus.addListener(ModPayloads::register);
        LOGGER.info("WarpingCameras: loaded");
    }
}
