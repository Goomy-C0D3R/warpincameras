package com.itzis.warpingcameras.client;

import com.itzis.warpingcameras.network.AlbumPayload;
import com.itzis.warpingcameras.network.PhotoImageChunkPayload;
import com.itzis.warpingcameras.network.PhotoThumbnailPayload;

import net.minecraft.client.Minecraft;

/** Handles server-to-client payloads. Always runs on the client main thread. */
public final class ClientPayloadHandlers {

    private ClientPayloadHandlers() {}

    public static void onAlbum(AlbumPayload payload) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof PhotoAlbumScreen screen) {
            screen.setPhotos(payload.photos(), payload.remainingTeleports(), payload.maxTeleports());
        }
    }

    public static void onPhotoImageChunk(PhotoImageChunkPayload payload) {
        ClientPhotoCache.receiveChunk(
                payload.photoId(), payload.transferId(), payload.index(), payload.total(), payload.data());
    }

    public static void onThumbnail(PhotoThumbnailPayload payload) {
        ClientPhotoCache.cacheThumbFromPng(payload.photoId(), payload.data());
    }
}
