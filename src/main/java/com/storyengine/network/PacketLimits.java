package com.storyengine.network;

/** Reject oversized payloads rather than truncating and desynchronizing the byte stream. */
public final class PacketLimits {
    private PacketLimits() {}
    public static int checkedSize(int size, int maximum) {
        if (size < 0 || size > maximum) {
            throw new IllegalArgumentException("Packet list size " + size + " is outside 0.." + maximum);
        }
        return size;
    }
}
