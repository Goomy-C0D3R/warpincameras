package com.itzis.warpingcameras.block.entity;

import com.itzis.warpingcameras.block.PhotoAlbumBlock;
import com.itzis.warpingcameras.item.PhotoItem;
import com.itzis.warpingcameras.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A shared storage block that holds up to 30 Photo items and nothing else. */
public class PhotoAlbumBlockEntity extends BlockEntity implements Container {

    public static final int SIZE = 30;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int openers;

    public PhotoAlbumBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PHOTO_ALBUM.get(), pos, state);
    }

    public static void serverTick(
            Level level, BlockPos pos, BlockState state, PhotoAlbumBlockEntity album) {
        album.updateOpenState();
    }

    @Override
    public void startOpen(Player player) {
        if (!player.isSpectator()) {
            this.openers++;
            this.updateOpenState();
        }
    }

    @Override
    public void stopOpen(Player player) {
        if (!player.isSpectator()) {
            this.openers = Math.max(0, this.openers - 1);
            this.updateOpenState();
        }
    }

    private void updateOpenState() {
        if (this.level == null || this.level.isClientSide) {
            return;
        }
        BlockState state = this.getBlockState();
        if (!(state.getBlock() instanceof PhotoAlbumBlock)) {
            return;
        }
        boolean open = this.openers > 0;
        if (state.getValue(PhotoAlbumBlock.OPEN) != open) {
            this.level.setBlock(this.worldPosition, state.setValue(PhotoAlbumBlock.OPEN, open), 3);
        }
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : this.items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return this.items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(this.items, slot, amount);
        if (!result.isEmpty()) {
            this.setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(this.items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        this.items.set(slot, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.getItem() instanceof PhotoItem && PhotoItem.getMeta(stack) != null;
    }

    @Override
    public boolean stillValid(Player player) {
        if (this.level == null || this.level.getBlockEntity(this.worldPosition) != this) {
            return false;
        }
        return player.distanceToSqr(
                        this.worldPosition.getX() + 0.5D,
                        this.worldPosition.getY() + 0.5D,
                        this.worldPosition.getZ() + 0.5D)
                <= 64.0D;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items.clear();
        ContainerHelper.loadAllItems(tag, this.items, registries);
    }
}
