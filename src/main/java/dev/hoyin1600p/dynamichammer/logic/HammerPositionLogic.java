package dev.hoyin1600p.dynamichammer.logic;

import com.google.common.collect.AbstractIterator;
import dev.hoyin1600p.dynamichammer.HammerSettings;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collections;
import java.util.Iterator;

public final class HammerPositionLogic {
    private HammerPositionLogic() { }
    public static void apply(Level world, ItemStack stack, BlockPos origin, Direction face, Entity entity,
                      CallbackInfoReturnable<Iterator<BlockPos>> cir) {
        if (!HammerSettings.hasCustomSize(stack)) return;
        HammerSettings.Configuration configuration = HammerSettings.configuration(stack);
        if (!configuration.hammer()) return;
        if (!HammerSettings.canUse(configuration, entity)) {
            cir.setReturnValue(Collections.emptyIterator());
            return;
        }
        int widthRadius = configuration.widthRadius();
        int heightRadius = configuration.heightRadius();
        int offsetRight = configuration.offsetRight();
        int offsetUp = configuration.offsetUp();
        Direction right = (face == Direction.DOWN || face == Direction.UP)
                ? entity.getDirection().getClockWise() : face.getCounterClockWise();
        Direction up = switch (face) {
            case DOWN -> entity.getDirection().getOpposite();
            case UP -> entity.getDirection();
            default -> Direction.UP;
        };
        BlockState originState = world.getBlockState(origin);
        cir.setReturnValue(new AbstractIterator<>() {
            private int horizontal = -widthRadius;
            private int vertical = -heightRadius;
            @Override protected BlockPos computeNext() {
                while (horizontal <= widthRadius) {
                    int currentHorizontal = horizontal;
                    int currentVertical = vertical++;
                    if (vertical > heightRadius) { vertical = -heightRadius; horizontal++; }
                    if (!configuration.includes(currentHorizontal, currentVertical)) continue;
                    BlockPos pos = origin.relative(right, currentHorizontal + offsetRight)
                            .relative(up, currentVertical + offsetUp);
                    if (pos.getY() < world.getMinBuildHeight() || pos.getY() >= world.getMaxBuildHeight()) continue;
                    BlockState state = world.getBlockState(pos);
                    if (!(originState.getBlock() instanceof VaultChestBlock) && state.getBlock() instanceof VaultChestBlock) continue;
                    if (entity instanceof Player player) {
                        PlayerInteractEvent.LeftClickBlock event = ForgeHooks.onLeftClickBlock(player, pos, face);
                        if (event.isCanceled() || !player.isCreative() && event.getUseItem() == Event.Result.DENY) continue;
                    }
                    return pos;
                }
                return endOfData();
            }
        });
    }
}
