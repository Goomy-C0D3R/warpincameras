package com.itzis.warpingcameras.photo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import com.itzis.warpingcameras.WarpingCameras;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

/** Stores the actual PNG bytes (full-res + thumbnail) for each photo in the world save folder. */
public final class PhotoFiles {

    private PhotoFiles() {}

    private static Path photoDir(MinecraftServer server) throws IOException {
        Path dir = server.getWorldPath(LevelResource.ROOT).resolve("warpingcameras").resolve("photos");
        Files.createDirectories(dir);
        return dir;
    }

    public static void save(MinecraftServer server, UUID id, byte[] png) {
        write(server, id + ".png", png);
    }

    public static byte[] load(MinecraftServer server, UUID id) {
        return read(server, id + ".png");
    }

    public static void saveThumb(MinecraftServer server, UUID id, byte[] png) {
        write(server, id + "_thumb.png", png);
    }

    public static byte[] loadThumb(MinecraftServer server, UUID id) {
        return read(server, id + "_thumb.png");
    }

    public static void delete(MinecraftServer server, UUID id) {
        deleteFile(server, id + ".png");
        deleteFile(server, id + "_thumb.png");
    }

    private static void write(MinecraftServer server, String name, byte[] png) {
        try {
            Files.write(photoDir(server).resolve(name), png);
        } catch (IOException e) {
            WarpingCameras.LOGGER.error("Failed to save photo file {}", name, e);
        }
    }

    private static byte[] read(MinecraftServer server, String name) {
        try {
            Path file = photoDir(server).resolve(name);
            if (Files.exists(file)) {
                return Files.readAllBytes(file);
            }
        } catch (IOException e) {
            WarpingCameras.LOGGER.error("Failed to load photo file {}", name, e);
        }
        return null;
    }

    private static void deleteFile(MinecraftServer server, String name) {
        try {
            Files.deleteIfExists(photoDir(server).resolve(name));
        } catch (IOException e) {
            WarpingCameras.LOGGER.error("Failed to delete photo file {}", name, e);
        }
    }
}
