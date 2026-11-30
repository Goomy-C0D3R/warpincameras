package com.itzis.warpingcameras.client;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.block.PhotoFrameBlock;
import com.itzis.warpingcameras.block.entity.PhotoFrameBlockEntity;
import com.itzis.warpingcameras.network.RequestPhotoPayload;
import com.itzis.warpingcameras.network.RequestThumbnailPayload;
import com.itzis.warpingcameras.photo.PhotoMeta;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

import org.joml.Matrix4f;

/** Draws the flat wood panel and the photo itself, flush against the block's back face. */
public class PhotoFrameRenderer implements BlockEntityRenderer<PhotoFrameBlockEntity> {

    private static final ResourceLocation PANEL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(WarpingCameras.MODID, "textures/block/photo_frame.png");
    private static final double PANEL_Z = 0.494D;
    private static final double IMAGE_Z = 0.488D;
    private static final float IMAGE_SIZE = 0.8F;

    public PhotoFrameRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
            PhotoFrameBlockEntity frame,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            int packedOverlay) {
        PhotoMeta meta = frame.getPhoto();
        ClientPhotoCache.Entry entry = null;
        if (meta != null) {
            entry = ClientPhotoCache.get(meta.id());
            if (entry == null) {
                entry = ClientPhotoCache.getThumb(meta.id());
            }
            if (entry == null) {
                if (!ClientPhotoCache.isThumbRequested(meta.id())) {
                    ClientPhotoCache.markThumbRequested(meta.id());
                    PacketDistributor.sendToServer(new RequestThumbnailPayload(meta.id()));
                }
                if (!ClientPhotoCache.isRequested(meta.id())) {
                    ClientPhotoCache.markRequested(meta.id());
                    PacketDistributor.sendToServer(new RequestPhotoPayload(meta.id()));
                }
            }
        }

        Direction facing = frame.getBlockState().getValue(PhotoFrameBlock.FACING);
        float angle = switch (facing) {
            case SOUTH -> 180.0F;
            case EAST -> -90.0F;
            case WEST -> 90.0F;
            default -> 0.0F;
        };

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(angle));

        poseStack.translate(0.0D, 0.0D, PANEL_Z);
        drawQuad(buffer, poseStack, PANEL_TEXTURE, 1.0F, 1.0F);

        if (entry != null) {
            poseStack.translate(0.0D, 0.0D, IMAGE_Z - PANEL_Z);
            float aspect = (float) entry.width() / (float) entry.height();
            float width;
            float height;
            if (aspect >= 1.0F) {
                width = IMAGE_SIZE;
                height = IMAGE_SIZE / aspect;
            } else {
                height = IMAGE_SIZE;
                width = IMAGE_SIZE * aspect;
            }
            drawQuad(buffer, poseStack, entry.location(), width, height);
        }

        poseStack.popPose();
    }

    private static void drawQuad(
            MultiBufferSource buffer,
            PoseStack poseStack,
            ResourceLocation texture,
            float width,
            float height) {
        Matrix4f matrix = poseStack.last().pose();
        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        float halfWidth = width / 2.0F;
        float halfHeight = height / 2.0F;
        int light = LightTexture.FULL_BRIGHT;
        int overlay = OverlayTexture.NO_OVERLAY;

        consumer
                .addVertex(matrix, -halfWidth, -halfHeight, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(0.0F, 1.0F)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(poseStack.last(), 0.0F, 0.0F, 1.0F);
        consumer
                .addVertex(matrix, -halfWidth, halfHeight, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(0.0F, 0.0F)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(poseStack.last(), 0.0F, 0.0F, 1.0F);
        consumer
                .addVertex(matrix, halfWidth, halfHeight, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(1.0F, 0.0F)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(poseStack.last(), 0.0F, 0.0F, 1.0F);
        consumer
                .addVertex(matrix, halfWidth, -halfHeight, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(1.0F, 1.0F)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(poseStack.last(), 0.0F, 0.0F, 1.0F);
    }
}
