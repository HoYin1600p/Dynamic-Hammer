package dev.hoyin1600p.dynamichammer.client.ui;

import com.mojang.logging.LogUtils;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNotice;
import dev.hoyin1600p.dynamichammer.client.update.UpdateNoticeService;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

/**
 * Registers a native "Dynamic Hammer" button inside Vault Hunters' Options screen
 * under the {@code QOL} section ({@code OptionsCatalogue.register}, available in
 * {@code the_vault 3.22.2+}).
 *
 * <p>Uses pure reflection with exact constructor resolution and a single stored {@link Consumer}
 * instance so {@code CopyOnWriteArrayList.addIfAbsent} prevents duplicates, while creating a fresh
 * {@code ButtonEntry} on each {@code clientEntries()} call and placing {@code QOL} directly above
 * {@code Optimization Mods} regardless of mod load order. Fails soft on Vault builds older than
 * 3.22.2 or when Vault Hunters is not installed.</p>
 */
public final class VaultOptionsIntegration {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String VAULT_MOD_ID = "the_vault";
    private static final String OPTIONS_CATALOGUE_CLASS =
            "iskallia.vault.client.gui.screen.options.entry.OptionsCatalogue";
    private static final String OPTION_ENTRY_CLASS =
            "iskallia.vault.client.gui.screen.options.entry.OptionEntry";
    private static final String BUTTON_ENTRY_CLASS =
            "iskallia.vault.client.gui.screen.options.entry.ButtonEntry";
    private static final String MENU_TAB_CLASS =
            "iskallia.vault.client.gui.screen.options.MenuTab";
    private static final String OPTIONS_MENU_TAB_CLASS =
            "iskallia.vault.client.gui.screen.options.OptionsMenuTab";

    // Fixed English strings intentionally match Vault Hunters' own OptionsCatalogue entries.
    private static final String ENTRY_ID = "dynamichammer_settings";
    private static final String SECTION_NAME = "QOL";
    private static final String OPTIMIZATION_SECTION_NAME = "Optimization Mods";
    private static final String ENTRY_LABEL = "Dynamic Hammer";
    private static final String ENTRY_DESCRIPTION =
            "Configure Dynamic Hammer mining areas, saved presets, and update notifications.";
    private static final String BUTTON_LABEL = "Settings...";

    private static final AtomicBoolean ATTEMPTED = new AtomicBoolean();
    private static volatile Consumer<List<Object>> registeredConsumer;

    private record VaultHandles(
            Method registerMethod,
            Class<?> optionEntryClass,
            Method tabMethod,
            Method sectionMethod,
            Object vaultTab,
            Constructor<?> buttonCtor
    ) {
    }

    private VaultOptionsIntegration() {
    }

    /** Safe to call during {@code FMLClientSetupEvent}; no-ops when Vault 3.22.2+ is unavailable. */
    public static void registerIfAvailable(Supplier<String> openConfigKeyLabel) {
        Objects.requireNonNull(openConfigKeyLabel, "openConfigKeyLabel");
        if (!ATTEMPTED.compareAndSet(false, true)) {
            return;
        }
        if (!ModList.get().isLoaded(VAULT_MOD_ID)) {
            return;
        }
        boolean ok = registerWithClassLoader(VaultOptionsIntegration.class.getClassLoader(), () -> {
            Minecraft minecraft = Minecraft.getInstance();
            Screen parent = minecraft.screen;
            minecraft.tell(() -> DynamicHammerSettingsScreen.open(parent, openConfigKeyLabel));
        });
        if (ok) {
            LOGGER.info("Registered Dynamic Hammer settings button in Vault Hunters Options (3.22.2+)");
        }
    }

    /** Testable core registration routine taking an explicit {@link ClassLoader} and click action. */
    static boolean registerWithClassLoader(ClassLoader loader, Runnable onOpenClick) {
        return registerWithClassLoader(loader, onOpenClick, UpdateNoticeService::currentNotice);
    }

    /** Testable core registration routine with injectable update-notice supplier. */
    static boolean registerWithClassLoader(
            ClassLoader loader,
            Runnable onOpenClick,
            Supplier<UpdateNotice> noticeSupplier
    ) {
        try {
            VaultHandles handles = resolveVaultHandles(loader);
            Consumer<List<Object>> consumer = registeredConsumer;
            if (consumer == null) {
                consumer = createEntryConsumer(handles, onOpenClick, noticeSupplier);
                registeredConsumer = consumer;
            }
            handles.registerMethod().invoke(null, consumer);
            return true;
        } catch (ClassNotFoundException | NoSuchMethodException | IllegalArgumentException unavailable) {
            // Expected on Vault < 3.22.2 (OptionsCatalogue.register was added in 3.22.2).
            LOGGER.debug("Vault Hunters OptionsCatalogue.register unavailable; skipping button registration");
            return false;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            LOGGER.debug("Could not register Dynamic Hammer button in Vault Hunters Options", failure);
            return false;
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static VaultHandles resolveVaultHandles(ClassLoader loader) throws ReflectiveOperationException {
        Class<?> catalogueClass = Class.forName(OPTIONS_CATALOGUE_CLASS, false, loader);
        Method registerMethod = catalogueClass.getMethod("register", Consumer.class);

        Class<?> optionEntryClass = Class.forName(OPTION_ENTRY_CLASS, false, loader);
        Method tabMethod = optionEntryClass.getMethod("tab");
        Method sectionMethod = optionEntryClass.getMethod("section");

        Class<?> menuTabClass = Class.forName(MENU_TAB_CLASS, false, loader);
        Class<?> optionsMenuTabClass = Class.forName(OPTIONS_MENU_TAB_CLASS, false, loader);
        Object vaultTab = Enum.valueOf((Class<? extends Enum>) optionsMenuTabClass, "VAULT");

        Class<?> buttonEntryClass = Class.forName(BUTTON_ENTRY_CLASS, false, loader);
        Constructor<?> buttonCtor = buttonEntryClass.getConstructor(
                String.class, menuTabClass, String.class, String.class,
                String.class, String.class, Runnable.class, Supplier.class
        );
        return new VaultHandles(registerMethod, optionEntryClass, tabMethod, sectionMethod, vaultTab, buttonCtor);
    }

    private static Consumer<List<Object>> createEntryConsumer(
            VaultHandles handles,
            Runnable onOpenClick,
            Supplier<UpdateNotice> noticeSupplier
    ) {
        Supplier<String> alwaysEnabled = () -> null;
        return entries -> {
            try {
                UpdateNotice notice = noticeSupplier != null ? noticeSupplier.get() : null;
                Object entry = handles.buttonCtor().newInstance(
                        ENTRY_ID,
                        handles.vaultTab(),
                        SECTION_NAME,
                        formatEntryLabel(notice),
                        formatEntryDescription(notice),
                        BUTTON_LABEL,
                        onOpenClick,
                        alwaysEnabled
                );
                insertEntry(entries, entry, handles);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
                LOGGER.debug("Could not construct Vault Options ButtonEntry for Dynamic Hammer", failure);
            }
        };
    }

    private static void insertEntry(List<Object> entries, Object entry, VaultHandles handles) {
        int lastQolBeforeOptimizationIndex = -1;
        int firstOptimizationIndex = -1;
        for (int i = 0; i < entries.size(); i++) {
            String section = matchVaultSection(entries.get(i), handles);
            if (SECTION_NAME.equals(section) && firstOptimizationIndex < 0) {
                lastQolBeforeOptimizationIndex = i;
            } else if (firstOptimizationIndex < 0 && OPTIMIZATION_SECTION_NAME.equals(section)) {
                firstOptimizationIndex = i;
            }
        }
        if (lastQolBeforeOptimizationIndex >= 0) {
            entries.add(lastQolBeforeOptimizationIndex + 1, entry);
        } else if (firstOptimizationIndex >= 0) {
            entries.add(firstOptimizationIndex, entry);
        } else {
            entries.add(entry);
        }
    }

    private static String matchVaultSection(Object existing, VaultHandles handles) {
        if (existing == null || !handles.optionEntryClass().isInstance(existing)) {
            return null;
        }
        try {
            if (!Objects.equals(handles.tabMethod().invoke(existing), handles.vaultTab())) {
                return null;
            }
            Object section = handles.sectionMethod().invoke(existing);
            return section instanceof String text ? text : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException failure) {
            LOGGER.debug("Skipping unreadable Vault Options entry while finding QOL insertion point", failure);
            return null;
        }
    }

    private static String severityColorPrefix(UpdateNotice notice) {
        return notice.severity() == UpdateNotice.Severity.CRITICAL ? "\u00A7c" : "\u00A76";
    }

    static String formatEntryLabel(UpdateNotice notice) {
        if (notice == null) {
            return ENTRY_LABEL;
        }
        String suffix = notice.severity() == UpdateNotice.Severity.CRITICAL ? "(Critical Update)" : "(Update)";
        return ENTRY_LABEL + " " + severityColorPrefix(notice) + suffix;
    }

    static String formatEntryDescription(UpdateNotice notice) {
        if (notice == null) {
            return ENTRY_DESCRIPTION;
        }
        boolean critical = notice.severity() == UpdateNotice.Severity.CRITICAL;
        String heading = (critical ? "Critical Update Available" : "Update Available")
                + " (v" + notice.targetVersion() + ")";
        String detail = notice.message() != null && !notice.message().isBlank()
                ? ": " + notice.message().trim()
                : "";
        return ENTRY_DESCRIPTION + "\n" + severityColorPrefix(notice) + heading + detail;
    }

    static void resetForTesting() {
        ATTEMPTED.set(false);
        registeredConsumer = null;
    }
}
