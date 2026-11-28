package com.prepforge.collab;

import java.util.ArrayList;
import java.util.List;

/**
 * Stores the CRDT (Yjs) updates of one room so late joiners can catch up. The
 * server never interprets them. When the log grows, one client is asked for a
 * snapshot that replaces the entries that existed at the time of the request.
 * Not thread safe: callers synchronise on the room.
 */
public class RoomLog {
    private final List<byte[]> updates = new ArrayList<>();
    private final int compactAfter;
    private final int maxBytes;
    private int bytes;
    private String snapshotOwner;
    private int snapshotMark;

    public RoomLog(int compactAfter, int maxBytes) {
        this.compactAfter = compactAfter;
        this.maxBytes = maxBytes;
    }

    /** Returns false when the room is full. */
    public boolean append(byte[] update) {
        if (bytes + update.length > maxBytes) return false;
        updates.add(update);
        bytes += update.length;
        return true;
    }

    /** True once, when this client should be asked for a snapshot. */
    public boolean requestSnapshot(String clientId) {
        if (snapshotOwner != null || (updates.size() < compactAfter && bytes < maxBytes / 2)) return false;
        snapshotOwner = clientId;
        snapshotMark = updates.size();
        return true;
    }

    public boolean applySnapshot(String clientId, byte[] snapshot) {
        if (!clientId.equals(snapshotOwner)) return false;
        List<byte[]> newer = new ArrayList<>(updates.subList(snapshotMark, updates.size()));
        updates.clear();
        updates.add(snapshot);
        updates.addAll(newer);
        bytes = updates.stream().mapToInt(u -> u.length).sum();
        snapshotOwner = null;
        return true;
    }

    public void clientLeft(String clientId) {
        if (clientId.equals(snapshotOwner)) snapshotOwner = null;
    }

    public List<byte[]> updates() {
        return List.copyOf(updates);
    }
}
