package com.itzis.warpingcameras.registry;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.block.PhotoAlbumBlock;
import com.itzis.warpingcameras.block.PhotoFrameBlock;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {

    private ModBlocks() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(WarpingCameras.MODID);
    public static final DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(WarpingCameras.MODID);

    public static final DeferredHolder<Block, PhotoFrameBlock> PHOTO_FRAME =
            BLOCKS.register("photo_frame", () -> new PhotoFrameBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredHolder<Item, BlockItem> PHOTO_FRAME_ITEM =
            BLOCK_ITEMS.register(
                    "photo_frame", () -> new BlockItem(PHOTO_FRAME.get(), new Item.Properties()));

    public static final DeferredHolder<Block, PhotoAlbumBlock> PHOTO_ALBUM =
            BLOCKS.register("photo_album", () -> new PhotoAlbumBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(1.0F)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final DeferredHolder<Item, BlockItem> PHOTO_ALBUM_ITEM =
            BLOCK_ITEMS.register(
                    "photo_album", () -> new BlockItem(PHOTO_ALBUM.get(), new Item.Properties()));
}
