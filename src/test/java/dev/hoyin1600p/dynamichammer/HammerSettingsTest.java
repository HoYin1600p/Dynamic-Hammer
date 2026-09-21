package dev.hoyin1600p.dynamichammer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class HammerSettingsTest {
    @Test
    void preservesAnEdgeAnchorWhileGrowingAndShrinking() {
        assertEquals(4, HammerSettings.preserveEdgeOffset(8, 4, 8));
        assertEquals(-4, HammerSettings.preserveEdgeOffset(8, 4, -8));
        assertEquals(8, HammerSettings.preserveEdgeOffset(4, 8, 4));
    }

    @Test
    void preservesDistanceFromTheNearestEdge() {
        assertEquals(3, HammerSettings.preserveEdgeOffset(8, 4, 7));
        assertEquals(-3, HammerSettings.preserveEdgeOffset(8, 4, -7));
    }

    @Test
    void neverCrossesTheCenterWhenTheNewAreaIsTooSmall() {
        assertEquals(0, HammerSettings.preserveEdgeOffset(8, 1, 1));
        assertEquals(0, HammerSettings.preserveEdgeOffset(8, 1, -1));
    }

    @Test
    void clampsAnAlreadyDetachedOffsetBackToTheNearestEdge() {
        assertEquals(2, HammerSettings.preserveEdgeOffset(1, 2, 8));
        assertEquals(-2, HammerSettings.preserveEdgeOffset(1, 2, -8));
    }

    @Test
    void keepsACenteredTargetCentered() {
        assertEquals(0, HammerSettings.preserveEdgeOffset(8, 3, 0));
    }
}
