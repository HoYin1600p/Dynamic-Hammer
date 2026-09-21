package dev.hoyin1600p.dynamichammer.mixin;

import iskallia.vault.item.tool.ToolItem;
import dev.hoyin1600p.dynamichammer.logic.HammerPositionLogic;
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

@Mixin(value = ToolItem.class, remap = false)
public abstract class AsgardToolItemMixin {
    @Inject(method = "getHammerPositions(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/world/entity/Entity;Liskallia/vault/item/tool/ToolItem$ToolContext;)Ljava/util/Iterator;", at = @At("HEAD"), cancellable = true)
    private static void dynamichammer$asgardHammerPositions(Level world, ItemStack stack, BlockPos origin,
                                                              Direction face, Entity entity, ToolItem.ToolContext context,
                                                              CallbackInfoReturnable<Iterator<BlockPos>> cir) {
        HammerPositionLogic.apply(world, stack, origin, face, entity, cir);
    }
}
