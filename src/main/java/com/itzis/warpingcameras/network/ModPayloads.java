package com.itzis.warpingcameras.network;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.block.entity.PhotoFrameBlockEntity;
import com.itzis.warpingcameras.client.ClientPayloadHandlers;
import com.itzis.warpingcameras.item.CameraItem;
import com.itzis.warpingcameras.item.PhotoItem;
import com.itzis.warpingcameras.photo.CameraPhotos;
import com.itzis.warpingcameras.photo.PhotoFiles;
import com.itzis.warpingcameras.photo.PhotoMeta;
import com.itzis.warpingcameras.registry.ModDataComponents;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModPayloads {

    private static final long UPLOAD_TIMEOUT_MS = 60_000L;
    private static final int MAX_THUMBNAIL_BYTES = 1_000_000;

    private static final Map<UUID, PendingUpload> UPLOADS = new ConcurrentHashMap<>();
    private static final Map<UUID, PendingThumbnail> THUMBNAILS = new ConcurrentHashMap<>();

    private ModPayloads() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(WarpingCameras.MODID);
        registrar.playToServer(
                UploadPhotoThumbnailPayload.TYPE,
                UploadPhotoThumbnailPayload.STREAM_CODEC,
                ModPayloads::handleUploadThumbnail);
        registrar.playToServer(
                UploadPhotoChunkPayload.TYPE, UploadPhotoChunkPayload.STREAM_CODEC, ModPayloads::handleUploadChunk);
        registrar.playToServer(
                RequestAlbumPayload.TYPE, RequestAlbumPayload.STREAM_CODEC, ModPayloads::handleRequestAlbum);
        registrar.playToServer(
                RequestPhotoPayload.TYPE, RequestPhotoPayload.STREAM_CODEC, ModPayloads::handleRequestPhoto);
        registrar.playToServer(
                RequestThumbnailPayload.TYPE,
                RequestThumbnailPayload.STREAM_CODEC,
                ModPayloads::handleRequestThumbnail);
        registrar.playToServer(
                ExtractPhotoPayload.TYPE, ExtractPhotoPayload.STREAM_CODEC, ModPayloads::handleExtractPhoto);
        registrar.playToServer(
                InsertPhotoPayload.TYPE, InsertPhotoPayload.STREAM_CODEC, ModPayloads::handleInsertPhoto);
        registrar.playToServer(
                SetPhotoLabelPayload.TYPE, SetPhotoLabelPayload.STREAM_CODEC, ModPayloads::handleSetPhotoLabel);
        registrar.playToServer(
                FillFramePayload.TYPE, FillFramePayload.STREAM_CODEC, ModPayloads::handleFillFrame);
        registrar.playToServer(
                TeleportFramePayload.TYPE, TeleportFramePayload.STREAM_CODEC, ModPayloads::handleTeleportFrame);
        registrar.playToServer(
                TeleportToPhotoPayload.TYPE, TeleportToPhotoPayload.STREAM_CODEC, ModPayloads::handleTeleport);
        registrar.playToClient(AlbumPayload.TYPE, AlbumPayload.STREAM_CODEC, ModPayloads::handleAlbum);
        registrar.playToClient(
                PhotoImageChunkPayload.TYPE, PhotoImageChunkPayload.STREAM_CODEC, ModPayloads::handlePhotoImageChunk);
        registrar.playToClient(
                PhotoThumbnailPayload.TYPE, PhotoThumbnailPayload.STREAM_CODEC, ModPayloads::handleThumbnail);
    }

    private static InteractionHand handFrom(int ordinal) {
        InteractionHand[] values = InteractionHand.values();
        if (ordinal < 0 || ordinal >= values.length) {
            return null;
        }
        return values[ordinal];
    }

    private static CameraPhotos photosOf(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CAMERA_PHOTOS.get(), CameraPhotos.EMPTY);
    }

    private static void handleUploadThumbnail(UploadPhotoThumbnailPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            byte[] data = payload.data();
            if (payload.photoId() == null || data == null || data.length > MAX_THUMBNAIL_BYTES) {
                return;
            }
            pruneUploads();
            MinecraftServer server = player.getServer();
            if (server == null) {
                return;
            }
            if (PhotoFiles.load(server, payload.photoId()) != null) {
                PhotoFiles.saveThumb(server, payload.photoId(), data);
            } else {
                THUMBNAILS.put(
                        payload.transferId(),
                        new PendingThumbnail(player.getUUID(), payload.photoId(), data));
            }
        });
    }

    private static void handleUploadChunk(UploadPhotoChunkPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            int total = payload.total();
            int index = payload.index();
            byte[] data = payload.data();
            if (total <= 0 || total > PhotoTransfer.MAX_CHUNKS || index < 0 || index >= total) {
                return;
            }
            if (payload.photoId() == null || data == null || data.length > PhotoTransfer.CHUNK_SIZE) {
                return;
            }

            pruneUploads();

            PendingUpload pending = UPLOADS.get(payload.transferId());
            if (pending == null) {
                pending = new PendingUpload(player.getUUID(), payload.hand(), total, payload.photoId());
                UPLOADS.put(payload.transferId(), pending);
            }
            if (!pending.owner.equals(player.getUUID())
                    || pending.total != total
                    || !pending.photoId.equals(payload.photoId())) {
                return;
            }

            byte[] completed = null;
            synchronized (pending) {
                if (!pending.got[index]) {
                    pending.chunks[index] = data;
                    pending.got[index] = true;
                    pending.received++;
                }
                if (pending.received >= pending.total) {
                    completed = PhotoTransfer.join(pending.chunks, pending.total);
                }
            }
            if (completed != null) {
                UPLOADS.remove(payload.transferId(), pending);
                finishPhoto(player, pending.hand, pending.photoId, payload.transferId(), completed);
            }
        });
    }

    private static void finishPhoto(ServerPlayer player, int handOrdinal, UUID photoId, UUID transferId, byte[] png) {
        InteractionHand hand = handFrom(handOrdinal);
        if (hand == null) {
            return;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof CameraItem)) {
            return;
        }
        CameraPhotos current = photosOf(stack);
        if (current.isFull()) {
            player.displayClientMessage(
                    Component.translatable("message.warpingcameras.full", CameraPhotos.MAX_PHOTOS), true);
            return;
        }
        if (png == null || png.length == 0) {
            return;
        }
        UUID id = photoId != null ? photoId : UUID.randomUUID();
        PhotoMeta meta = new PhotoMeta(
                id,
                player.level().dimension(),
                player.getX(),
                player.getY(),
                player.getZ(),
                player.getYRot(),
                player.getXRot(),
                System.currentTimeMillis(),
                "");
        MinecraftServer server = player.getServer();
        PhotoFiles.save(server, id, png);

        PendingThumbnail thumbnail = THUMBNAILS.remove(transferId);
        if (thumbnail != null && thumbnail.owner.equals(player.getUUID()) && thumbnail.photoId.equals(id)) {
            PhotoFiles.saveThumb(server, id, thumbnail.data);
        }

        stack.set(ModDataComponents.CAMERA_PHOTOS.get(), current.withAdded(meta));
        player.displayClientMessage(
                Component.translatable("message.warpingcameras.taken", current.photos().size() + 1, CameraPhotos.MAX_PHOTOS),
                true);
    }

    private static void handleRequestAlbum(RequestAlbumPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            InteractionHand hand = handFrom(payload.hand());
            if (hand == null) {
                return;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof CameraItem camera)) {
                return;
            }
            int max = camera.getTier().maxTeleports();
            int remaining = stack.getOrDefault(ModDataComponents.CAMERA_CHARGES.get(), max);
            PacketDistributor.sendToPlayer(
                    player, new AlbumPayload(payload.hand(), photosOf(stack).photos(), remaining, max));
        });
    }

    private static void handleRequestPhoto(RequestPhotoPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            byte[] png = PhotoFiles.load(player.getServer(), payload.photoId());
            if (png == null || png.length == 0) {
                return;
            }
            int total = PhotoTransfer.chunkCount(png.length);
            if (total > PhotoTransfer.MAX_CHUNKS) {
                return;
            }
            UUID transferId = UUID.randomUUID();
            for (int i = 0; i < total; i++) {
                PacketDistributor.sendToPlayer(
                        player,
                        new PhotoImageChunkPayload(payload.photoId(), transferId, i, total, PhotoTransfer.chunk(png, i)));
            }
        });
    }

    private static void handleRequestThumbnail(RequestThumbnailPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            byte[] thumb = PhotoFiles.loadThumb(player.getServer(), payload.photoId());
            if (thumb != null && thumb.length > 0) {
                PacketDistributor.sendToPlayer(player, new PhotoThumbnailPayload(payload.photoId(), thumb));
            }
        });
    }

    private static void handleExtractPhoto(ExtractPhotoPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            InteractionHand hand = handFrom(payload.hand());
            if (hand == null) {
                return;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof CameraItem camera)) {
                return;
            }
            CameraPhotos photos = photosOf(stack);
            PhotoMeta meta = photos.photos().stream()
                    .filter(m -> m.id().equals(payload.photoId()))
                    .findFirst()
                    .orElse(null);
            if (meta == null) {
                return;
            }
            ItemStack photoStack = PhotoItem.create(meta);
            if (!player.getInventory().add(photoStack)) {
                player.drop(photoStack, false);
            }
            stack.set(ModDataComponents.CAMERA_PHOTOS.get(), photos.withRemoved(meta.id()));
            player.containerMenu.broadcastChanges();
            int max = camera.getTier().maxTeleports();
            int remaining = stack.getOrDefault(ModDataComponents.CAMERA_CHARGES.get(), max);
            PacketDistributor.sendToPlayer(
                    player, new AlbumPayload(payload.hand(), photosOf(stack).photos(), remaining, max));
            player.displayClientMessage(Component.translatable("message.warpingcameras.extracted"), true);
        });
    }

    private static void handleInsertPhoto(InsertPhotoPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            InteractionHand hand = handFrom(payload.hand());
            if (hand == null) {
                return;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof CameraItem camera)) {
                return;
            }
            CameraPhotos photos = photosOf(stack);
            if (photos.isFull()) {
                player.displayClientMessage(
                        Component.translatable("message.warpingcameras.full", CameraPhotos.MAX_PHOTOS), true);
                return;
            }
            int slot = payload.slot();
            var inventory = player.getInventory();
            if (slot < 0 || slot >= inventory.getContainerSize()) {
                return;
            }
            ItemStack photoStack = inventory.getItem(slot);
            if (!(photoStack.getItem() instanceof PhotoItem)) {
                player.displayClientMessage(Component.translatable("message.warpingcameras.no_photo"), true);
                return;
            }
            PhotoMeta meta = PhotoItem.getMeta(photoStack);
            if (meta == null) {
                return;
            }
            if (photos.photos().stream().anyMatch(m -> m.id().equals(meta.id()))) {
                player.displayClientMessage(Component.translatable("message.warpingcameras.already"), true);
                return;
            }
            photoStack.shrink(1);
            stack.set(ModDataComponents.CAMERA_PHOTOS.get(), photos.withAdded(meta));
            player.containerMenu.broadcastChanges();
            int max = camera.getTier().maxTeleports();
            int remaining = stack.getOrDefault(ModDataComponents.CAMERA_CHARGES.get(), max);
            PacketDistributor.sendToPlayer(
                    player, new AlbumPayload(payload.hand(), photosOf(stack).photos(), remaining, max));
            player.displayClientMessage(Component.translatable("message.warpingcameras.inserted"), true);
        });
    }

    private static void handleFillFrame(FillFramePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            BlockPos pos = payload.pos();
            if (!player.level().isLoaded(pos)) {
                return;
            }
            if (player.distanceToSqr(
                            pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
                    > 64.0D) {
                return;
            }
            if (!(player.level().getBlockEntity(pos) instanceof PhotoFrameBlockEntity frame)) {
                return;
            }
            if (frame.getPhoto() != null) {
                return;
            }
            int slot = payload.slot();
            var inventory = player.getInventory();
            if (slot < 0 || slot >= inventory.getContainerSize()) {
                return;
            }
            ItemStack photoStack = inventory.getItem(slot);
            if (!(photoStack.getItem() instanceof PhotoItem)) {
                return;
            }
            PhotoMeta meta = PhotoItem.getMeta(photoStack);
            if (meta == null) {
                return;
            }
            frame.setPhoto(meta);
            photoStack.shrink(1);
            player.containerMenu.broadcastChanges();
            player.displayClientMessage(Component.translatable("message.warpingcameras.frame_filled"), true);
        });
    }

    private static void handleTeleportFrame(TeleportFramePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            BlockPos pos = payload.pos();
            if (!player.level().isLoaded(pos)) {
                return;
            }
            if (player.distanceToSqr(
                            pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D)
                    > 64.0D) {
                return;
            }
            if (!(player.level() instanceof ServerLevel origin)) {
                return;
            }
            if (!(origin.getBlockEntity(pos) instanceof PhotoFrameBlockEntity frame)) {
                return;
            }
            PhotoMeta meta = frame.getPhoto();
            if (meta == null) {
                return;
            }
            MinecraftServer server = player.getServer();
            if (server == null) {
                return;
            }
            ServerLevel target = server.getLevel(meta.dimension());
            if (target == null) {
                return;
            }
            target.getChunk((int) Math.floor(meta.x()) >> 4, (int) Math.floor(meta.z()) >> 4);

            origin.sendParticles(
                    net.minecraft.core.particles.ParticleTypes.PORTAL,
                    pos.getX() + 0.5D,
                    pos.getY() + 0.5D,
                    pos.getZ() + 0.5D,
                    40,
                    0.3D,
                    0.3D,
                    0.3D,
                    0.3D);

            player.teleportTo(target, meta.x(), meta.y(), meta.z(), meta.yaw(), meta.pitch());

            target.sendParticles(
                    net.minecraft.core.particles.ParticleTypes.PORTAL,
                    meta.x(),
                    meta.y() + 1.0D,
                    meta.z(),
                    40,
                    0.3D,
                    0.6D,
                    0.3D,
                    0.5D);

            origin.destroyBlock(pos, false);
            PhotoFiles.delete(server, meta.id());
            player.displayClientMessage(Component.translatable("message.warpingcameras.frame_used"), true);
        });
    }

    private static void handleSetPhotoLabel(SetPhotoLabelPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            InteractionHand hand = handFrom(payload.hand());
            if (hand == null) {
                return;
            }
            String label = payload.label() == null ? "" : payload.label().trim();
            if (label.length() > 32) {
                label = label.substring(0, 32);
            }
            ItemStack stack = player.getItemInHand(hand);
            if (payload.itemMode()) {
                if (stack.getItem() instanceof PhotoItem) {
                    PhotoMeta meta = PhotoItem.getMeta(stack);
                    if (meta != null && meta.id().equals(payload.photoId())) {
                        stack.set(ModDataComponents.PHOTO_META.get(), meta.withLabel(label));
                        player.containerMenu.broadcastChanges();
                    }
                }
                return;
            }
            if (!(stack.getItem() instanceof CameraItem camera)) {
                return;
            }
            CameraPhotos photos = photosOf(stack);
            if (photos.photos().stream().noneMatch(m -> m.id().equals(payload.photoId()))) {
                return;
            }
            stack.set(ModDataComponents.CAMERA_PHOTOS.get(), photos.withLabel(payload.photoId(), label));
            player.containerMenu.broadcastChanges();
            int max = camera.getTier().maxTeleports();
            int remaining = stack.getOrDefault(ModDataComponents.CAMERA_CHARGES.get(), max);
            PacketDistributor.sendToPlayer(
                    player, new AlbumPayload(payload.hand(), photosOf(stack).photos(), remaining, max));
        });
    }

    private static void handleTeleport(TeleportToPhotoPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            InteractionHand hand = handFrom(payload.hand());
            if (hand == null) {
                return;
            }
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof CameraItem camera)) {
                return;
            }
            int max = camera.getTier().maxTeleports();
            int charges = stack.getOrDefault(ModDataComponents.CAMERA_CHARGES.get(), max);
            PhotoMeta meta = photosOf(stack).photos().stream()
                    .filter(m -> m.id().equals(payload.photoId()))
                    .findFirst()
                    .orElse(null);
            if (meta == null) {
                return;
            }
            MinecraftServer server = player.getServer();
            if (server == null) {
                return;
            }
            ServerLevel target = server.getLevel(meta.dimension());
            if (target == null) {
                return;
            }
            target.getChunk((int) Math.floor(meta.x()) >> 4, (int) Math.floor(meta.z()) >> 4);

            if (player.level() instanceof ServerLevel origin) {
                origin.sendParticles(
                        net.minecraft.core.particles.ParticleTypes.PORTAL,
                        player.getX(),
                        player.getY() + 1.0D,
                        player.getZ(),
                        40,
                        0.3D,
                        0.6D,
                        0.3D,
                        0.5D);
            }

            player.teleportTo(target, meta.x(), meta.y(), meta.z(), meta.yaw(), meta.pitch());

            target.sendParticles(
                    net.minecraft.core.particles.ParticleTypes.PORTAL,
                    meta.x(),
                    meta.y() + 1.0D,
                    meta.z(),
                    40,
                    0.3D,
                    0.6D,
                    0.3D,
                    0.5D);

            int remaining = charges - 1;
            ItemStack afterTeleport = player.getItemInHand(hand);
            if (afterTeleport.getItem() instanceof CameraItem) {
                afterTeleport.set(
                        ModDataComponents.CAMERA_PHOTOS.get(), photosOf(afterTeleport).withRemoved(meta.id()));
                if (remaining <= 0) {
                    player.setItemInHand(hand, ItemStack.EMPTY);
                    player.displayClientMessage(Component.translatable("message.warpingcameras.broken"), true);
                    target.playSound(
                            null,
                            meta.x(),
                            meta.y(),
                            meta.z(),
                            SoundEvents.ITEM_BREAK,
                            SoundSource.PLAYERS,
                            1.0F,
                            0.8F);
                } else {
                    afterTeleport.set(ModDataComponents.CAMERA_CHARGES.get(), remaining);
                    player.displayClientMessage(
                            Component.translatable("message.warpingcameras.teleported", remaining), true);
                }
            }
            PhotoFiles.delete(server, meta.id());
            player.containerMenu.broadcastChanges();
        });
    }

    private static void handleAlbum(AlbumPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPayloadHandlers.onAlbum(payload));
    }

    private static void handlePhotoImageChunk(PhotoImageChunkPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPayloadHandlers.onPhotoImageChunk(payload));
    }

    private static void handleThumbnail(PhotoThumbnailPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientPayloadHandlers.onThumbnail(payload));
    }

    private static void pruneUploads() {
        long now = System.currentTimeMillis();
        UPLOADS.entrySet().removeIf(entry -> now - entry.getValue().createdAt > UPLOAD_TIMEOUT_MS);
        THUMBNAILS.entrySet().removeIf(entry -> now - entry.getValue().createdAt > UPLOAD_TIMEOUT_MS);
    }

    private static final class PendingUpload {
        private final UUID owner;
        private final UUID photoId;
        private final int hand;
        private final int total;
        private final byte[][] chunks;
        private final boolean[] got;
        private final long createdAt = System.currentTimeMillis();
        private int received;

        private PendingUpload(UUID owner, int hand, int total, UUID photoId) {
            this.owner = owner;
            this.hand = hand;
            this.total = total;
            this.photoId = photoId;
            this.chunks = new byte[total][];
            this.got = new boolean[total];
        }
    }

    private static final class PendingThumbnail {
        private final UUID owner;
        private final UUID photoId;
        private final byte[] data;
        private final long createdAt = System.currentTimeMillis();

        private PendingThumbnail(UUID owner, UUID photoId, byte[] data) {
            this.owner = owner;
            this.photoId = photoId;
            this.data = data;
        }
    }
}
