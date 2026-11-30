package com.itzis.warpingcameras.block;

import com.itzis.warpingcameras.block.entity.PhotoFrameBlockEntity;
import com.itzis.warpingcameras.client.ClientFrameActions;
import com.itzis.warpingcameras.item.PhotoItem;
import com.itzis.warpingcameras.photo.PhotoMeta;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

/**
 * A thin wall-mounted picture frame. Its geometry (a flat panel + the photo) is drawn by
 * {@code PhotoFrameRenderer}, so the block's own model is invisible.
 */
public class PhotoFrameBlock extends BaseEntityBlock {

    public static final MapCodec<PhotoFrameBlock> CODEC = simpleCodec(PhotoFrameBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape SHAPE_NORTH = Block.box(0.0D, 0.0D, 14.0D, 16.0D, 16.0D, 16.0D);
    private static final VoxelShape SHAPE_SOUTH = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 16.0D, 2.0D);
    private static final VoxelShape SHAPE_EAST = Block.box(0.0D, 0.0D, 0.0D, 2.0D, 16.0D, 16.0D);
    private static final VoxelShape SHAPE_WEST = Block.box(14.0D, 0.0D, 0.0D, 16.0D, 16.0D, 16.0D);

    public PhotoFrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
        this.registerDefaultState(this.getStateDefinition().any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public MapCodec<PhotoFrameBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction clicked = context.getClickedFace();
        Direction facing = clicked.getAxis().isHorizontal()
                ? clicked
                : context.getHorizontalDirection().getOpposite();
        return this.defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public VoxelShape getShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SHAPE_SOUTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PhotoFrameBlockEntity(pos, state);
    }

    @Override
    public void playerDestroy(
            Level level,
            Player player,
            BlockPos pos,
            BlockState state,
            @Nullable BlockEntity blockEntity,
            ItemStack tool) {
        if (blockEntity instanceof PhotoFrameBlockEntity frame && frame.getPhoto() != null) {
            Block.popResource(level, pos, PhotoItem.create(frame.getPhoto()));
        }
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }

    @Override
    protected ItemInteractionResult useItemOn(
            ItemStack stack,
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hitResult) {
        if (level.getBlockEntity(pos) instanceof PhotoFrameBlockEntity frame) {
            if (frame.getPhoto() == null) {
                if (level.isClientSide) {
                    ClientFrameActions.openFillChooser(pos);
                }
                return ItemInteractionResult.SUCCESS;
            }
            PhotoMeta meta = frame.getPhoto();
            if (meta == null) {
                return ItemInteractionResult.SUCCESS;
            }
            if (player.isShiftKeyDown()) {
                if (!level.isClientSide) {
                    String label = meta.hasLabel()
                            ? meta.label()
                            : Component.translatable("screen.warpingcameras.unlabeled").getString();
                    player.displayClientMessage(
                            Component.translatable(
                                    "message.warpingcameras.frame_info",
                                    label,
                                    (int) Math.floor(meta.x()),
                                    (int) Math.floor(meta.y()),
                                    (int) Math.floor(meta.z())),
                            true);
                }
                return ItemInteractionResult.SUCCESS;
            }
            if (level.isClientSide) {
                ClientFrameActions.startEnter(pos);
            }
            return ItemInteractionResult.SUCCESS;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
