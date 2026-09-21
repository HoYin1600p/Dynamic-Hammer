package dev.hoyin1600p.dynamichammer;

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

public final class HammerSettings {
    public static final String WIDTH_RADIUS_TAG = "dynamic_hammer_width_radius";
    public static final String HEIGHT_RADIUS_TAG = "dynamic_hammer_height_radius";
    private static final String OFFSET_TAG = "offset";
    private static final String WIDTH_ANCHOR_SIDE_TAG = "dynamic_hammer_width_anchor_side";
    private static final String WIDTH_ANCHOR_DISTANCE_TAG = "dynamic_hammer_width_anchor_distance";
    private static final String HEIGHT_ANCHOR_SIDE_TAG = "dynamic_hammer_height_anchor_side";
    private static final String HEIGHT_ANCHOR_DISTANCE_TAG = "dynamic_hammer_height_anchor_distance";
    public static final int ABSOLUTE_MAX_RADIUS = 8;

    private HammerSettings() {
    }

    public record Configuration(boolean hammer, int maximumRadius, int widthRadius, int heightRadius,
                                int offsetRight, int offsetUp, int itemLevel) {
        private static final Configuration EMPTY = new Configuration(false, 0, 0, 0, 0, 0, 0);
    }

    public static Configuration configuration(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != ModItems.TOOL) {
            return Configuration.EMPTY;
        }

        VaultGearData data = VaultGearData.read(stack);
        int itemLevel = data.getItemLevel();
        if (!data.get(ModGearAttributes.HAMMERING, VaultGearAttributeTypeMerger.anyTrue())) {
            return new Configuration(false, 0, 0, 0, 0, 0, itemLevel);
        }

        int maximum = Mth.clamp(data.get(ModGearAttributes.HAMMER_SIZE,
                VaultGearAttributeTypeMerger.intSum()), 1, ABSOLUTE_MAX_RADIUS);
        CompoundTag tag = stack.getTag();
        int widthRadius = readRadius(tag, WIDTH_RADIUS_TAG, maximum);
        int heightRadius = readRadius(tag, HEIGHT_RADIUS_TAG, maximum);
        long packedOffset = tag == null ? 0L : tag.getLong(OFFSET_TAG);
        int offsetRight = Mth.clamp((int) (packedOffset >>> 32), -widthRadius, widthRadius);
        int offsetUp = Mth.clamp((int) packedOffset, -heightRadius, heightRadius);
        return new Configuration(true, maximum, widthRadius, heightRadius, offsetRight, offsetUp, itemLevel);
    }

    public static boolean hasCustomSize(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag != null && (tag.contains(WIDTH_RADIUS_TAG) || tag.contains(HEIGHT_RADIUS_TAG));
    }

    private static int readRadius(CompoundTag tag, String key, int maximum) {
        return tag != null && tag.contains(key)
                ? Mth.clamp(tag.getInt(key), 1, maximum)
                : maximum;
    }

    public static Configuration resize(ItemStack stack, int direction) {
        Configuration current = configuration(stack);
        if (!current.hammer()) {
            return current;
        }

        int newWidthRadius = Mth.clamp(current.widthRadius() + direction, 1, current.maximumRadius());
        int newHeightRadius = Mth.clamp(current.heightRadius() + direction, 1, current.maximumRadius());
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
        return new Configuration(true, current.maximumRadius(), newWidthRadius, newHeightRadius,
                newOffsetRight, newOffsetUp, current.itemLevel());
    }

    public static Configuration configure(ItemStack stack, int widthRadius, int heightRadius,
                                          int offsetRight, int offsetUp) {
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
        return new Configuration(true, current.maximumRadius(), clampedWidth, clampedHeight,
                clampedRight, clampedUp, current.itemLevel());
    }

    public static boolean canUse(Configuration configuration, Entity entity) {
        return !(entity instanceof Player player)
                || SidedHelper.getVaultLevel(player) >= configuration.itemLevel();
    }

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
        long packed = (long) right << 32 | Integer.toUnsignedLong(up);
        tag.putLong(OFFSET_TAG, packed);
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

    public static int diameter(int radius) {
        return radius * 2 + 1;
    }
}
