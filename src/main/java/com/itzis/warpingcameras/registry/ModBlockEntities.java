package com.itzis.warpingcameras.registry;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.block.entity.PhotoAlbumBlockEntity;
import com.itzis.warpingcameras.block.entity.PhotoFrameBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {

    private ModBlockEntities() {}

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, WarpingCameras.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhotoFrameBlockEntity>> PHOTO_FRAME =
            BLOCK_ENTITIES.register(
                    "photo_frame",
                    () -> BlockEntityType.Builder.of(
                                    PhotoFrameBlockEntity::new, ModBlocks.PHOTO_FRAME.get())
                            .build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PhotoAlbumBlockEntity>> PHOTO_ALBUM =
            BLOCK_ENTITIES.register(
                    "photo_album",
                    () -> BlockEntityType.Builder.of(
                                    PhotoAlbumBlockEntity::new, ModBlocks.PHOTO_ALBUM.get())
                            .build(null));
}
