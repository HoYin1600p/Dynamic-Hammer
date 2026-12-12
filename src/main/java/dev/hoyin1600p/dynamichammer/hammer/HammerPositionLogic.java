package dev.hoyin1600p.dynamichammer.hammer;

import com.google.common.collect.AbstractIterator;
import iskallia.vault.block.VaultChestBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.Iterator;

/**
 * Computes custom block positions mined by a Dynamic Hammer-configured Vault Hunters tool.
 *
 * <p>Orientation axes relative to the struck {@code face}:
 * <ul>
 *   <li>On vertical faces ({@link Direction#UP} / {@link Direction#DOWN}), {@code right} is the
 *       entity's horizontal facing rotated clockwise, and {@code up} is the entity's facing for
 *       {@code UP} or its opposite for {@code DOWN}.</li>
 *   <li>On horizontal faces, {@code right} is {@code face.getCounterClockWise()} and {@code up}
 *       is {@link Direction#UP}.</li>
 * </ul>
 *
 * <p>{@link VaultChestBlock} protection: chests inside the hammer area are skipped unless the
 * struck {@code origin} block itself is a {@code VaultChestBlock}, matching Vault Hunters' safety rule.
 */
public final class HammerPositionLogic {
    private HammerPositionLogic() {
    }

    /**
     * Returns an iterator over the hammer's target block positions, an empty iterator if the entity
     * cannot use the hammer, or {@code null} when the tool has no custom Dynamic Hammer settings
     * so Vault Hunters' default hammer logic runs unchanged.
     */
    @Nullable
    public static Iterator<BlockPos> getHammerPositions(Level world, ItemStack stack, BlockPos origin,
                                                        Direction face, Entity entity) {
        if (!HammerSettings.hasCustomSize(stack)) {
            return null;
        }

        HammerSettings.Configuration configuration = HammerSettings.configuration(stack);
        if (!configuration.hammer()) {
            return null;
        }
        if (!HammerSettings.canUse(configuration, entity)) {
            return Collections.emptyIterator();
        }

        int widthRadius = configuration.widthRadius();
        int heightRadius = configuration.heightRadius();
        int offsetRight = configuration.offsetRight();
        int offsetUp = configuration.offsetUp();

        Direction right = (face == Direction.DOWN || face == Direction.UP)
                ? entity.getDirection().getClockWise()
                : face.getCounterClockWise();
        Direction up = switch (face) {
            case DOWN -> entity.getDirection().getOpposite();
            case UP -> entity.getDirection();
            default -> Direction.UP;
        };

        BlockState originState = world.getBlockState(origin);
        boolean originIsVaultChest = originState.getBlock() instanceof VaultChestBlock;

        return new AbstractIterator<>() {
            private int horizontal = -widthRadius;
            private int vertical = -heightRadius;

            @Override
            protected BlockPos computeNext() {
                while (horizontal <= widthRadius) {
                    int currentHorizontal = horizontal;
                    int currentVertical = vertical++;
                    if (vertical > heightRadius) {
                        vertical = -heightRadius;
                        horizontal++;
                    }

                    if (!configuration.includes(currentHorizontal, currentVertical)) {
                        continue;
                    }

                    BlockPos pos = origin.relative(right, currentHorizontal + offsetRight)
                            .relative(up, currentVertical + offsetUp);
                    if (pos.getY() < world.getMinBuildHeight() || pos.getY() >= world.getMaxBuildHeight()) {
                        continue;
                    }

                    BlockState state = world.getBlockState(pos);
                    if (!originIsVaultChest && state.getBlock() instanceof VaultChestBlock) {
                        continue;
                    }

                    if (entity instanceof Player player) {
                        PlayerInteractEvent.LeftClickBlock event = ForgeHooks.onLeftClickBlock(player, pos, face);
                        if (event.isCanceled()
                                || (!player.isCreative() && event.getUseItem() == Event.Result.DENY)) {
                            continue;
                        }
                    }

                    return pos;
                }
                return endOfData();
            }
        };
    }
}
