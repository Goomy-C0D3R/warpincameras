package com.itzis.warpingcameras.client;

import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.network.PhotoTransfer;
import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/** Keeps decoded photo textures (full-res + small thumbnails) on the client. */
public final class ClientPhotoCache {

    public record Entry(ResourceLocation location, int width, int height) {}

    private static final Map<UUID, Entry> FULL = new HashMap<>();
    private static final Map<UUID, Entry> THUMBS = new HashMap<>();
    private static final Set<UUID> REQUESTED = new HashSet<>();
    private static final Set<UUID> THUMB_REQUESTED = new HashSet<>();
    private static final Set<String> DECODING = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, PendingDownload> DOWNLOADS = new HashMap<>();

    private ClientPhotoCache() {}

    public static Entry get(UUID id) {
        return FULL.get(id);
    }

    public static Entry getThumb(UUID id) {
        return THUMBS.get(id);
    }

    public static boolean isRequested(UUID id) {
        return REQUESTED.contains(id);
    }

    public static void markRequested(UUID id) {
        REQUESTED.add(id);
    }

    public static boolean isThumbRequested(UUID id) {
        return THUMB_REQUESTED.contains(id);
    }

    public static void markThumbRequested(UUID id) {
        THUMB_REQUESTED.add(id);
    }

    /** Register a thumbnail that was just captured locally (main thread, tiny upload). */
    public static void cacheThumbTexture(UUID id, NativeImage image) {
        if (THUMBS.containsKey(id)) {
            image.close();
            return;
        }
        register(id, image, true);
    }

    /** Cache a photo this client just captured so it renders without a network round-trip. */
    public static void cacheLocal(UUID id, byte[] png) {
        markRequested(id);
        decode(id, png, false);
    }

    /** Decode a thumbnail received from the server. */
    public static void cacheThumbFromPng(UUID id, byte[] png) {
        decode(id, png, true);
    }

    public static void receiveChunk(UUID photoId, UUID transferId, int index, int total, byte[] data) {
        if (total <= 0 || total > PhotoTransfer.MAX_CHUNKS || index < 0 || index >= total) {
            return;
        }
        PendingDownload pending = DOWNLOADS.get(transferId);
        if (pending == null) {
            pending = new PendingDownload(photoId, total);
            DOWNLOADS.put(transferId, pending);
        }
        if (!pending.photoId.equals(photoId) || pending.total != total) {
            return;
        }
        if (!pending.got[index]) {
            pending.chunks[index] = data;
            pending.got[index] = true;
            pending.received++;
        }
        if (pending.received >= pending.total) {
            DOWNLOADS.remove(transferId);
            decode(photoId, PhotoTransfer.join(pending.chunks, pending.total), false);
        }
    }

    /** Decode the PNG off the render thread, then upload the texture on the main thread. */
    private static void decode(UUID id, byte[] png, boolean thumb) {
        Map<UUID, Entry> target = thumb ? THUMBS : FULL;
        String key = id + (thumb ? ":t" : ":f");
        if (target.containsKey(id) || !DECODING.add(key)) {
            return;
        }
        Util.ioPool().execute(() -> {
            NativeImage image;
            try {
                image = NativeImage.read(png);
            } catch (IOException e) {
                DECODING.remove(key);
                WarpingCameras.LOGGER.error("Failed to decode photo {}", id, e);
                return;
            }
            Minecraft.getInstance().execute(() -> {
                DECODING.remove(key);
                register(id, image, thumb);
            });
        });
    }

    private static void register(UUID id, NativeImage image, boolean thumb) {
        Map<UUID, Entry> target = thumb ? THUMBS : FULL;
        if (target.containsKey(id)) {
            image.close();
            return;
        }
        int width = image.getWidth();
        int height = image.getHeight();
        DynamicTexture texture = new DynamicTexture(image);
        String suffix = thumb ? "_thumb" : "";
        ResourceLocation location =
                ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "photos/" + id + suffix);
        Minecraft.getInstance().getTextureManager().register(location, texture);
        target.put(id, new Entry(location, width, height));
    }

    private static final class PendingDownload {
        private final UUID photoId;
        private final int total;
        private final byte[][] chunks;
        private final boolean[] got;
        private int received;

        private PendingDownload(UUID photoId, int total) {
            this.photoId = photoId;
            this.total = total;
            this.chunks = new byte[total][];
            this.got = new boolean[total];
        }
    }
}
