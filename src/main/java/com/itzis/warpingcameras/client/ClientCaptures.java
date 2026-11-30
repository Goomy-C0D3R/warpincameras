package com.itzis.warpingcameras.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.itzis.warpingcameras.photo.PhotoMeta;

/**
 * Photos this client has just captured. They are shown in the album immediately (and their pixels
 * are already cached locally) instead of waiting for the server round-trip.
 */
public final class ClientCaptures {

    private static final int MAX_REMEMBERED = 32;
    private static final Map<UUID, PhotoMeta> CAPTURES = new LinkedHashMap<>();

    private ClientCaptures() {}

    public static void add(PhotoMeta meta) {
        CAPTURES.put(meta.id(), meta);
        while (CAPTURES.size() > MAX_REMEMBERED) {
            Iterator<UUID> iterator = CAPTURES.keySet().iterator();
            if (!iterator.hasNext()) {
                break;
            }
            iterator.next();
            iterator.remove();
        }
    }

    public static List<PhotoMeta> extras() {
        return new ArrayList<>(CAPTURES.values());
    }

    public static void removeConfirmed(Collection<UUID> confirmedIds) {
        for (UUID id : confirmedIds) {
            CAPTURES.remove(id);
        }
    }

    public static void remove(UUID id) {
        CAPTURES.remove(id);
    }
}
