package dev.hoyin1600p.dynamichammer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    void fullMaskIncludesEveryBlockInsideTheRectangleOnly() {
        long[] mask = HammerSettings.fullMask(2, 1);

        assertTrue(HammerSettings.maskContains(mask, -2, -1));
        assertTrue(HammerSettings.maskContains(mask, 2, 1));
        assertFalse(HammerSettings.maskContains(mask, 3, 0));
        assertFalse(HammerSettings.maskContains(mask, 0, 2));
    }

    @Test
    void individualMaskCellsCanBeDisabledAndEnabled() {
        long[] mask = HammerSettings.fullMask(1, 1);

        HammerSettings.setMaskBit(mask, -1, 1, false);
        assertFalse(HammerSettings.maskContains(mask, -1, 1));
        HammerSettings.setMaskBit(mask, -1, 1, true);
        assertTrue(HammerSettings.maskContains(mask, -1, 1));
    }

    @Test
    void normalizingMaskClipsCellsAndForcesTheStrikeCellOn() {
        long[] mask = HammerSettings.fullMask(8, 8);
        HammerSettings.setMaskBit(mask, 1, -1, false);

        long[] normalized = HammerSettings.normalizeCustomMask(mask, 2, 2, 1, -1);

        assertTrue(HammerSettings.maskContains(normalized, 1, -1));
        assertTrue(HammerSettings.maskContains(normalized, 2, 2));
        assertFalse(HammerSettings.maskContains(normalized, 3, 0));
    }
}
