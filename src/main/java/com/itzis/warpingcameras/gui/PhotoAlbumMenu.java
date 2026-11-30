package com.itzis.warpingcameras.gui;

import com.itzis.warpingcameras.item.PhotoItem;
import com.itzis.warpingcameras.registry.ModMenuTypes;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Menu for the shared Photo Album block: 30 photo-only slots + the player's inventory. */
public class PhotoAlbumMenu extends AbstractContainerMenu {

    public static final int SLOTS = 30;

    private final Container container;

    public PhotoAlbumMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(SLOTS));
    }

    public PhotoAlbumMenu(int id, Inventory playerInventory, Container container) {
        super(ModMenuTypes.PHOTO_ALBUM.get(), id);
        this.container = container;
        container.startOpen(playerInventory.player);

        for (int row = 0; row < 5; row++) {
            for (int col = 0; col < 6; col++) {
                int index = col + row * 6;
                this.addSlot(new Slot(container, index, 34 + col * 18, 18 + row * 18) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        return stack.getItem() instanceof PhotoItem && PhotoItem.getMeta(stack) != null;
                    }
                });
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 124 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 178));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack moved = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            moved = stack.copy();
            if (index < SLOTS) {
                if (!this.moveItemStackTo(stack, SLOTS, SLOTS + 36, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, 0, SLOTS, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
            if (stack.getCount() == moved.getCount()) {
                return ItemStack.EMPTY;
            }
            slot.onTake(player, stack);
        }
        return moved;
    }

    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player);
    }
}
