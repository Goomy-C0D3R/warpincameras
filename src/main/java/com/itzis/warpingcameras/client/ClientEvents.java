package com.itzis.warpingcameras.client;

import com.itzis.warpingcameras.WarpingCameras;
import com.itzis.warpingcameras.registry.ModBlockEntities;
import com.itzis.warpingcameras.registry.ModMenuTypes;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

/** Draws a quick white "shutter flash" across the screen when a photo is taken. */
@EventBusSubscriber(modid = WarpingCameras.MODID, value = Dist.CLIENT)
public final class ClientEvents {

    private static final long FLASH_DURATION_MS = 170L;
    private static long flashStart = -1L;

    private ClientEvents() {}

    public static void triggerFlash() {
        flashStart = Util.getMillis();
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.PHOTO_FRAME.get(), PhotoFrameRenderer::new);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.PHOTO_ALBUM.get(), PhotoAlbumBlockScreen::new);
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Post event) {
        GuiGraphics graphics = event.getGuiGraphics();
        Minecraft minecraft = Minecraft.getInstance();
        int width = minecraft.getWindow().getGuiScaledWidth();
        int height = minecraft.getWindow().getGuiScaledHeight();

        ClientEnterAnimation.render(graphics, width, height);

        if (flashStart < 0L) {
            return;
        }
        long elapsed = Util.getMillis() - flashStart;
        if (elapsed >= FLASH_DURATION_MS) {
            flashStart = -1L;
            return;
        }
        float remaining = 1.0F - (float) elapsed / FLASH_DURATION_MS;
        int alpha = (int) (remaining * 230.0F);
        graphics.fill(0, 0, width, height, (alpha << 24) | 0xFFFFFF);
    }
}
