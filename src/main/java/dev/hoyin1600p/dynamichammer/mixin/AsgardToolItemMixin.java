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
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Iterator;

/**
 * Some Vault Hunters builds (such as Asgard's) add a {@code getHammerPositions} overload that takes a
 * {@code ToolItem.ToolContext}. That class is not in the public jars, so the context is taken as a
 * coerced {@link Object}. Builds without the overload simply skip this injector ({@code require = 0}).
 */
@Mixin(value = ToolItem.class, remap = false)
public abstract class AsgardToolItemMixin {
    @Inject(
            method = "getHammerPositions(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/entity/Entity;"
                    + "Liskallia/vault/item/tool/ToolItem$ToolContext;)Ljava/util/Iterator;",
            at = @At("HEAD"),
            cancellable = true,
            require = 0
    )
    private static void dynamichammer$getHammerPositionsWithContext(Level world, ItemStack stack, BlockPos origin,
                                                                    Direction face, Entity entity,
                                                                    @Coerce Object context,
                                                                    CallbackInfoReturnable<Iterator<BlockPos>> cir) {
        Iterator<BlockPos> positions = HammerPositionLogic.getHammerPositions(world, stack, origin, face, entity);
        if (positions != null) {
            cir.setReturnValue(positions);
        }
    }
}
