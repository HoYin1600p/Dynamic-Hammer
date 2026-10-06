package dev.hoyin1600p.dynamichammer.mixin;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class DynamicHammerMixinPluginTest {
    @Test
    void findsTheHookInTheVaultHuntersJarWeBuildAgainst() throws IOException {
        try (InputStream in = getClass().getClassLoader()
                .getResourceAsStream("iskallia/vault/item/tool/ToolItem.class")) {
            assertNotNull(in, "Vault Hunters is not on the test classpath");
            ClassNode node = new ClassNode();
            new ClassReader(in).accept(node, ClassReader.SKIP_CODE);
            assertTrue(DynamicHammerMixinPlugin.hasHammerMethod(node));
        }
    }

    @Test
    void acceptsTheContextOverloadOnItsOwn() {
        ClassNode node = new ClassNode();
        node.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "getHammerPositions",
                "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/core/BlockPos;"
                        + "Lnet/minecraft/core/Direction;Lnet/minecraft/world/entity/Entity;"
                        + "Liskallia/vault/item/tool/ToolItem$ToolContext;)Ljava/util/Iterator;", null, null));
        assertTrue(DynamicHammerMixinPlugin.hasHammerMethod(node));
    }

    @Test
    void reportsAChangedSignature() {
        ClassNode node = new ClassNode();
        node.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "getHammerPositions",
                "(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;)Ljava/util/Iterator;",
                null, null));
        assertFalse(DynamicHammerMixinPlugin.hasHammerMethod(node));
    }
}
