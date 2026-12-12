package dev.hoyin1600p.dynamichammer.hammer;

import iskallia.vault.gear.attribute.type.VaultGearAttributeTypeMerger;
import iskallia.vault.gear.data.VaultGearData;
import iskallia.vault.init.ModGearAttributes;
import iskallia.vault.init.ModItems;
import iskallia.vault.util.SidedHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.Objects;

/**
 * Reads, validates, and updates Dynamic Hammer configuration stored on Vault Hunters tool stacks.
 *
 * <p>Center offsets reuse Vault Hunters' native {@code "offset"} {@code long} NBT tag, packing
 * {@code offsetRight} into the upper 32 bits and {@code offsetUp} into the lower 32 bits.
 *
 * <p>Coordinate sign convention: {@code offsetRight} and {@code offsetUp} shift the mining window
 * relative to the struck block (the origin). Inside the window's local coordinates
 * {@code (relativeRight, relativeUp)}, the struck block therefore lies at
 * {@code (-offsetRight, -offsetUp)} and is always included when mining.
 */
public final class HammerSettings {
    public static final String WIDTH_RADIUS_TAG = "dynamic_hammer_width_radius";
    public static final String HEIGHT_RADIUS_TAG = "dynamic_hammer_height_radius";
    /** Vault Hunters' native packed offset tag: upper 32 bits = right, lower 32 bits = up. */
    private static final String OFFSET_TAG = "offset";
    private static final String WIDTH_ANCHOR_SIDE_TAG = "dynamic_hammer_width_anchor_side";
    private static final String WIDTH_ANCHOR_DISTANCE_TAG = "dynamic_hammer_width_anchor_distance";
    private static final String HEIGHT_ANCHOR_SIDE_TAG = "dynamic_hammer_height_anchor_side";
    private static final String HEIGHT_ANCHOR_DISTANCE_TAG = "dynamic_hammer_height_anchor_distance";
    public static final String CUSTOM_MASK_TAG = "dynamic_hammer_custom_mask";
    public static final int ABSOLUTE_MAX_RADIUS = 8;
    public static final int MASK_SIZE = ABSOLUTE_MAX_RADIUS * 2 + 1;
    public static final int MASK_BITS = MASK_SIZE * MASK_SIZE;
    public static final int MASK_LONG_COUNT = (MASK_BITS + Long.SIZE - 1) / Long.SIZE;

    private HammerSettings() {
    }

    /**
     * Immutable snapshot of a tool's effective hammer bounds, offset, level requirement, and optional custom mask.
     */
    public record Configuration(boolean hammer, int maximumRadius, int widthRadius, int heightRadius,
                                int offsetRight, int offsetUp, int itemLevel, long[] customMask) {
        private static final Configuration EMPTY = new Configuration(false, 0, 0, 0, 0, 0, 0, null);

        public Configuration {
            customMask = customMask == null ? null : customMask.clone();
        }

        @Override
        public long[] customMask() {
            return customMask == null ? null : customMask.clone();
        }

        public boolean customShape() {
            return customMask != null;
        }

        /**
         * Returns whether local window cell {@code (relativeRight, relativeUp)} should be mined.
         * The struck block at {@code (-offsetRight, -offsetUp)} is always included.
         */
        public boolean includes(int relativeRight, int relativeUp) {
            return customMask == null
                    || maskContains(customMask, relativeRight, relativeUp)
                    || relativeRight == -offsetRight && relativeUp == -offsetUp;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Configuration that)) {
                return false;
            }
            return hammer == that.hammer
                    && maximumRadius == that.maximumRadius
                    && widthRadius == that.widthRadius
                    && heightRadius == that.heightRadius
                    && offsetRight == that.offsetRight
                    && offsetUp == that.offsetUp
                    && itemLevel == that.itemLevel
                    && Arrays.equals(customMask, that.customMask);
        }

        @Override
        public int hashCode() {
            int result = Objects.hash(hammer, maximumRadius, widthRadius, heightRadius,
                    offsetRight, offsetUp, itemLevel);
            return 31 * result + Arrays.hashCode(customMask);
        }

        @Override
        public String toString() {
            return "Configuration[hammer=" + hammer
                    + ", maximumRadius=" + maximumRadius
                    + ", widthRadius=" + widthRadius
                    + ", heightRadius=" + heightRadius
                    + ", offsetRight=" + offsetRight
                    + ", offsetUp=" + offsetUp
                    + ", itemLevel=" + itemLevel
                    + ", customMask=" + Arrays.toString(customMask) + ']';
        }
    }

    /**
     * Reads the effective hammer configuration for {@code stack}, clamped to the tool's maximum hammer radius.
     */
    public static Configuration configuration(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != ModItems.TOOL) {
            return Configuration.EMPTY;
        }

        VaultGearData data = VaultGearData.read(stack);
        int itemLevel = data.getItemLevel();
        if (!data.get(ModGearAttributes.HAMMERING, VaultGearAttributeTypeMerger.anyTrue())) {
            return new Configuration(false, 0, 0, 0, 0, 0, itemLevel, null);
        }

        int maximum = Mth.clamp(data.get(ModGearAttributes.HAMMER_SIZE,
                VaultGearAttributeTypeMerger.intSum()), 1, ABSOLUTE_MAX_RADIUS);
        CompoundTag tag = stack.getTag();
        int widthRadius = readRadius(tag, WIDTH_RADIUS_TAG, maximum);
        int heightRadius = readRadius(tag, HEIGHT_RADIUS_TAG, maximum);
        long packedOffset = tag == null ? 0L : tag.getLong(OFFSET_TAG);
        int offsetRight = Mth.clamp((int) (packedOffset >>> Integer.SIZE), -widthRadius, widthRadius);
        int offsetUp = Mth.clamp((int) packedOffset, -heightRadius, heightRadius);
        long[] customMask = readCustomMask(tag, widthRadius, heightRadius);
        return new Configuration(true, maximum, widthRadius, heightRadius, offsetRight, offsetUp,
                itemLevel, customMask);
    }

    /**
     * Returns whether {@code stack} carries any Dynamic Hammer custom width, height, or shape mask tags.
     */
    public static boolean hasCustomSize(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && (tag.contains(WIDTH_RADIUS_TAG) || tag.contains(HEIGHT_RADIUS_TAG)
                || tag.contains(CUSTOM_MASK_TAG));
    }

    private static int readRadius(CompoundTag tag, String key, int maximum) {
        return tag != null && tag.contains(key)
                ? Mth.clamp(tag.getInt(key), 1, maximum)
                : maximum;
    }

    /**
     * Grows or shrinks both radii by {@code direction}, preserving edge-anchored offsets and clearing custom masks.
     */
    public static Configuration resize(ItemStack stack, int direction) {
        Configuration current = configuration(stack);
        if (!current.hammer()) {
            return current;
        }

        int newWidthRadius = Mth.clamp(current.widthRadius() + direction, 1, current.maximumRadius());
        int newHeightRadius = Mth.clamp(current.heightRadius() + direction, 1, current.maximumRadius());
        if (newWidthRadius == current.widthRadius()
                && newHeightRadius == current.heightRadius()) {
            return current;
        }
        CompoundTag tag = stack.getOrCreateTag();
        EdgeAnchor widthAnchor = readOrDeriveAnchor(tag, WIDTH_ANCHOR_SIDE_TAG,
                WIDTH_ANCHOR_DISTANCE_TAG, current.widthRadius(), current.offsetRight());
        EdgeAnchor heightAnchor = readOrDeriveAnchor(tag, HEIGHT_ANCHOR_SIDE_TAG,
                HEIGHT_ANCHOR_DISTANCE_TAG, current.heightRadius(), current.offsetUp());

        int newOffsetRight = widthAnchor.offsetAt(newWidthRadius);
        int newOffsetUp = heightAnchor.offsetAt(newHeightRadius);
        tag.putInt(WIDTH_RADIUS_TAG, newWidthRadius);
        tag.putInt(HEIGHT_RADIUS_TAG, newHeightRadius);
        writeOffset(tag, newOffsetRight, newOffsetUp);
        writeAnchor(tag, WIDTH_ANCHOR_SIDE_TAG, WIDTH_ANCHOR_DISTANCE_TAG, widthAnchor);
        writeAnchor(tag, HEIGHT_ANCHOR_SIDE_TAG, HEIGHT_ANCHOR_DISTANCE_TAG, heightAnchor);
        tag.remove(CUSTOM_MASK_TAG);
        return new Configuration(true, current.maximumRadius(), newWidthRadius, newHeightRadius,
                newOffsetRight, newOffsetUp, current.itemLevel(), null);
    }

    /**
     * Applies clamped width, height, and offset values to {@code stack} with a full rectangular area.
     */
    public static Configuration configure(ItemStack stack, int widthRadius, int heightRadius,
                                          int offsetRight, int offsetUp) {
        return configure(stack, widthRadius, heightRadius, offsetRight, offsetUp, null);
    }

    /**
     * Applies clamped width, height, offset, and optional custom mask to {@code stack},
     * ensuring the struck cell {@code (-offsetRight, -offsetUp)} remains enabled in any custom mask.
     */
    public static Configuration configure(ItemStack stack, int widthRadius, int heightRadius,
                                          int offsetRight, int offsetUp, long[] requestedMask) {
        Configuration current = configuration(stack);
        if (!current.hammer()) {
            return current;
        }

        int clampedWidth = Mth.clamp(widthRadius, 1, current.maximumRadius());
        int clampedHeight = Mth.clamp(heightRadius, 1, current.maximumRadius());
        int clampedRight = Mth.clamp(offsetRight, -clampedWidth, clampedWidth);
        int clampedUp = Mth.clamp(offsetUp, -clampedHeight, clampedHeight);
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(WIDTH_RADIUS_TAG, clampedWidth);
        tag.putInt(HEIGHT_RADIUS_TAG, clampedHeight);
        writeOffset(tag, clampedRight, clampedUp);
        tag.remove(WIDTH_ANCHOR_SIDE_TAG);
        tag.remove(WIDTH_ANCHOR_DISTANCE_TAG);
        tag.remove(HEIGHT_ANCHOR_SIDE_TAG);
        tag.remove(HEIGHT_ANCHOR_DISTANCE_TAG);
        long[] customMask = normalizeCustomMask(requestedMask, clampedWidth, clampedHeight,
                -clampedRight, -clampedUp);
        if (customMask == null) {
            tag.remove(CUSTOM_MASK_TAG);
        } else {
            tag.putLongArray(CUSTOM_MASK_TAG, customMask);
        }
        return new Configuration(true, current.maximumRadius(), clampedWidth, clampedHeight,
                clampedRight, clampedUp, current.itemLevel(), customMask);
    }

    /**
     * Returns whether {@code entity} meets the Vault level requirement to use {@code configuration}.
     */
    public static boolean canUse(Configuration configuration, Entity entity) {
        return !(entity instanceof Player player)
                || SidedHelper.getVaultLevel(player) >= configuration.itemLevel();
    }

    /**
     * Adjusts an offset when resizing from {@code oldRadius} to {@code newRadius} while maintaining
     * the same distance from the nearest window edge without crossing the center.
     */
    public static int preserveEdgeOffset(int oldRadius, int newRadius, int offset) {
        int safeOldRadius = Math.max(1, oldRadius);
        int safeNewRadius = Math.max(1, newRadius);
        int clampedOffset = Mth.clamp(offset, -safeOldRadius, safeOldRadius);
        int side = Integer.signum(clampedOffset);
        if (side == 0) {
            return 0;
        }
        int edgeDistance = safeOldRadius - Math.abs(clampedOffset);
        return side * Math.max(0, safeNewRadius - edgeDistance);
    }

    private static void writeOffset(CompoundTag tag, int right, int up) {
        long packed = (long) right << Integer.SIZE | Integer.toUnsignedLong(up);
        tag.putLong(OFFSET_TAG, packed);
    }

    static long[] readCustomMask(CompoundTag tag, int widthRadius, int heightRadius) {
        if (tag == null || !tag.contains(CUSTOM_MASK_TAG)) {
            return null;
        }
        return normalizeCustomMask(tag.getLongArray(CUSTOM_MASK_TAG), widthRadius, heightRadius);
    }

    /**
     * Builds a bitmask with every cell enabled inside
     * {@code [-widthRadius, widthRadius] x [-heightRadius, heightRadius]}.
     */
    public static long[] fullMask(int widthRadius, int heightRadius) {
        long[] mask = new long[MASK_LONG_COUNT];
        int safeWidth = Mth.clamp(widthRadius, 1, ABSOLUTE_MAX_RADIUS);
        int safeHeight = Mth.clamp(heightRadius, 1, ABSOLUTE_MAX_RADIUS);
        for (int up = -safeHeight; up <= safeHeight; up++) {
            for (int right = -safeWidth; right <= safeWidth; right++) {
                setMaskBit(mask, right, up, true);
            }
        }
        return mask;
    }

    /**
     * Copies {@code requestedMask} to {@link #MASK_LONG_COUNT} words and clears all cells outside
     * {@code [-widthRadius, widthRadius] x [-heightRadius, heightRadius]} without forcing any cell on.
     */
    public static long[] normalizeCustomMask(long[] requestedMask, int widthRadius, int heightRadius) {
        if (requestedMask == null || requestedMask.length == 0
                || requestedMask.length > MASK_LONG_COUNT) {
            return null;
        }
        long[] normalized = Arrays.copyOf(requestedMask, MASK_LONG_COUNT);
        int safeWidth = Mth.clamp(widthRadius, 1, ABSOLUTE_MAX_RADIUS);
        int safeHeight = Mth.clamp(heightRadius, 1, ABSOLUTE_MAX_RADIUS);
        for (int up = -ABSOLUTE_MAX_RADIUS; up <= ABSOLUTE_MAX_RADIUS; up++) {
            for (int right = -ABSOLUTE_MAX_RADIUS; right <= ABSOLUTE_MAX_RADIUS; right++) {
                if (Math.abs(right) > safeWidth || Math.abs(up) > safeHeight) {
                    setMaskBit(normalized, right, up, false);
                }
            }
        }
        return normalized;
    }

    /**
     * Normalizes {@code requestedMask} to the clamped bounds and enables {@code (requiredRight, requiredUp)}
     * when it falls within those bounds.
     */
    public static long[] normalizeCustomMask(long[] requestedMask, int widthRadius, int heightRadius,
                                             int requiredRight, int requiredUp) {
        long[] normalized = normalizeCustomMask(requestedMask, widthRadius, heightRadius);
        if (normalized == null) {
            return null;
        }
        int safeWidth = Mth.clamp(widthRadius, 1, ABSOLUTE_MAX_RADIUS);
        int safeHeight = Mth.clamp(heightRadius, 1, ABSOLUTE_MAX_RADIUS);
        if (requiredRight >= -safeWidth && requiredRight <= safeWidth
                && requiredUp >= -safeHeight && requiredUp <= safeHeight) {
            setMaskBit(normalized, requiredRight, requiredUp, true);
        }
        return normalized;
    }

    /**
     * Returns whether bit {@code (relativeRight, relativeUp)} is set in {@code mask}.
     */
    public static boolean maskContains(long[] mask, int relativeRight, int relativeUp) {
        int index = maskIndex(relativeRight, relativeUp);
        return index >= 0 && mask != null && index / Long.SIZE < mask.length
                && (mask[index / Long.SIZE] & 1L << index % Long.SIZE) != 0L;
    }

    /**
     * Sets or clears bit {@code (relativeRight, relativeUp)} in {@code mask} if in range.
     */
    public static void setMaskBit(long[] mask, int relativeRight, int relativeUp, boolean enabled) {
        int index = maskIndex(relativeRight, relativeUp);
        if (index < 0 || mask == null || index / Long.SIZE >= mask.length) {
            return;
        }
        long bit = 1L << index % Long.SIZE;
        if (enabled) {
            mask[index / Long.SIZE] |= bit;
        } else {
            mask[index / Long.SIZE] &= ~bit;
        }
    }

    private static int maskIndex(int relativeRight, int relativeUp) {
        if (relativeRight < -ABSOLUTE_MAX_RADIUS || relativeRight > ABSOLUTE_MAX_RADIUS
                || relativeUp < -ABSOLUTE_MAX_RADIUS || relativeUp > ABSOLUTE_MAX_RADIUS) {
            return -1;
        }
        return (relativeUp + ABSOLUTE_MAX_RADIUS) * MASK_SIZE
                + relativeRight + ABSOLUTE_MAX_RADIUS;
    }

    private static EdgeAnchor readOrDeriveAnchor(CompoundTag tag, String sideKey, String distanceKey,
                                                  int radius, int offset) {
        if (tag.contains(sideKey) && tag.contains(distanceKey)) {
            EdgeAnchor stored = new EdgeAnchor(Mth.clamp(tag.getInt(sideKey), -1, 1),
                    Math.max(0, tag.getInt(distanceKey)));
            if (stored.offsetAt(radius) == offset) {
                return stored;
            }
        }
        int clampedOffset = Mth.clamp(offset, -radius, radius);
        return new EdgeAnchor(Integer.signum(clampedOffset), radius - Math.abs(clampedOffset));
    }

    private static void writeAnchor(CompoundTag tag, String sideKey, String distanceKey, EdgeAnchor anchor) {
        tag.putInt(sideKey, anchor.side());
        tag.putInt(distanceKey, anchor.distance());
    }

    private record EdgeAnchor(int side, int distance) {
        private int offsetAt(int radius) {
            return side * Math.max(0, radius - distance);
        }
    }

    /**
     * Converts a hammer radius to its full block width or height ({@code radius * 2 + 1}).
     */
    public static int diameter(int radius) {
        return radius * 2 + 1;
    }
}
