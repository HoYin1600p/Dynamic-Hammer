package dev.hoyin1600p.dynamichammer.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

class VaultUiThemeTest {
    private static final String GUI_STYLE_COLOURS = "iskallia/vault/client/gui/style/GuiStyleColours";
    private static final String GUI_STYLE_PALETTE = "iskallia/vault/client/gui/style/GuiStylePalette";
    private static final String GUI_STYLE = "iskallia/vault/client/gui/style/GuiStyle";
    private static final String VAULT_OPTION = "iskallia/vault/options/VaultOption";
    private static final String MOD_OPTIONS = "iskallia/vault/init/ModOptions";

    @Test
    void resolveHooksWithEmptyClassLoaderFallsBackCleanly() {
        ClassLoader emptyLoader = new ClassLoader(null) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                throw new ClassNotFoundException(name);
            }
        };
        VaultStyleBridge.Hooks hooks = VaultStyleBridge.resolveHooks(emptyLoader);
        assertNull(hooks.drawWithOwnColours());
        assertEquals(VaultUiTheme.FALLBACK_DARK, VaultStyleBridge.readCurrentPalette(hooks));

        AtomicInteger runs = new AtomicInteger();
        VaultStyleBridge.invokeDrawWithOwnColours(hooks, runs::incrementAndGet);
        assertEquals(1, runs.get());
    }

    @Test
    void vanillaLightReturnedWhenGuiStylePaletteIsNull() {
        SyntheticVaultClassLoader loader = SyntheticVaultClassLoader.forStyle(null);
        VaultStyleBridge.Hooks hooks = VaultStyleBridge.resolveHooks(loader);
        assertEquals(VaultUiTheme.VANILLA_LIGHT, VaultStyleBridge.readCurrentPalette(hooks));
    }

    @Test
    void customPaletteExtractedFromSyntheticVaultStyle() {
        VaultUiTheme.Palette expected = new VaultUiTheme.Palette(
                0x2B2538, 0x1E1929, 0x4A3F61, 0x16121F, 0x100D17, 0x050408,
                0xEFE8FF, 0xB4A7CF, false
        );
        SyntheticVaultClassLoader loader = SyntheticVaultClassLoader.forStyle(expected);
        VaultStyleBridge.Hooks hooks = VaultStyleBridge.resolveHooks(loader);
        assertEquals(expected, VaultStyleBridge.readCurrentPalette(hooks));

        VaultUiTheme.Palette expectedLight = new VaultUiTheme.Palette(
                0xF2DDE4, 0xD9BCC7, 0xFFF5F8, 0x9C7886, 0x7A5A66, 0x261B20,
                0x3D2630, 0x6B4C59, true
        );
        SyntheticVaultClassLoader lightLoader = SyntheticVaultClassLoader.forStyle(expectedLight);
        VaultStyleBridge.Hooks lightHooks = VaultStyleBridge.resolveHooks(lightLoader);
        assertEquals(expectedLight, VaultStyleBridge.readCurrentPalette(lightHooks));
    }

    @Test
    void syntheticVaultHookTracksDepthAndPropagatesActionExceptionsWithoutReRunning() throws Exception {
        SyntheticVaultClassLoader loader = SyntheticVaultClassLoader.forColours(false);
        VaultStyleBridge.Hooks hooks = VaultStyleBridge.resolveHooks(loader);
        assertNotNull(hooks.drawWithOwnColours(), "Synthetic GuiStyleColours hook should resolve");

        Class<?> coloursClass = Class.forName(GUI_STYLE_COLOURS.replace('/', '.'), true, loader);
        Field depthField = coloursClass.getField("ownColoursDepth");

        AtomicInteger runs = new AtomicInteger();
        AtomicInteger observedDepth = new AtomicInteger(-1);
        VaultStyleBridge.invokeDrawWithOwnColours(hooks, () -> {
            runs.incrementAndGet();
            try {
                observedDepth.set(depthField.getInt(null));
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
        });
        assertEquals(1, runs.get(), "drawAction must run exactly once");
        assertEquals(1, observedDepth.get(), "ownColoursDepth must be 1 while inside drawAction");
        assertEquals(0, depthField.getInt(null), "ownColoursDepth must return to 0 after drawAction");
        assertFalse(hooks.isDrawHookFailed());

        IllegalStateException boom = new IllegalStateException("render failure");
        AtomicInteger throwingRuns = new AtomicInteger();
        IllegalStateException thrown = assertThrows(IllegalStateException.class, () ->
                VaultStyleBridge.invokeDrawWithOwnColours(hooks, () -> {
                    throwingRuns.incrementAndGet();
                    throw boom;
                })
        );
        assertSame(boom, thrown);
        assertEquals(1, throwingRuns.get(), "throwing drawAction must never be invoked a second time");
        assertEquals(0, depthField.getInt(null), "try/finally in Vault hook must still reset depth");
        assertFalse(hooks.isDrawHookFailed(), "an exception inside drawAction must not disable the Vault hook");
    }

    @Test
    void brokenHookBeforeActionRunsFallsBackOnceAndDisablesHook() {
        SyntheticVaultClassLoader loader = SyntheticVaultClassLoader.forColours(true);
        VaultStyleBridge.Hooks hooks = VaultStyleBridge.resolveHooks(loader);
        assertNotNull(hooks.drawWithOwnColours());
        assertFalse(hooks.isDrawHookFailed());

        AtomicInteger runs = new AtomicInteger();
        VaultStyleBridge.invokeDrawWithOwnColours(hooks, runs::incrementAndGet);
        assertEquals(1, runs.get(), "fallback must still run drawAction once");
        assertTrue(hooks.isDrawHookFailed(), "broken hook should be cached as failed to stop retrying every frame");

        VaultStyleBridge.invokeDrawWithOwnColours(hooks, runs::incrementAndGet);
        assertEquals(2, runs.get());
    }

    @Test
    void lightAndDarkPalettesProduceDistinctAccessibleColours() {
        VaultUiTheme.Palette light = VaultUiTheme.VANILLA_LIGHT;
        VaultUiTheme.Palette dark = VaultUiTheme.FALLBACK_DARK;

        assertTrue(light.light());
        assertFalse(dark.light());
        assertNotEquals(light.labelRgb(), dark.labelRgb());
        assertNotEquals(light.panelArgb(), dark.panelArgb());
        assertNotEquals(light.backdropArgb(), dark.backdropArgb());
        assertNotEquals(light.versionAccentRgb(), dark.versionAccentRgb());
        assertNotEquals(light.linkHintRgb(), dark.linkHintRgb());
        assertEquals(0xFF000000, light.backdropArgb() & 0xFF000000);
        assertEquals(0xFF000000, dark.backdropArgb() & 0xFF000000);
        assertEquals(0, light.versionAccentRgb() & 0xFF000000);
        assertEquals(0, dark.versionAccentRgb() & 0xFF000000);
        assertEquals(0, light.linkHintRgb() & 0xFF000000);
        assertEquals(0, dark.linkHintRgb() & 0xFF000000);
        assertNotEquals(VaultUiTheme.updateAccentRgb(true, dark), VaultUiTheme.updateAccentRgb(false, dark));
        assertNotEquals(VaultUiTheme.updateAccentRgb(true, light), VaultUiTheme.updateAccentRgb(false, light));
        assertEquals(0xFF000000, light.panelArgb() & 0xFF000000);
        assertEquals(0xFF000000, dark.panelArgb() & 0xFF000000);
        assertEquals(0xFF000000, VaultUiTheme.opaque(0x123456) & 0xFF000000);
        assertEquals(0xFF123456, VaultUiTheme.opaque(0x123456));
        assertEquals(0xFF000000, VaultUiTheme.blend(0x000000, 0xFFFFFF, 0.0f));
        assertEquals(0xFFFFFFFF, VaultUiTheme.blend(0x000000, 0xFFFFFF, 1.0f));
    }

    @Test
    void scrollbarThumbHeightEnforcesBoundsAndMinimumFloor() {
        assertEquals(50, VaultUiTheme.scrollbarThumbHeight(100, 100, 200));
        assertEquals(20, VaultUiTheme.scrollbarThumbHeight(100, 10, 1000));
        assertEquals(12, VaultUiTheme.scrollbarThumbHeight(12, 10, 200));
        assertEquals(100, VaultUiTheme.scrollbarThumbHeight(100, 200, 100));
        assertEquals(100, VaultUiTheme.scrollbarThumbHeight(100, 50, 0));
        assertEquals(0, VaultUiTheme.scrollbarThumbHeight(0, 50, 100));
    }

    /**
     * Parent-less synthetic ClassLoader so tests stay completely isolated from any real
     * {@code iskallia.vault.*} classes on the unit-test classpath.
     */
    private static final class SyntheticVaultClassLoader extends ClassLoader {
        private final Map<String, byte[]> definitions;

        private SyntheticVaultClassLoader(Map<String, byte[]> definitions) {
            super(null);
            this.definitions = definitions;
        }

        static SyntheticVaultClassLoader forColours(boolean failBeforeRun) {
            Map<String, byte[]> map = new HashMap<>();
            map.put(GUI_STYLE_COLOURS.replace('/', '.'), generateGuiStyleColours(failBeforeRun));
            return new SyntheticVaultClassLoader(map);
        }

        static SyntheticVaultClassLoader forStyle(VaultUiTheme.Palette palette) {
            Map<String, byte[]> map = new HashMap<>();
            map.put(GUI_STYLE_PALETTE.replace('/', '.'), generateGuiStylePalette(palette));
            map.put(GUI_STYLE.replace('/', '.'), generateGuiStyle(palette != null));
            map.put(VAULT_OPTION.replace('/', '.'), generateVaultOption());
            map.put(MOD_OPTIONS.replace('/', '.'), generateModOptions());
            return new SyntheticVaultClassLoader(map);
        }

        @Override
        protected Class<?> findClass(String name) throws ClassNotFoundException {
            byte[] bytes = definitions.get(name);
            if (bytes != null) {
                return defineClass(name, bytes, 0, bytes.length);
            }
            throw new ClassNotFoundException(name);
        }

        private static byte[] generateGuiStyleColours(boolean failBeforeRun) {
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS | ClassWriter.COMPUTE_FRAMES);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER,
                    GUI_STYLE_COLOURS, null, "java/lang/Object", null);
            cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "ownColoursDepth", "I", null, 0).visitEnd();

            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                    "drawWithOwnColours", "(Ljava/lang/Runnable;)V", null, null);
            mv.visitCode();
            if (failBeforeRun) {
                mv.visitTypeInsn(Opcodes.NEW, "java/lang/IllegalStateException");
                mv.visitInsn(Opcodes.DUP);
                mv.visitLdcInsn("broken vault hook");
                mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/IllegalStateException",
                        "<init>", "(Ljava/lang/String;)V", false);
                mv.visitInsn(Opcodes.ATHROW);
            } else {
                Label tryStart = new Label();
                Label tryEnd = new Label();
                Label catchAll = new Label();
                mv.visitTryCatchBlock(tryStart, tryEnd, catchAll, null);

                mv.visitFieldInsn(Opcodes.GETSTATIC, GUI_STYLE_COLOURS, "ownColoursDepth", "I");
                mv.visitInsn(Opcodes.ICONST_1);
                mv.visitInsn(Opcodes.IADD);
                mv.visitFieldInsn(Opcodes.PUTSTATIC, GUI_STYLE_COLOURS, "ownColoursDepth", "I");

                mv.visitLabel(tryStart);
                mv.visitVarInsn(Opcodes.ALOAD, 0);
                mv.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/lang/Runnable", "run", "()V", true);
                mv.visitLabel(tryEnd);

                mv.visitFieldInsn(Opcodes.GETSTATIC, GUI_STYLE_COLOURS, "ownColoursDepth", "I");
                mv.visitInsn(Opcodes.ICONST_1);
                mv.visitInsn(Opcodes.ISUB);
                mv.visitFieldInsn(Opcodes.PUTSTATIC, GUI_STYLE_COLOURS, "ownColoursDepth", "I");
                mv.visitInsn(Opcodes.RETURN);

                mv.visitLabel(catchAll);
                mv.visitVarInsn(Opcodes.ASTORE, 1);
                mv.visitFieldInsn(Opcodes.GETSTATIC, GUI_STYLE_COLOURS, "ownColoursDepth", "I");
                mv.visitInsn(Opcodes.ICONST_1);
                mv.visitInsn(Opcodes.ISUB);
                mv.visitFieldInsn(Opcodes.PUTSTATIC, GUI_STYLE_COLOURS, "ownColoursDepth", "I");
                mv.visitVarInsn(Opcodes.ALOAD, 1);
                mv.visitInsn(Opcodes.ATHROW);
            }
            mv.visitMaxs(0, 0);
            mv.visitEnd();

            cw.visitEnd();
            return cw.toByteArray();
        }

        private static byte[] generateGuiStylePalette(VaultUiTheme.Palette p) {
            VaultUiTheme.Palette values = p != null ? p : VaultUiTheme.FALLBACK_DARK;
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER,
                    GUI_STYLE_PALETTE, null, "java/lang/Object", null);
            emitDefaultConstructor(cw);
            emitIntGetter(cw, "panel", values.panel());
            emitIntGetter(cw, "slot", values.slot());
            emitIntGetter(cw, "lightEdge", values.lightEdge());
            emitIntGetter(cw, "shadow", values.shadow());
            emitIntGetter(cw, "slotShadow", values.slotShadow());
            emitIntGetter(cw, "outline", values.outline());
            emitIntGetter(cw, "titleText", values.titleText());
            emitIntGetter(cw, "darkGreyText", values.mutedText());
            emitBooleanGetter(cw, "isLight", values.light());
            cw.visitEnd();
            return cw.toByteArray();
        }

        private static byte[] generateGuiStyle(boolean returnPalette) {
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER,
                    GUI_STYLE, null, "java/lang/Object", null);
            emitDefaultConstructor(cw);

            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC,
                    "getPalette", "()L" + GUI_STYLE_PALETTE + ";", null, null);
            mv.visitCode();
            if (returnPalette) {
                mv.visitTypeInsn(Opcodes.NEW, GUI_STYLE_PALETTE);
                mv.visitInsn(Opcodes.DUP);
                mv.visitMethodInsn(Opcodes.INVOKESPECIAL, GUI_STYLE_PALETTE, "<init>", "()V", false);
            } else {
                mv.visitInsn(Opcodes.ACONST_NULL);
            }
            mv.visitInsn(Opcodes.ARETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();

            cw.visitEnd();
            return cw.toByteArray();
        }

        private static byte[] generateVaultOption() {
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER,
                    VAULT_OPTION, null, "java/lang/Object", null);
            emitDefaultConstructor(cw);

            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "getValue", "()Ljava/lang/Object;", null, null);
            mv.visitCode();
            mv.visitTypeInsn(Opcodes.NEW, GUI_STYLE);
            mv.visitInsn(Opcodes.DUP);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, GUI_STYLE, "<init>", "()V", false);
            mv.visitInsn(Opcodes.ARETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();

            cw.visitEnd();
            return cw.toByteArray();
        }

        private static byte[] generateModOptions() {
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER,
                    MOD_OPTIONS, null, "java/lang/Object", null);
            cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL,
                    "GUI_STYLE", "L" + VAULT_OPTION + ";", null, null).visitEnd();

            MethodVisitor clinit = cw.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            clinit.visitCode();
            clinit.visitTypeInsn(Opcodes.NEW, VAULT_OPTION);
            clinit.visitInsn(Opcodes.DUP);
            clinit.visitMethodInsn(Opcodes.INVOKESPECIAL, VAULT_OPTION, "<init>", "()V", false);
            clinit.visitFieldInsn(Opcodes.PUTSTATIC, MOD_OPTIONS, "GUI_STYLE", "L" + VAULT_OPTION + ";");
            clinit.visitInsn(Opcodes.RETURN);
            clinit.visitMaxs(0, 0);
            clinit.visitEnd();

            cw.visitEnd();
            return cw.toByteArray();
        }

        private static void emitDefaultConstructor(ClassWriter cw) {
            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
            mv.visitCode();
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        private static void emitIntGetter(ClassWriter cw, String name, int value) {
            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, name, "()I", null, null);
            mv.visitCode();
            mv.visitLdcInsn(value);
            mv.visitInsn(Opcodes.IRETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }

        private static void emitBooleanGetter(ClassWriter cw, String name, boolean value) {
            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC, name, "()Z", null, null);
            mv.visitCode();
            mv.visitInsn(value ? Opcodes.ICONST_1 : Opcodes.ICONST_0);
            mv.visitInsn(Opcodes.IRETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
    }
}
