package com.itzis.warpingcameras.photo;

import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * Metadata for a single photo. The pixels live on the server (see {@link PhotoFiles}); this record
 * is what is stored on cameras, Photo items, and frames, and synced around.
 */
public record PhotoMeta(
        UUID id,
        ResourceKey<Level> dimension,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        long timestamp,
        String label) {

    public static final Codec<PhotoMeta> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.xmap(UUID::fromString, UUID::toString).fieldOf("id").forGetter(PhotoMeta::id),
            ResourceKey.codec(Registries.DIMENSION).fieldOf("dimension").forGetter(PhotoMeta::dimension),
            Codec.DOUBLE.fieldOf("x").forGetter(PhotoMeta::x),
            Codec.DOUBLE.fieldOf("y").forGetter(PhotoMeta::y),
            Codec.DOUBLE.fieldOf("z").forGetter(PhotoMeta::z),
            Codec.FLOAT.fieldOf("yaw").forGetter(PhotoMeta::yaw),
            Codec.FLOAT.fieldOf("pitch").forGetter(PhotoMeta::pitch),
            Codec.LONG.fieldOf("timestamp").forGetter(PhotoMeta::timestamp),
            Codec.STRING.optionalFieldOf("label", "").forGetter(PhotoMeta::label)).apply(instance, PhotoMeta::new));

    public static final StreamCodec<FriendlyByteBuf, PhotoMeta> STREAM_CODEC = StreamCodec.of(
            (buf, meta) -> {
                buf.writeUUID(meta.id());
                buf.writeResourceLocation(meta.dimension().location());
                buf.writeDouble(meta.x());
                buf.writeDouble(meta.y());
                buf.writeDouble(meta.z());
                buf.writeFloat(meta.yaw());
                buf.writeFloat(meta.pitch());
                buf.writeLong(meta.timestamp());
                buf.writeUtf(meta.label());
            },
            buf -> new PhotoMeta(
                    buf.readUUID(),
                    ResourceKey.create(Registries.DIMENSION, buf.readResourceLocation()),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readDouble(),
                    buf.readFloat(),
                    buf.readFloat(),
                    buf.readLong(),
                    buf.readUtf()));

    public PhotoMeta withLabel(String newLabel) {
        return new PhotoMeta(id, dimension, x, y, z, yaw, pitch, timestamp, newLabel);
    }

    public boolean hasLabel() {
        return label != null && !label.isBlank();
    }
}
