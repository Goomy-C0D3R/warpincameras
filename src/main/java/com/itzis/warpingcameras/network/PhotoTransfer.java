package com.itzis.warpingcameras.network;

import java.util.Arrays;

/** Shared helpers for splitting large photo PNGs into sub-2MB packets. */
public final class PhotoTransfer {

    /** Kept safely below Minecraft's ~2 MB (21-bit) per-packet frame limit. */
    public static final int CHUNK_SIZE = 1_000_000;

    /** Upper bound to protect the server from absurd uploads (128 MB). */
    public static final int MAX_CHUNKS = 128;

    private PhotoTransfer() {}

    public static int chunkCount(int length) {
        return Math.max(1, (length + CHUNK_SIZE - 1) / CHUNK_SIZE);
    }

    public static byte[] chunk(byte[] data, int index) {
        int from = index * CHUNK_SIZE;
        int to = Math.min(data.length, from + CHUNK_SIZE);
        return Arrays.copyOfRange(data, from, to);
    }

    public static byte[] join(byte[][] chunks, int total) {
        int length = 0;
        for (int i = 0; i < total; i++) {
            length += chunks[i].length;
        }
        byte[] out = new byte[length];
        int pos = 0;
        for (int i = 0; i < total; i++) {
            System.arraycopy(chunks[i], 0, out, pos, chunks[i].length);
            pos += chunks[i].length;
        }
        return out;
    }
}
