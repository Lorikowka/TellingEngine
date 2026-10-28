package com.storyengine.network;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PacketLimitsTest {
    @Test void acceptsBoundaryCounts() {
        assertEquals(0, PacketLimits.checkedSize(0, 128));
        assertEquals(128, PacketLimits.checkedSize(128, 128));
    }
    @Test void rejectsOversizeRatherThanTruncating() {
        assertThrows(IllegalArgumentException.class, () -> PacketLimits.checkedSize(129, 128));
        assertThrows(IllegalArgumentException.class, () -> PacketLimits.checkedSize(Integer.MAX_VALUE, 4096));
    }
    @Test void rejectsNegativeCounts() {
        assertThrows(IllegalArgumentException.class, () -> PacketLimits.checkedSize(-1, 256));
    }

    @Test void rejectsOversizeNarrativeSpeakerLists() {
        assertThrows(IllegalArgumentException.class, () -> PacketLimits.checkedSize(33, 32));
    }
}
