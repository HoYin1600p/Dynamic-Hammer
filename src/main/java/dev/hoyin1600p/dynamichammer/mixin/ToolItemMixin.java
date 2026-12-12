package dev.hoyin1600p.dynamichammer.mixin;

import dev.hoyin1600p.dynamichammer.hammer.HammerPositionLogic;
import iskallia.vault.item.tool.ToolItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Iterator;

/**
 * Replaces Vault Hunters' hammer area for configured hammers. {@code require = 0}: if a Vault Hunters
 * update changes this method, the game still starts and hammers keep Vault Hunters' default area
 * (see {@link DynamicHammerMixinPlugin}).
 */
@Mixin(value = ToolItem.class, remap = false)
public abstract class ToolItemMixin {
    @Inject(
            method = "getHammerPositions(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/entity/Entity;)"
                    + "Ljava/util/Iterator;",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private static void dynamichammer$getHammerPositions(Level world, ItemStack stack, BlockPos origin,
                                                         Direction face, Entity entity,
                                                         CallbackInfoReturnable<Iterator<BlockPos>> cir) {
        Iterator<BlockPos> positions = HammerPositionLogic.getHammerPositions(world, stack, origin, face, entity);
        if (positions != null) {
            cir.setReturnValue(positions);
        }
    }
}
