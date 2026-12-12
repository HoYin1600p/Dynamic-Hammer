package dev.hoyin1600p.dynamichammer.hammer;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

    @Test
    void normalizingMaskWithoutRequiredCellDoesNotForceCenterOn() {
        long[] mask = HammerSettings.fullMask(3, 3);
        HammerSettings.setMaskBit(mask, 0, 0, false);

        long[] normalized = HammerSettings.normalizeCustomMask(mask, 2, 2);

        assertNotNull(normalized);
        assertFalse(HammerSettings.maskContains(normalized, 0, 0));
        assertTrue(HammerSettings.maskContains(normalized, 2, 2));
        assertFalse(HammerSettings.maskContains(normalized, 3, 0));
    }

    @Test
    void readingCustomMaskFromTagPreservesClearedCenterCell() {
        long[] mask = HammerSettings.fullMask(3, 3);
        HammerSettings.setMaskBit(mask, 0, 0, false);
        CompoundTag tag = new CompoundTag();
        tag.putLongArray(HammerSettings.CUSTOM_MASK_TAG, mask);

        long[] loaded = HammerSettings.readCustomMask(tag, 2, 2);

        assertNotNull(loaded);
        assertFalse(HammerSettings.maskContains(loaded, 0, 0));
        assertTrue(HammerSettings.maskContains(loaded, -2, 1));
        assertFalse(HammerSettings.maskContains(loaded, 3, 0));
    }

    @Test
    void minValueSentinelDoesNotOverflowOrForceCenterOn() {
        long[] mask = HammerSettings.fullMask(2, 2);
        HammerSettings.setMaskBit(mask, 0, 0, false);

        long[] normalized = HammerSettings.normalizeCustomMask(
                mask, 2, 2, Integer.MIN_VALUE, Integer.MIN_VALUE);

        assertNotNull(normalized);
        assertFalse(HammerSettings.maskContains(normalized, 0, 0));
        assertFalse(HammerSettings.maskContains(normalized, Integer.MIN_VALUE, Integer.MIN_VALUE));
    }

    @Test
    void configurationComparesCustomMaskByValueAndDefensivelyClones() {
        long[] firstMask = HammerSettings.fullMask(2, 1);
        long[] secondMask = HammerSettings.fullMask(2, 1);
        long[] differentMask = HammerSettings.fullMask(2, 1);
        HammerSettings.setMaskBit(differentMask, 1, 1, false);

        HammerSettings.Configuration first = new HammerSettings.Configuration(
                true, 8, 2, 1, 1, -1, 50, firstMask);
        HammerSettings.Configuration second = new HammerSettings.Configuration(
                true, 8, 2, 1, 1, -1, 50, secondMask);
        HammerSettings.Configuration different = new HammerSettings.Configuration(
                true, 8, 2, 1, 1, -1, 50, differentMask);
        HammerSettings.Configuration nullMaskA = new HammerSettings.Configuration(
                true, 8, 2, 1, 1, -1, 50, null);
        HammerSettings.Configuration nullMaskB = new HammerSettings.Configuration(
                true, 8, 2, 1, 1, -1, 50, null);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, different);
        assertNotEquals(first, nullMaskA);
        assertEquals(nullMaskA, nullMaskB);
        assertEquals(nullMaskA.hashCode(), nullMaskB.hashCode());
        assertFalse(first.toString().contains("[J@"));

        HammerSettings.setMaskBit(firstMask, 0, 0, false);
        assertTrue(HammerSettings.maskContains(first.customMask(), 0, 0));

        long[] copy = first.customMask();
        HammerSettings.setMaskBit(copy, 0, 0, false);
        assertArrayEquals(secondMask, first.customMask());
    }
}
