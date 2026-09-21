package dev.hoyin1600p.dynamichammer.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class DynamicHammerMixinPlugin implements IMixinConfigPlugin {
    private boolean asgard;
    @Override public void onLoad(String mixinPackage) {
        try {
            Class.forName("iskallia.vault.item.tool.ToolItem$ToolContext", false, getClass().getClassLoader());
            asgard = true;
        } catch (ClassNotFoundException ignored) { asgard = false; }
    }
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return !mixinClassName.endsWith("AsgardToolItemMixin") || asgard;
    }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) { }
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) { }
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) { }
}
