package com.itzis.warpingcameras.client;

import java.util.UUID;

import com.itzis.warpingcameras.network.SetPhotoLabelPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

/** Simple text field for renaming a photo (in a camera or on a held Photo item). */
public class PhotoLabelScreen extends Screen {

    private final InteractionHand hand;
    private final UUID photoId;
    private final boolean itemMode;
    private final String initial;
    private EditBox editBox;

    public PhotoLabelScreen(InteractionHand hand, UUID photoId, String initial, boolean itemMode) {
        super(Component.translatable(
                itemMode ? "screen.warpingcameras.edit_label_item" : "screen.warpingcameras.edit_label_photo"));
        this.hand = hand;
        this.photoId = photoId;
        this.initial = initial == null ? "" : initial;
        this.itemMode = itemMode;
    }

    @Override
    protected void init() {
        super.init();
        int cx = this.width / 2;
        int top = this.height / 2 - 40;
        this.editBox = new EditBox(
                this.font,
                cx - 100,
                top + 32,
                200,
                20,
                Component.translatable("screen.warpingcameras.label_hint"));
        this.editBox.setMaxLength(32);
        this.editBox.setValue(this.initial);
        this.addRenderableWidget(this.editBox);
        this.setInitialFocus(this.editBox);
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> save())
                .bounds(cx - 100, top + 62, 95, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> this.onClose())
                .bounds(cx + 5, top + 62, 95, 20)
                .build());
    }

    private void save() {
        String label = this.editBox.getValue().trim();
        if (label.length() > 32) {
            label = label.substring(0, 32);
        }
        PacketDistributor.sendToServer(
                new SetPhotoLabelPayload(this.hand.ordinal(), this.photoId, label, this.itemMode));
        if (this.itemMode) {
            this.onClose();
        } else {
            Minecraft.getInstance().setScreen(new PhotoAlbumScreen(this.hand));
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xC0101010);
        int cx = this.width / 2;
        int top = this.height / 2 - 40;
        String title = this.title.getString();
        graphics.drawString(this.font, title, cx - this.font.width(title) / 2, top, 0xFFFFFF, false);
        graphics.drawString(
                this.font,
                Component.translatable("screen.warpingcameras.label_prompt"),
                cx - 100,
                top + 20,
                0xAAAAAA,
                false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
