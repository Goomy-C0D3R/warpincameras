package com.itzis.warpingcameras.client;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;

import com.itzis.warpingcameras.network.ExtractPhotoPayload;
import com.itzis.warpingcameras.network.InsertPhotoPayload;
import com.itzis.warpingcameras.network.RequestAlbumPayload;
import com.itzis.warpingcameras.network.RequestPhotoPayload;
import com.itzis.warpingcameras.network.RequestThumbnailPayload;
import com.itzis.warpingcameras.network.TeleportToPhotoPayload;
import com.itzis.warpingcameras.photo.CameraPhotos;
import com.itzis.warpingcameras.photo.PhotoMeta;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.PacketDistributor;

/** A little photo album: leather cover, two pages, page turning, and photo buttons. */
public class PhotoAlbumScreen extends Screen {

    private static final int TEXT_PRIMARY = 0xFF3A2E1E;
    private static final int TEXT_SECONDARY = 0xFF6B5A3E;
    private static final int TEXT_WARN = 0xFF8A3A2A;
    private static final int PARCHMENT = 0xFFE8D8B0;
    private static final int PARCHMENT_DARK = 0xFFCDBD93;

    private final InteractionHand hand;
    private List<PhotoMeta> photos = List.of();
    private int page;
    private int remainingTeleports;
    private int maxTeleports;
    private Button prevButton;
    private Button nextButton;
    private Button teleportButton;
    private Button takeOutButton;
    private Button insertButton;
    private Button labelButton;
    private boolean requestedAlbum;

    public PhotoAlbumScreen(InteractionHand hand) {
        super(Component.translatable("screen.warpingcameras.photos"));
        this.hand = hand;
    }

    @Override
    protected void init() {
        super.init();
        int center = this.width / 2;
        int row = this.height - 26;
        int prevW = 24;
        int nextW = 24;
        int teleW = 64;
        int takeW = 64;
        int insW = 52;
        int labelW = 52;
        int gap = 4;
        int total = prevW + nextW + teleW + takeW + insW + labelW + gap * 5;
        int x = center - total / 2;
        this.prevButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.warpingcameras.prev"),
                        button -> changePage(-1))
                .bounds(x, row, prevW, 20)
                .build());
        x += prevW + gap;
        this.nextButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.warpingcameras.next"),
                        button -> changePage(1))
                .bounds(x, row, nextW, 20)
                .build());
        x += nextW + gap;
        this.teleportButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.warpingcameras.teleport"),
                        button -> teleportCurrent())
                .bounds(x, row, teleW, 20)
                .build());
        x += teleW + gap;
        this.takeOutButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.warpingcameras.take_out"),
                        button -> extractCurrent())
                .bounds(x, row, takeW, 20)
                .build());
        x += takeW + gap;
        this.insertButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.warpingcameras.insert"),
                        button -> openInsertChooser())
                .bounds(x, row, insW, 20)
                .build());
        x += insW + gap;
        this.labelButton = this.addRenderableWidget(Button.builder(
                        Component.translatable("screen.warpingcameras.label"),
                        button -> editLabel())
                .bounds(x, row, labelW, 20)
                .build());
        this.addRenderableWidget(Button.builder(
                        Component.translatable("gui.done"),
                        button -> this.onClose())
                .bounds(this.width - 68, 8, 60, 20)
                .build());
        if (this.photos.isEmpty()) {
            this.photos = merge(List.of());
        }
        this.updateButtons();
        if (!this.requestedAlbum) {
            this.requestedAlbum = true;
            PacketDistributor.sendToServer(new RequestAlbumPayload(this.hand.ordinal()));
        }
        this.ensureRequested();
    }

    public void setPhotos(List<PhotoMeta> newPhotos, int remainingTeleports, int maxTeleports) {
        this.remainingTeleports = remainingTeleports;
        this.maxTeleports = maxTeleports;
        this.photos = merge(newPhotos);
        List<UUID> confirmed = new ArrayList<>(newPhotos.size());
        for (PhotoMeta meta : newPhotos) {
            confirmed.add(meta.id());
        }
        ClientCaptures.removeConfirmed(confirmed);
        if (this.photos.isEmpty()) {
            this.page = 0;
        } else if (this.page >= this.photos.size()) {
            this.page = this.photos.size() - 1;
        }
        this.updateButtons();
        this.ensureRequested();
    }

    private List<PhotoMeta> merge(List<PhotoMeta> serverPhotos) {
        LinkedHashMap<UUID, PhotoMeta> map = new LinkedHashMap<>();
        for (PhotoMeta meta : serverPhotos) {
            map.put(meta.id(), meta);
        }
        for (PhotoMeta meta : ClientCaptures.extras()) {
            if (!map.containsKey(meta.id()) && map.size() < CameraPhotos.MAX_PHOTOS) {
                map.put(meta.id(), meta);
            }
        }
        List<PhotoMeta> list = new ArrayList<>(map.values());
        list.sort(Comparator.comparingLong(PhotoMeta::timestamp).reversed());
        return List.copyOf(list);
    }

    private void changePage(int delta) {
        int next = this.page + delta;
        if (next < 0 || next >= this.photos.size()) {
            return;
        }
        this.page = next;
        this.updateButtons();
        this.ensureRequested();
    }

    private void updateButtons() {
        boolean hasPhotos = !this.photos.isEmpty();
        if (this.prevButton != null) {
            this.prevButton.active = hasPhotos && this.page > 0;
        }
        if (this.nextButton != null) {
            this.nextButton.active = hasPhotos && this.page < this.photos.size() - 1;
        }
        if (this.teleportButton != null) {
            this.teleportButton.active = hasPhotos && this.page >= 0 && this.page < this.photos.size();
        }
        if (this.takeOutButton != null) {
            this.takeOutButton.active = hasPhotos && this.page >= 0 && this.page < this.photos.size();
        }
        if (this.labelButton != null) {
            this.labelButton.active = hasPhotos && this.page >= 0 && this.page < this.photos.size();
        }
    }

    private void ensureRequested() {
        if (this.photos.isEmpty()) {
            return;
        }
        request(this.photos.get(this.page));
        if (this.page + 1 < this.photos.size()) {
            request(this.photos.get(this.page + 1));
        }
    }

    private void request(PhotoMeta meta) {
        if (ClientPhotoCache.get(meta.id()) == null && !ClientPhotoCache.isRequested(meta.id())) {
            ClientPhotoCache.markRequested(meta.id());
            PacketDistributor.sendToServer(new RequestPhotoPayload(meta.id()));
        }
        if (ClientPhotoCache.getThumb(meta.id()) == null && !ClientPhotoCache.isThumbRequested(meta.id())) {
            ClientPhotoCache.markThumbRequested(meta.id());
            PacketDistributor.sendToServer(new RequestThumbnailPayload(meta.id()));
        }
    }

    private void teleportCurrent() {
        if (this.page >= 0 && this.page < this.photos.size()) {
            PacketDistributor.sendToServer(
                    new TeleportToPhotoPayload(this.hand.ordinal(), this.photos.get(this.page).id()));
            this.onClose();
        }
    }

    private void extractCurrent() {
        if (this.page >= 0 && this.page < this.photos.size()) {
            UUID id = this.photos.get(this.page).id();
            ClientCaptures.remove(id);
            PacketDistributor.sendToServer(new ExtractPhotoPayload(this.hand.ordinal(), id));
        }
    }

    private void openInsertChooser() {
        Minecraft.getInstance().setScreen(new PhotoChooserScreen(
                Component.translatable("screen.warpingcameras.choose_photo"),
                slot -> {
                    PacketDistributor.sendToServer(new InsertPhotoPayload(this.hand.ordinal(), slot));
                    return new PhotoAlbumScreen(this.hand);
                },
                new PhotoAlbumScreen(this.hand)));
    }

    private void editLabel() {
        if (this.page >= 0 && this.page < this.photos.size()) {
            PhotoMeta meta = this.photos.get(this.page);
            Minecraft.getInstance().setScreen(new PhotoLabelScreen(this.hand, meta.id(), meta.label(), false));
        }
    }

    private int bookWidth() {
        return Math.max(240, Math.min(380, this.width - 60));
    }

    private int bookHeight() {
        return Math.max(150, Math.min(230, this.height - 90));
    }

    private int bookX() {
        return (this.width - bookWidth()) / 2;
    }

    private int bookY() {
        return (this.height - bookHeight()) / 2 - 6;
    }

    private int midX() {
        return bookX() + bookWidth() / 2;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xC0101010);

        int bx = bookX();
        int by = bookY();
        int bw = bookWidth();
        int bh = bookHeight();
        int mid = midX();

        graphics.drawString(this.font, this.title, bx, by - 18, 0xFFFFFF, false);

        graphics.fill(bx - 8, by - 8, bx + bw + 8, by + bh + 8, 0xFF2D1B10);
        graphics.fill(bx - 6, by - 6, bx + bw + 6, by + bh + 6, 0xFF5E3D24);
        graphics.fill(bx, by, bx + bw, by + bh, PARCHMENT);
        graphics.fill(bx, by, bx + bw, by + 3, PARCHMENT_DARK);
        graphics.fill(bx, by + bh - 3, bx + bw, by + bh, PARCHMENT_DARK);
        graphics.fill(mid - 8, by, mid, by + bh, 0xFFD8C79C);
        graphics.fill(mid, by, mid + 8, by + bh, 0xFFD8C79C);
        graphics.fill(mid - 1, by, mid + 1, by + bh, 0xFF8A6A45);

        if (this.photos.isEmpty()) {
            drawCentered(
                    graphics,
                    Component.translatable("screen.warpingcameras.empty"),
                    (bx + mid) / 2,
                    by + bh / 2,
                    TEXT_SECONDARY);
            return;
        }

        if (this.page < 0 || this.page >= this.photos.size()) {
            this.page = 0;
        }
        PhotoMeta meta = this.photos.get(this.page);

        renderPhoto(graphics, meta, bx, by, mid, bh);
        renderDetails(graphics, meta, mid, by, bx + bw, bh);
        renderPageNumbers(graphics, bx, by, mid, bw, bh);
    }

    private void renderPhoto(GuiGraphics graphics, PhotoMeta meta, int bx, int by, int mid, int bh) {
        int areaX = bx + 12;
        int areaY = by + 14;
        int areaW = (mid - 12) - areaX;
        int areaH = (by + bh - 18) - areaY;
        if (areaW <= 8 || areaH <= 8) {
            return;
        }

        this.request(meta);

        ClientPhotoCache.Entry entry = ClientPhotoCache.get(meta.id());
        if (entry == null) {
            entry = ClientPhotoCache.getThumb(meta.id());
        }
        if (entry == null) {
            drawCentered(
                    graphics,
                    Component.translatable("screen.warpingcameras.loading"),
                    areaX + areaW / 2,
                    areaY + areaH / 2,
                    TEXT_SECONDARY);
            return;
        }

        float scale = Math.min((float) areaW / entry.width(), (float) areaH / entry.height());
        int drawWidth = Math.max(1, (int) (entry.width() * scale));
        int drawHeight = Math.max(1, (int) (entry.height() * scale));
        int drawX = areaX + (areaW - drawWidth) / 2;
        int drawY = areaY + (areaH - drawHeight) / 2;

        graphics.fill(drawX - 5, drawY - 5, drawX + drawWidth + 5, drawY + drawHeight + 12, 0xFFF7F3E8);
        graphics.fill(drawX - 5, drawY + drawHeight + 5, drawX + drawWidth + 5, drawY + drawHeight + 12, 0xFFE3DCC8);
        graphics.blit(
                entry.location(),
                drawX,
                drawY,
                drawWidth,
                drawHeight,
                0.0F,
                0.0F,
                entry.width(),
                entry.height(),
                entry.width(),
                entry.height());
    }

    private void renderDetails(GuiGraphics graphics, PhotoMeta meta, int mid, int by, int rightEdge, int bh) {
        int x = mid + 14;
        int y = by + 16;

        graphics.drawString(
                this.font,
                Component.translatable("screen.warpingcameras.photo_of", this.page + 1, this.photos.size()),
                x,
                y,
                TEXT_PRIMARY,
                false);
        y += 16;

        if (meta.hasLabel()) {
            graphics.drawString(this.font, Component.literal(meta.label()), x, y, TEXT_PRIMARY, false);
            y += 14;
        }

        graphics.drawString(
                this.font,
                Component.translatable(
                        "screen.warpingcameras.coords", format(meta.x()), format(meta.y()), format(meta.z())),
                x,
                y,
                TEXT_SECONDARY,
                false);
        y += 12;

        String dimension = meta.dimension().location().getPath();
        if (dimension.length() > 20) {
            dimension = dimension.substring(0, 20);
        }
        graphics.drawString(
                this.font,
                Component.translatable("screen.warpingcameras.dimension", dimension),
                x,
                y,
                TEXT_SECONDARY,
                false);
        y += 12;

        String date = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(meta.timestamp()));
        graphics.drawString(
                this.font,
                Component.translatable("screen.warpingcameras.taken", date),
                x,
                y,
                TEXT_SECONDARY,
                false);
        y += 22;

        if (this.maxTeleports > 0) {
            graphics.drawString(
                    this.font,
                    Component.translatable(
                            "screen.warpingcameras.teleports_left", this.remainingTeleports, this.maxTeleports),
                    x,
                    y,
                    TEXT_PRIMARY,
                    false);
            y += 14;
        }

        graphics.drawString(
                this.font,
                Component.translatable("screen.warpingcameras.single_use"),
                x,
                y,
                TEXT_WARN,
                false);
    }

    private void renderPageNumbers(GuiGraphics graphics, int bx, int by, int mid, int bw, int bh) {
        String left = String.valueOf(this.page * 2 + 1);
        String right = String.valueOf(this.page * 2 + 2);
        int y = by + bh - 13;
        graphics.drawString(this.font, left, (bx + mid) / 2 - this.font.width(left) / 2, y, TEXT_SECONDARY, false);
        graphics.drawString(
                this.font,
                right,
                (mid + bx + bw) / 2 - this.font.width(right) / 2,
                y,
                TEXT_SECONDARY,
                false);
    }

    private void drawCentered(GuiGraphics graphics, Component text, int centerX, int y, int color) {
        String value = text.getString();
        graphics.drawString(this.font, value, centerX - this.font.width(value) / 2, y, color, false);
    }

    private static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
