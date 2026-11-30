package com.itzis.warpingcameras.client;

import com.itzis.warpingcameras.gui.PhotoAlbumMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** The shared Photo Album block's book-style container screen. */
public class PhotoAlbumBlockScreen extends AbstractContainerScreen<PhotoAlbumMenu> {

    public PhotoAlbumBlockScreen(PhotoAlbumMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 202;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 112;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xFF4A2F1B);
        graphics.fill(x + 1, y + 1, x + this.imageWidth - 1, y + this.imageHeight - 1, 0xFFE8D8B0);
        graphics.fill(x + 28, y + 14, x + this.imageWidth - 28, y + 110, 0xFFD8C79C);

        for (Slot slot : this.menu.slots) {
            int sx = x + slot.x - 1;
            int sy = y + slot.y - 1;
            graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF8A6A45);
            graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xFFC7B48A);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(
                this.font, this.title, this.titleLabelX, this.titleLabelY, 0xFF3A2E1E, false);
        graphics.drawString(
                this.font,
                this.playerInventoryTitle,
                this.inventoryLabelX,
                this.inventoryLabelY,
                0xFF3A2E1E,
                false);
    }
}
