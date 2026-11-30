package com.itzis.warpingcameras.registry;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.photo.CameraPhotos;
import com.itzis.warpingcameras.photo.PhotoMeta;
import com.mojang.serialization.Codec;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {

    private ModDataComponents() {}

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, WarpingCameras.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CameraPhotos>> CAMERA_PHOTOS =
            DATA_COMPONENTS.register("camera_photos", () -> DataComponentType.<CameraPhotos>builder()
                    .persistent(CameraPhotos.CODEC)
                    .networkSynchronized(CameraPhotos.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CAMERA_CHARGES =
            DATA_COMPONENTS.register("camera_charges", () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PhotoMeta>> PHOTO_META =
            DATA_COMPONENTS.register("photo_meta", () -> DataComponentType.<PhotoMeta>builder()
                    .persistent(PhotoMeta.CODEC)
                    .networkSynchronized(PhotoMeta.STREAM_CODEC)
                    .build());
}
