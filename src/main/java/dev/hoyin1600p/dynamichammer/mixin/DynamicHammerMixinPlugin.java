package dev.hoyin1600p.dynamichammer.mixin;

import com.mojang.logging.LogUtils;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Both hammer injectors are optional ({@code require = 0}), so a Vault Hunters update that changes
 * {@code ToolItem.getHammerPositions} cannot stop the game from starting. This plugin logs a warning
 * when neither hook point exists, because hammers then fall back to Vault Hunters' default area.
 */
public final class DynamicHammerMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String HAMMER_METHOD = "getHammerPositions";
    private static final String HAMMER_DESCRIPTOR_PREFIX = "(Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;"
            + "Lnet/minecraft/world/entity/Entity;";
    private static final String HAMMER_RETURN = ")Ljava/util/Iterator;";
    private static final String CONTEXT_ARGUMENT = "Liskallia/vault/item/tool/ToolItem$ToolContext;";

    private boolean checked;

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (checked) {
            return;
        }
        checked = true;
        if (!hasHammerMethod(targetClass)) {
            LOGGER.warn("Vault Hunters' {}.{} has changed; Dynamic Hammer settings are ignored and hammers use "
                    + "Vault Hunters' default area until Dynamic Hammer is updated.", targetClassName, HAMMER_METHOD);
        }
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    static boolean hasHammerMethod(ClassNode targetClass) {
        for (MethodNode method : targetClass.methods) {
            if (method.name.equals(HAMMER_METHOD)
                    && (method.desc.equals(HAMMER_DESCRIPTOR_PREFIX + HAMMER_RETURN)
                    || method.desc.equals(HAMMER_DESCRIPTOR_PREFIX + CONTEXT_ARGUMENT + HAMMER_RETURN))) {
                return true;
            }
        }
        return false;
    }
}
