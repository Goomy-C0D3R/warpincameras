package com.itzis.warpingcameras.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

import com.itzis.warpingcameras.item.PhotoItem;
import com.itzis.warpingcameras.photo.PhotoMeta;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Lists the Photo items in the player's inventory so one can be chosen by label. */
public class PhotoChooserScreen extends Screen {

    private static final int ROW_HEIGHT = 22;
    private static final int PAGE_SIZE = 10;

    private final List<Entry> entries = new ArrayList<>();
    private final IntFunction<Screen> onChoose;
    private final Screen cancelTarget;
    private int page;
    private Button prevButton;
    private Button nextButton;

    private record Entry(int slot, PhotoMeta meta) {}

    public PhotoChooserScreen(Component title, IntFunction<Screen> onChoose, Screen cancelTarget) {
        super(title);
        this.onChoose = onChoose;
        this.cancelTarget = cancelTarget;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            var inventory = minecraft.player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                if (stack.getItem() instanceof PhotoItem) {
                    PhotoMeta meta = PhotoItem.getMeta(stack);
                    if (meta != null) {
                        this.entries.add(new Entry(i, meta));
                    }
                }
            }
        }
    }

    private int pageCount() {
        return Math.max(1, (this.entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    @Override
    protected void init() {
        super.init();
        int x0 = this.listX();
        int y = this.height - 28;
        this.prevButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.warpingcameras.prev"),
                        button -> changePage(-1))
                .bounds(x0, y, 50, 20)
                .build());
        this.nextButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.warpingcameras.next"),
                        button -> changePage(1))
                .bounds(x0 + 55, y, 50, 20)
                .build());
        this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.cancel"),
                        button -> Minecraft.getInstance().setScreen(this.cancelTarget))
                .bounds(x0 + this.listWidth() - 60, y, 60, 20)
                .build());
        this.updateButtons();
    }

    private void changePage(int delta) {
        int next = this.page + delta;
        if (next < 0 || next >= this.pageCount()) {
            return;
        }
        this.page = next;
        this.updateButtons();
    }

    private void updateButtons() {
        if (this.prevButton != null) {
            this.prevButton.active = this.page > 0;
        }
        if (this.nextButton != null) {
            this.nextButton.active = this.page < this.pageCount() - 1;
        }
    }

    private int listWidth() {
        return Math.max(200, Math.min(320, this.width - 40));
    }

    private int listX() {
        return (this.width - this.listWidth()) / 2;
    }

    private int listTop() {
        return 46;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xC0101010);
        int x0 = this.listX();
        int width = this.listWidth();
        String title = this.title.getString();
        graphics.drawString(
                this.font, title, this.width / 2 - this.font.width(title) / 2, 20, 0xFFFFFF, false);

        if (this.entries.isEmpty()) {
            graphics.drawString(
                    this.font,
                    Component.translatable("screen.warpingcameras.no_photos"),
                    x0,
                    this.listTop(),
                    0xAAAAAA,
                    false);
            return;
        }

        int start = this.page * PAGE_SIZE;
        int end = Math.min(this.entries.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            Entry entry = this.entries.get(i);
            int row = i - start;
            int y = this.listTop() + row * ROW_HEIGHT;
            graphics.fill(x0, y, x0 + width, y + ROW_HEIGHT - 2, 0xFF2B2B2B);
            PhotoMeta meta = entry.meta();
            String label = meta.hasLabel() ? meta.label() : Component.translatable("screen.warpingcameras.unlabeled").getString();
            graphics.drawString(this.font, label, x0 + 6, y + 3, 0xFFE8C56A, false);
            String coords = String.format(
                    java.util.Locale.ROOT, "%.0f, %.0f, %.0f", meta.x(), meta.y(), meta.z());
            graphics.drawString(this.font, coords, x0 + 6, y + 11, 0xFFAAAAAA, false);
        }

        String page = (this.page + 1) + " / " + this.pageCount();
        graphics.drawString(
                this.font,
                page,
                x0 + width - this.font.width(page) - 4,
                this.height - 44,
                0xFFFFFF,
                false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && !this.entries.isEmpty()) {
            int x0 = this.listX();
            int width = this.listWidth();
            int start = this.page * PAGE_SIZE;
            int end = Math.min(this.entries.size(), start + PAGE_SIZE);
            for (int i = start; i < end; i++) {
                int row = i - start;
                int y = this.listTop() + row * ROW_HEIGHT;
                if (mouseX >= x0 && mouseX <= x0 + width && mouseY >= y && mouseY <= y + ROW_HEIGHT - 2) {
                    Minecraft.getInstance().setScreen(this.onChoose.apply(this.entries.get(i).slot()));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
