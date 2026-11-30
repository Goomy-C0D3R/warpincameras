package com.itzis.warpingcameras.block.entity;

import com.itzis.warpingcameras.photo.PhotoMeta;
import com.itzis.warpingcameras.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds a single photo and the direction its picture faces. */
public class PhotoFrameBlockEntity extends BlockEntity {

    private PhotoMeta photo;
    private Direction facing = Direction.NORTH;

    public PhotoFrameBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PHOTO_FRAME.get(), pos, state);
    }

    public PhotoMeta getPhoto() {
        return this.photo;
    }

    public Direction getFacing() {
        return this.facing;
    }

    public void setPhoto(PhotoMeta meta) {
        this.photo = meta;
        this.setChanged();
        this.sync();
    }

    public void setFacing(Direction direction) {
        this.facing = direction;
        this.setChanged();
        this.sync();
    }

    private void sync() {
        if (this.level instanceof ServerLevel server) {
            Packet<ClientGamePacketListener> packet = this.getUpdatePacket();
            if (packet == null) {
                return;
            }
            double x = this.worldPosition.getX() + 0.5D;
            double y = this.worldPosition.getY() + 0.5D;
            double z = this.worldPosition.getZ() + 0.5D;
            for (ServerPlayer player : server.players()) {
                if (player.distanceToSqr(x, y, z) <= 64.0D * 64.0D) {
                    player.connection.send(packet);
                }
            }
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        this.saveAdditional(tag, registries);
        return tag;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Facing", this.facing.getName());
        if (this.photo != null) {
            PhotoMeta.CODEC.encodeStart(NbtOps.INSTANCE, this.photo)
                    .result()
                    .ifPresent(encoded -> tag.put("Photo", encoded));
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Facing")) {
            Direction direction = Direction.byName(tag.getString("Facing"));
            this.facing = direction != null && direction.getAxis().isHorizontal()
                    ? direction
                    : Direction.NORTH;
        }
        if (tag.contains("Photo")) {
            this.photo = PhotoMeta.CODEC
                    .parse(NbtOps.INSTANCE, tag.get("Photo"))
                    .result()
                    .orElse(null);
        } else {
            this.photo = null;
        }
    }
}
