package dev.hoyin1600p.dynamichammer.client.ui;

import com.mojang.logging.LogUtils;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.slf4j.Logger;

/**
 * Reflective bridge to Vault Hunters 3.22+ GUI style hooks ({@code GuiStyleColours},
 * {@code ModOptions.GUI_STYLE}, and {@code GuiStylePalette}).
 *
 * <p>Fails soft to {@link VaultUiTheme#FALLBACK_DARK} when Vault Hunters is absent or older than
 * 3.22, and caches hook failures so a broken reflective hook is not retried every frame.</p>
 */
final class VaultStyleBridge {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String GUI_STYLE_COLOURS_CLASS = "iskallia.vault.client.gui.style.GuiStyleColours";
    private static final String MOD_OPTIONS_CLASS = "iskallia.vault.init.ModOptions";
    private static final String VAULT_OPTION_CLASS = "iskallia.vault.options.VaultOption";
    private static final String GUI_STYLE_CLASS = "iskallia.vault.client.gui.style.GuiStyle";
    private static final String GUI_STYLE_PALETTE_CLASS = "iskallia.vault.client.gui.style.GuiStylePalette";

    private static final Hooks HOOKS = resolveHooks(VaultStyleBridge.class.getClassLoader());

    private VaultStyleBridge() {
    }

    static VaultUiTheme.Palette currentPalette() {
        return readCurrentPalette(HOOKS);
    }

    static VaultUiTheme.Palette readCurrentPalette(Hooks hooks) {
        return hooks == null ? VaultUiTheme.FALLBACK_DARK : hooks.readCurrentPalette();
    }

    static void drawWithOwnColours(Runnable drawAction) {
        invokeDrawWithOwnColours(HOOKS, drawAction);
    }

    static void invokeDrawWithOwnColours(Hooks hooks, Runnable drawAction) {
        if (hooks != null && hooks.drawWithOwnColours() != null && !hooks.isDrawHookFailed()) {
            boolean[] ran = new boolean[1];
            Runnable guarded = () -> {
                ran[0] = true;
                drawAction.run();
            };
            try {
                hooks.drawWithOwnColours().invokeExact(guarded);
                return;
            } catch (Throwable failure) {
                if (ran[0]) {
                    if (failure instanceof RuntimeException re) {
                        throw re;
                    }
                    if (failure instanceof Error err) {
                        throw err;
                    }
                    throw new RuntimeException(failure);
                }
                LOGGER.debug("Disabling Vault GuiStyleColours.drawWithOwnColours hook after invocation failure",
                        failure);
                hooks.markDrawHookFailed();
            }
        }
        drawAction.run();
    }

    static Hooks resolveHooks(ClassLoader loader) {
        MethodHandle drawOwn = resolveDrawOwnColoursHook(loader);
        try {
            Class<?> modOptions = Class.forName(MOD_OPTIONS_CLASS, true, loader);
            Field guiStyleField = modOptions.getField("GUI_STYLE");
            Object guiStyleOption = guiStyleField.get(null);
            Class<?> vaultOption = Class.forName(VAULT_OPTION_CLASS, true, loader);
            Method vaultOptionGetValue = vaultOption.getMethod("getValue");
            Class<?> guiStyle = Class.forName(GUI_STYLE_CLASS, true, loader);
            Method guiStyleGetPalette = guiStyle.getMethod("getPalette");
            Object darkStyleConstant = resolveDarkStyleConstant(guiStyle);
            Class<?> paletteCls = Class.forName(GUI_STYLE_PALETTE_CLASS, true, loader);
            return new Hooks(
                    drawOwn,
                    guiStyleOption,
                    vaultOptionGetValue,
                    guiStyleGetPalette,
                    darkStyleConstant,
                    paletteCls.getMethod("panel"),
                    paletteCls.getMethod("slot"),
                    paletteCls.getMethod("lightEdge"),
                    paletteCls.getMethod("shadow"),
                    paletteCls.getMethod("slotShadow"),
                    paletteCls.getMethod("outline"),
                    paletteCls.getMethod("titleText"),
                    paletteCls.getMethod("darkGreyText"),
                    paletteCls.getMethod("isLight")
            );
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            LOGGER.debug("Vault Hunters 3.22+ GUI style palette unavailable; using fallback theme");
            return new Hooks(drawOwn, null, null, null, null, null, null, null, null, null, null, null, null, null);
        }
    }

    private static MethodHandle resolveDrawOwnColoursHook(ClassLoader loader) {
        try {
            Class<?> colours = Class.forName(GUI_STYLE_COLOURS_CLASS, false, loader);
            return MethodHandles.publicLookup().findStatic(
                    colours,
                    "drawWithOwnColours",
                    MethodType.methodType(void.class, Runnable.class)
            );
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            LOGGER.debug("Vault GuiStyleColours.drawWithOwnColours unavailable");
            return null;
        }
    }

    private static Object resolveDarkStyleConstant(Class<?> guiStyle) {
        try {
            return guiStyle.getField("DARK").get(null);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            return null;
        }
    }

    static final class Hooks {
        private final MethodHandle drawWithOwnColours;
        private final Object guiStyleOption;
        private final Method vaultOptionGetValue;
        private final Method guiStyleGetPalette;
        private final Object darkStyleConstant;
        private final Method pPanel;
        private final Method pSlot;
        private final Method pLightEdge;
        private final Method pShadow;
        private final Method pSlotShadow;
        private final Method pOutline;
        private final Method pTitleText;
        private final Method pDarkGreyText;
        private final Method pIsLight;
        private volatile boolean drawHookFailed;

        Hooks(
                MethodHandle drawWithOwnColours,
                Object guiStyleOption,
                Method vaultOptionGetValue,
                Method guiStyleGetPalette,
                Object darkStyleConstant,
                Method pPanel,
                Method pSlot,
                Method pLightEdge,
                Method pShadow,
                Method pSlotShadow,
                Method pOutline,
                Method pTitleText,
                Method pDarkGreyText,
                Method pIsLight
        ) {
            this.drawWithOwnColours = drawWithOwnColours;
            this.guiStyleOption = guiStyleOption;
            this.vaultOptionGetValue = vaultOptionGetValue;
            this.guiStyleGetPalette = guiStyleGetPalette;
            this.darkStyleConstant = darkStyleConstant;
            this.pPanel = pPanel;
            this.pSlot = pSlot;
            this.pLightEdge = pLightEdge;
            this.pShadow = pShadow;
            this.pSlotShadow = pSlotShadow;
            this.pOutline = pOutline;
            this.pTitleText = pTitleText;
            this.pDarkGreyText = pDarkGreyText;
            this.pIsLight = pIsLight;
        }

        MethodHandle drawWithOwnColours() {
            return drawWithOwnColours;
        }

        boolean isDrawHookFailed() {
            return drawHookFailed;
        }

        void markDrawHookFailed() {
            drawHookFailed = true;
        }

        VaultUiTheme.Palette readCurrentPalette() {
            if (guiStyleOption == null || vaultOptionGetValue == null || guiStyleGetPalette == null) {
                return VaultUiTheme.FALLBACK_DARK;
            }
            try {
                Object style = vaultOptionGetValue.invoke(guiStyleOption);
                if (style == null) {
                    return darkFallback();
                }
                Object palette = guiStyleGetPalette.invoke(style);
                if (palette == null) {
                    // GuiStyle.NORMAL has a null GuiStylePalette in the_vault -> vanilla light look.
                    return VaultUiTheme.VANILLA_LIGHT;
                }
                return extractPalette(palette);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                return darkFallback();
            }
        }

        private VaultUiTheme.Palette darkFallback() {
            if (darkStyleConstant != null && guiStyleGetPalette != null) {
                try {
                    Object palette = guiStyleGetPalette.invoke(darkStyleConstant);
                    if (palette != null) {
                        return extractPalette(palette);
                    }
                } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
                    // Fall through to the built-in dark palette.
                }
            }
            return VaultUiTheme.FALLBACK_DARK;
        }

        private VaultUiTheme.Palette extractPalette(Object palette) throws ReflectiveOperationException {
            return new VaultUiTheme.Palette(
                    (Integer) pPanel.invoke(palette),
                    (Integer) pSlot.invoke(palette),
                    (Integer) pLightEdge.invoke(palette),
                    (Integer) pShadow.invoke(palette),
                    (Integer) pSlotShadow.invoke(palette),
                    (Integer) pOutline.invoke(palette),
                    (Integer) pTitleText.invoke(palette),
                    (Integer) pDarkGreyText.invoke(palette),
                    (Boolean) pIsLight.invoke(palette)
            );
        }
    }
}
