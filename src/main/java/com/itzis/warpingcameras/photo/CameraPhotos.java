package com.itzis.warpingcameras.photo;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/** The list of photos stored on a single camera. */
public record CameraPhotos(List<PhotoMeta> photos) {

    public static final int MAX_PHOTOS = 15;
    public static final CameraPhotos EMPTY = new CameraPhotos(List.of());

    public static final Codec<CameraPhotos> CODEC =
            PhotoMeta.CODEC.listOf().xmap(CameraPhotos::new, CameraPhotos::photos);

    public static final StreamCodec<FriendlyByteBuf, CameraPhotos> STREAM_CODEC = StreamCodec.of(
            (buf, value) -> {
                buf.writeVarInt(value.photos().size());
                for (PhotoMeta meta : value.photos()) {
                    PhotoMeta.STREAM_CODEC.encode(buf, meta);
                }
            },
            buf -> {
                int size = buf.readVarInt();
                List<PhotoMeta> list = new ArrayList<>(size);
                for (int i = 0; i < size; i++) {
                    list.add(PhotoMeta.STREAM_CODEC.decode(buf));
                }
                return new CameraPhotos(list);
            });

    public boolean isFull() {
        return photos.size() >= MAX_PHOTOS;
    }

    public CameraPhotos withAdded(PhotoMeta meta) {
        List<PhotoMeta> list = new ArrayList<>(photos);
        list.add(meta);
        return new CameraPhotos(List.copyOf(list));
    }

    public CameraPhotos withLabel(java.util.UUID id, String label) {
        List<PhotoMeta> list = new ArrayList<>(photos.size());
        for (PhotoMeta meta : photos) {
            list.add(meta.id().equals(id) ? meta.withLabel(label) : meta);
        }
        return new CameraPhotos(List.copyOf(list));
    }

    public CameraPhotos withRemoved(java.util.UUID id) {
        List<PhotoMeta> list = new ArrayList<>(photos.size());
        for (PhotoMeta meta : photos) {
            if (!meta.id().equals(id)) {
                list.add(meta);
            }
        }
        return new CameraPhotos(List.copyOf(list));
    }
}
