package dev.hoyin1600p.dynamichammer.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.hoyin1600p.dynamichammer.client.update.UpdateNotice;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

final class VaultOptionsIntegrationTest {
    private static final String MENU_TAB = "iskallia/vault/client/gui/screen/options/MenuTab";
    private static final String OPTIONS_MENU_TAB = "iskallia/vault/client/gui/screen/options/OptionsMenuTab";
    private static final String OPTION_ENTRY = "iskallia/vault/client/gui/screen/options/entry/OptionEntry";
    private static final String BUTTON_ENTRY = "iskallia/vault/client/gui/screen/options/entry/ButtonEntry";
    private static final String THROWING_ENTRY = "iskallia/vault/client/gui/screen/options/entry/ThrowingEntry";
    private static final String OPTIONS_CATALOGUE = "iskallia/vault/client/gui/screen/options/entry/OptionsCatalogue";

    @BeforeEach
    void setUp() {
        VaultOptionsIntegration.resetForTesting();
    }

    @AfterEach
    void tearDown() {
        VaultOptionsIntegration.resetForTesting();
    }

    @Test
    void absentOptionsCatalogueIsGracefulNoOp() {
        ClassLoader empty = new ClassLoader(null) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                throw new ClassNotFoundException(name);
            }
        };
        assertFalse(VaultOptionsIntegration.registerWithClassLoader(empty, () -> {}));
    }

    @Test
    void vaultWithoutRegisterMethodIsGracefulNoOp() {
        SyntheticVaultClassLoader loader = new SyntheticVaultClassLoader(false);
        assertFalse(VaultOptionsIntegration.registerWithClassLoader(loader, () -> {}));
    }

    @Test
    void duplicateRegistrationReusesSingleConsumerAndCreatesFreshEntriesWithExactCtor() throws Exception {
        SyntheticVaultClassLoader loader = new SyntheticVaultClassLoader(true);
        AtomicInteger clicks = new AtomicInteger();

        assertTrue(VaultOptionsIntegration.registerWithClassLoader(loader, clicks::incrementAndGet, () -> null));
        assertTrue(VaultOptionsIntegration.registerWithClassLoader(loader, clicks::incrementAndGet, () -> null));

        CopyOnWriteArrayList<Consumer<List<Object>>> consumers = registeredConsumers(loader);
        assertEquals(1, consumers.size(), "addIfAbsent must deduplicate the single stored Consumer");

        Consumer<List<Object>> registered = consumers.get(0);
        List<Object> firstScreenEntries = new ArrayList<>();
        List<Object> secondScreenEntries = new ArrayList<>();
        registered.accept(firstScreenEntries);
        registered.accept(secondScreenEntries);

        assertEquals(1, firstScreenEntries.size());
        assertEquals(1, secondScreenEntries.size());
        Object firstEntry = firstScreenEntries.get(0);
        Object secondEntry = secondScreenEntries.get(0);
        assertNotSame(firstEntry, secondEntry, "Each clientEntries() call must construct a fresh ButtonEntry");
        assertSame(firstEntry.getClass(), secondEntry.getClass());

        assertEquals("dynamichammer_settings", entryId(firstEntry));
        assertEquals("QOL", entrySection(firstEntry));
        assertEquals("Dynamic Hammer", entryLabel(firstEntry));

        Field buttonLabelField = firstEntry.getClass().getField("buttonLabel");
        assertEquals("Settings...", buttonLabelField.get(firstEntry));

        Field actionField = firstEntry.getClass().getField("action");
        ((Runnable) actionField.get(firstEntry)).run();
        assertEquals(1, clicks.get());
    }

    @Test
    void insertsQolDirectlyBeforeOptimizationModsWhenOptimizationRegisteredFirst() throws Exception {
        SyntheticVaultClassLoader loader = new SyntheticVaultClassLoader(true);
        Object vaultTab = enumTab(loader, "VAULT");

        assertTrue(VaultOptionsIntegration.registerWithClassLoader(loader, () -> {}, () -> null));
        Consumer<List<Object>> consumer = registeredConsumers(loader).get(0);

        List<Object> entries = new ArrayList<>();
        entries.add(newButtonEntry(loader, "vault_general", vaultTab, "General"));
        entries.add(newButtonEntry(loader, "vhaccelerator_settings", vaultTab, "Optimization Mods"));
        entries.add(newButtonEntry(loader, "vro_settings", vaultTab, "Optimization Mods"));

        consumer.accept(entries);

        assertEquals(
                List.of("vault_general", "dynamichammer_settings", "vhaccelerator_settings", "vro_settings"),
                entryIds(entries)
        );
        assertEquals("QOL", entrySection(entries.get(1)));
    }

    @Test
    void appendsQolWhenOptimizationModsNotPresentYetSoLaterOptimizationModsLandBelow() throws Exception {
        SyntheticVaultClassLoader loader = new SyntheticVaultClassLoader(true);
        Object vaultTab = enumTab(loader, "VAULT");

        assertTrue(VaultOptionsIntegration.registerWithClassLoader(loader, () -> {}, () -> null));
        Consumer<List<Object>> consumer = registeredConsumers(loader).get(0);

        List<Object> entries = new ArrayList<>();
        entries.add(newButtonEntry(loader, "vault_general", vaultTab, "General"));

        consumer.accept(entries);
        entries.add(newButtonEntry(loader, "vhaccelerator_settings", vaultTab, "Optimization Mods"));

        assertEquals(
                List.of("vault_general", "dynamichammer_settings", "vhaccelerator_settings"),
                entryIds(entries)
        );
    }

    @Test
    void groupsRightAfterExistingQolEntryOnVaultTab() throws Exception {
        SyntheticVaultClassLoader loader = new SyntheticVaultClassLoader(true);
        Object vaultTab = enumTab(loader, "VAULT");

        assertTrue(VaultOptionsIntegration.registerWithClassLoader(loader, () -> {}, () -> null));
        Consumer<List<Object>> consumer = registeredConsumers(loader).get(0);

        List<Object> entries = new ArrayList<>();
        entries.add(newButtonEntry(loader, "vault_general", vaultTab, "General"));
        entries.add(newButtonEntry(loader, "other_qol_1", vaultTab, "QOL"));
        entries.add(newButtonEntry(loader, "other_qol_2", vaultTab, "QOL"));
        entries.add(newButtonEntry(loader, "vhaccelerator_settings", vaultTab, "Optimization Mods"));

        consumer.accept(entries);

        assertEquals(
                List.of("vault_general", "other_qol_1", "other_qol_2", "dynamichammer_settings",
                        "vhaccelerator_settings"),
                entryIds(entries)
        );
    }

    @Test
    void insertsBeforeOptimizationModsEvenWhenAnotherQolEntryAppearsAfterOptimizationMods() throws Exception {
        SyntheticVaultClassLoader loader = new SyntheticVaultClassLoader(true);
        Object vaultTab = enumTab(loader, "VAULT");

        assertTrue(VaultOptionsIntegration.registerWithClassLoader(loader, () -> {}, () -> null));
        Consumer<List<Object>> consumer = registeredConsumers(loader).get(0);

        List<Object> entries = new ArrayList<>();
        entries.add(newButtonEntry(loader, "vault_general", vaultTab, "General"));
        entries.add(newButtonEntry(loader, "vro_settings", vaultTab, "Optimization Mods"));
        entries.add(newButtonEntry(loader, "other_qol", vaultTab, "QOL"));

        consumer.accept(entries);

        assertEquals(
                List.of("vault_general", "dynamichammer_settings", "vro_settings", "other_qol"),
                entryIds(entries)
        );
        assertEquals("QOL", entrySection(entries.get(1)));
    }

    @Test
    void ignoresQolAndOptimizationModsEntriesOnOtherTabs() throws Exception {
        SyntheticVaultClassLoader loader = new SyntheticVaultClassLoader(true);
        Object vaultTab = enumTab(loader, "VAULT");
        Object gearTab = enumTab(loader, "GEAR");

        assertTrue(VaultOptionsIntegration.registerWithClassLoader(loader, () -> {}, () -> null));
        Consumer<List<Object>> consumer = registeredConsumers(loader).get(0);

        List<Object> entriesWithoutVaultOpt = new ArrayList<>();
        entriesWithoutVaultOpt.add(newButtonEntry(loader, "gear_qol", gearTab, "QOL"));
        entriesWithoutVaultOpt.add(newButtonEntry(loader, "gear_opt", gearTab, "Optimization Mods"));
        entriesWithoutVaultOpt.add(newButtonEntry(loader, "vault_general", vaultTab, "General"));

        consumer.accept(entriesWithoutVaultOpt);

        assertEquals(
                List.of("gear_qol", "gear_opt", "vault_general", "dynamichammer_settings"),
                entryIds(entriesWithoutVaultOpt)
        );

        List<Object> entriesWithVaultOpt = new ArrayList<>();
        entriesWithVaultOpt.add(newButtonEntry(loader, "gear_qol", gearTab, "QOL"));
        entriesWithVaultOpt.add(newButtonEntry(loader, "gear_opt", gearTab, "Optimization Mods"));
        entriesWithVaultOpt.add(newButtonEntry(loader, "vault_general", vaultTab, "General"));
        entriesWithVaultOpt.add(newButtonEntry(loader, "vhaccelerator_settings", vaultTab, "Optimization Mods"));

        consumer.accept(entriesWithVaultOpt);

        assertEquals(
                List.of("gear_qol", "gear_opt", "vault_general", "dynamichammer_settings",
                        "vhaccelerator_settings"),
                entryIds(entriesWithVaultOpt)
        );
    }

    @Test
    void skipsMalformedOrThrowingEntriesCleanlyWhileScanning() throws Exception {
        SyntheticVaultClassLoader loader = new SyntheticVaultClassLoader(true);
        Object vaultTab = enumTab(loader, "VAULT");
        Object throwing = Class.forName(THROWING_ENTRY.replace('/', '.'), true, loader)
                .getConstructor()
                .newInstance();

        assertTrue(VaultOptionsIntegration.registerWithClassLoader(loader, () -> {}, () -> null));
        Consumer<List<Object>> consumer = registeredConsumers(loader).get(0);

        List<Object> entries = new ArrayList<>();
        entries.add(null);
        entries.add("unrelated_element");
        entries.add(throwing);
        entries.add(newButtonEntry(loader, "vhaccelerator_settings", vaultTab, "Optimization Mods"));

        consumer.accept(entries);

        assertEquals(5, entries.size());
        assertEquals("dynamichammer_settings", entryId(entries.get(3)));
        assertEquals("vhaccelerator_settings", entryId(entries.get(4)));
    }

    @Test
    void entryLabelAndDescriptionIncludeColoredUpdateSeverityWhenAvailable() {
        assertEquals("Dynamic Hammer", VaultOptionsIntegration.formatEntryLabel(null));
        assertFalse(VaultOptionsIntegration.formatEntryDescription(null).contains("Update Available"));

        UpdateNotice normal = new UpdateNotice(
                "dynamichammer",
                "Dynamic Hammer",
                "0.2.0",
                UpdateNotice.Severity.NORMAL,
                "Vault options integration",
                "https://www.curseforge.com/minecraft/mc-mods/dynamic-hammers"
        );
        assertEquals("Dynamic Hammer \u00A76(Update)", VaultOptionsIntegration.formatEntryLabel(normal));
        assertTrue(VaultOptionsIntegration.formatEntryDescription(normal)
                .endsWith("\n\u00A76Update Available (v0.2.0): Vault options integration"));

        UpdateNotice critical = new UpdateNotice(
                "dynamichammer",
                "Dynamic Hammer",
                "0.2.1",
                UpdateNotice.Severity.CRITICAL,
                "Fixes server crash",
                "https://www.curseforge.com/minecraft/mc-mods/dynamic-hammers"
        );
        assertEquals("Dynamic Hammer \u00A7c(Critical Update)", VaultOptionsIntegration.formatEntryLabel(critical));
        assertTrue(VaultOptionsIntegration.formatEntryDescription(critical)
                .endsWith("\n\u00A7cCritical Update Available (v0.2.1): Fixes server crash"));

        UpdateNotice blankMessage = new UpdateNotice(
                "dynamichammer",
                "Dynamic Hammer",
                "0.2.2",
                UpdateNotice.Severity.NORMAL,
                "   ",
                "https://www.curseforge.com/minecraft/mc-mods/dynamic-hammers"
        );
        assertTrue(VaultOptionsIntegration.formatEntryDescription(blankMessage)
                .endsWith("\n\u00A76Update Available (v0.2.2)"));
    }

    @SuppressWarnings("unchecked")
    private static CopyOnWriteArrayList<Consumer<List<Object>>> registeredConsumers(
            SyntheticVaultClassLoader loader
    ) throws Exception {
        Class<?> catalogue = Class.forName(OPTIONS_CATALOGUE.replace('/', '.'), true, loader);
        Field consumersField = catalogue.getField("CONSUMERS");
        return (CopyOnWriteArrayList<Consumer<List<Object>>>) consumersField.get(null);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object enumTab(SyntheticVaultClassLoader loader, String name) throws Exception {
        Class<?> enumClass = Class.forName(OPTIONS_MENU_TAB.replace('/', '.'), true, loader);
        return Enum.valueOf((Class<? extends Enum>) enumClass, name);
    }

    private static Object newButtonEntry(
            SyntheticVaultClassLoader loader,
            String id,
            Object tab,
            String section
    ) throws Exception {
        Class<?> menuTabClass = Class.forName(MENU_TAB.replace('/', '.'), true, loader);
        Class<?> buttonEntryClass = Class.forName(BUTTON_ENTRY.replace('/', '.'), true, loader);
        Constructor<?> ctor = buttonEntryClass.getConstructor(
                String.class,
                menuTabClass,
                String.class,
                String.class,
                String.class,
                String.class,
                Runnable.class,
                Supplier.class
        );
        return ctor.newInstance(id, tab, section, id, "desc", "Open", (Runnable) () -> {}, (Supplier<String>) () -> null);
    }

    private static String entryId(Object entry) throws Exception {
        Method idMethod = entry.getClass().getMethod("id");
        return (String) idMethod.invoke(entry);
    }

    private static String entrySection(Object entry) throws Exception {
        Method sectionMethod = entry.getClass().getMethod("section");
        return (String) sectionMethod.invoke(entry);
    }

    private static String entryLabel(Object entry) throws Exception {
        Method labelMethod = entry.getClass().getMethod("label");
        return (String) labelMethod.invoke(entry);
    }

    private static List<String> entryIds(List<Object> entries) throws Exception {
        List<String> ids = new ArrayList<>(entries.size());
        for (Object entry : entries) {
            ids.add(entryId(entry));
        }
        return ids;
    }

    /**
     * Child-first ClassLoader generating minimal in-memory Vault 3.22.x option classes so tests
     * stay isolated from whichever Vault jar happens to be on the Gradle test classpath.
     */
    private static final class SyntheticVaultClassLoader extends ClassLoader {
        private final Map<String, byte[]> classes = new HashMap<>();

        SyntheticVaultClassLoader(boolean includeRegisterMethod) {
            super(VaultOptionsIntegrationTest.class.getClassLoader());
            classes.put(MENU_TAB.replace('/', '.'), generateMenuTab());
            classes.put(OPTIONS_MENU_TAB.replace('/', '.'), generateOptionsMenuTab());
            classes.put(OPTION_ENTRY.replace('/', '.'), generateOptionEntry());
            classes.put(BUTTON_ENTRY.replace('/', '.'), generateButtonEntry());
            classes.put(THROWING_ENTRY.replace('/', '.'), generateThrowingEntry());
            classes.put(OPTIONS_CATALOGUE.replace('/', '.'), generateOptionsCatalogue(includeRegisterMethod));
        }

        @Override
        protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            synchronized (getClassLoadingLock(name)) {
                Class<?> loaded = findLoadedClass(name);
                if (loaded == null) {
                    byte[] bytes = classes.get(name);
                    if (bytes != null) {
                        loaded = defineClass(name, bytes, 0, bytes.length);
                    } else {
                        loaded = super.loadClass(name, false);
                    }
                }
                if (resolve) {
                    resolveClass(loaded);
                }
                return loaded;
            }
        }

        private static byte[] generateMenuTab() {
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT,
                    MENU_TAB, null, "java/lang/Object", null);
            cw.visitEnd();
            return cw.toByteArray();
        }

        private static byte[] generateOptionsMenuTab() {
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER | Opcodes.ACC_ENUM,
                    OPTIONS_MENU_TAB,
                    "Ljava/lang/Enum<L" + OPTIONS_MENU_TAB + ";>;L" + MENU_TAB + ";",
                    "java/lang/Enum",
                    new String[] {MENU_TAB});

            cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_ENUM,
                    "VAULT", "L" + OPTIONS_MENU_TAB + ";", null, null).visitEnd();
            cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_ENUM,
                    "GEAR", "L" + OPTIONS_MENU_TAB + ";", null, null).visitEnd();
            cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_SYNTHETIC,
                    "$VALUES", "[L" + OPTIONS_MENU_TAB + ";", null, null).visitEnd();

            MethodVisitor init = cw.visitMethod(Opcodes.ACC_PRIVATE, "<init>", "(Ljava/lang/String;I)V", null, null);
            init.visitCode();
            init.visitVarInsn(Opcodes.ALOAD, 0);
            init.visitVarInsn(Opcodes.ALOAD, 1);
            init.visitVarInsn(Opcodes.ILOAD, 2);
            init.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Enum", "<init>", "(Ljava/lang/String;I)V", false);
            init.visitInsn(Opcodes.RETURN);
            init.visitMaxs(0, 0);
            init.visitEnd();

            MethodVisitor clinit = cw.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            clinit.visitCode();
            clinit.visitTypeInsn(Opcodes.NEW, OPTIONS_MENU_TAB);
            clinit.visitInsn(Opcodes.DUP);
            clinit.visitLdcInsn("VAULT");
            clinit.visitInsn(Opcodes.ICONST_0);
            clinit.visitMethodInsn(Opcodes.INVOKESPECIAL, OPTIONS_MENU_TAB, "<init>", "(Ljava/lang/String;I)V", false);
            clinit.visitFieldInsn(Opcodes.PUTSTATIC, OPTIONS_MENU_TAB, "VAULT", "L" + OPTIONS_MENU_TAB + ";");

            clinit.visitTypeInsn(Opcodes.NEW, OPTIONS_MENU_TAB);
            clinit.visitInsn(Opcodes.DUP);
            clinit.visitLdcInsn("GEAR");
            clinit.visitInsn(Opcodes.ICONST_1);
            clinit.visitMethodInsn(Opcodes.INVOKESPECIAL, OPTIONS_MENU_TAB, "<init>", "(Ljava/lang/String;I)V", false);
            clinit.visitFieldInsn(Opcodes.PUTSTATIC, OPTIONS_MENU_TAB, "GEAR", "L" + OPTIONS_MENU_TAB + ";");

            clinit.visitInsn(Opcodes.ICONST_2);
            clinit.visitTypeInsn(Opcodes.ANEWARRAY, OPTIONS_MENU_TAB);
            clinit.visitInsn(Opcodes.DUP);
            clinit.visitInsn(Opcodes.ICONST_0);
            clinit.visitFieldInsn(Opcodes.GETSTATIC, OPTIONS_MENU_TAB, "VAULT", "L" + OPTIONS_MENU_TAB + ";");
            clinit.visitInsn(Opcodes.AASTORE);
            clinit.visitInsn(Opcodes.DUP);
            clinit.visitInsn(Opcodes.ICONST_1);
            clinit.visitFieldInsn(Opcodes.GETSTATIC, OPTIONS_MENU_TAB, "GEAR", "L" + OPTIONS_MENU_TAB + ";");
            clinit.visitInsn(Opcodes.AASTORE);
            clinit.visitFieldInsn(Opcodes.PUTSTATIC, OPTIONS_MENU_TAB, "$VALUES", "[L" + OPTIONS_MENU_TAB + ";");
            clinit.visitInsn(Opcodes.RETURN);
            clinit.visitMaxs(0, 0);
            clinit.visitEnd();

            MethodVisitor values = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                    "values", "()[L" + OPTIONS_MENU_TAB + ";", null, null);
            values.visitCode();
            values.visitFieldInsn(Opcodes.GETSTATIC, OPTIONS_MENU_TAB, "$VALUES", "[L" + OPTIONS_MENU_TAB + ";");
            values.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "[L" + OPTIONS_MENU_TAB + ";", "clone", "()Ljava/lang/Object;", false);
            values.visitTypeInsn(Opcodes.CHECKCAST, "[L" + OPTIONS_MENU_TAB + ";");
            values.visitInsn(Opcodes.ARETURN);
            values.visitMaxs(0, 0);
            values.visitEnd();

            cw.visitEnd();
            return cw.toByteArray();
        }

        private static byte[] generateOptionEntry() {
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_SUPER,
                    OPTION_ENTRY, null, "java/lang/Object", null);

            String menuTabDesc = "L" + MENU_TAB + ";";
            cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "id", "Ljava/lang/String;", null, null).visitEnd();
            cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "tab", menuTabDesc, null, null).visitEnd();
            cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "section", "Ljava/lang/String;", null, null).visitEnd();
            cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "label", "Ljava/lang/String;", null, null).visitEnd();
            cw.visitField(Opcodes.ACC_PRIVATE | Opcodes.ACC_FINAL, "description", "Ljava/lang/String;", null, null).visitEnd();

            String ctorDesc = "(Ljava/lang/String;" + menuTabDesc
                    + "Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V";
            MethodVisitor ctor = cw.visitMethod(Opcodes.ACC_PROTECTED, "<init>", ctorDesc, null, null);
            ctor.visitCode();
            ctor.visitVarInsn(Opcodes.ALOAD, 0);
            ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
            ctor.visitVarInsn(Opcodes.ALOAD, 0);
            ctor.visitVarInsn(Opcodes.ALOAD, 1);
            ctor.visitFieldInsn(Opcodes.PUTFIELD, OPTION_ENTRY, "id", "Ljava/lang/String;");
            ctor.visitVarInsn(Opcodes.ALOAD, 0);
            ctor.visitVarInsn(Opcodes.ALOAD, 2);
            ctor.visitFieldInsn(Opcodes.PUTFIELD, OPTION_ENTRY, "tab", menuTabDesc);
            ctor.visitVarInsn(Opcodes.ALOAD, 0);
            ctor.visitVarInsn(Opcodes.ALOAD, 3);
            ctor.visitFieldInsn(Opcodes.PUTFIELD, OPTION_ENTRY, "section", "Ljava/lang/String;");
            ctor.visitVarInsn(Opcodes.ALOAD, 0);
            ctor.visitVarInsn(Opcodes.ALOAD, 4);
            ctor.visitFieldInsn(Opcodes.PUTFIELD, OPTION_ENTRY, "label", "Ljava/lang/String;");
            ctor.visitVarInsn(Opcodes.ALOAD, 0);
            ctor.visitVarInsn(Opcodes.ALOAD, 5);
            ctor.visitFieldInsn(Opcodes.PUTFIELD, OPTION_ENTRY, "description", "Ljava/lang/String;");
            ctor.visitInsn(Opcodes.RETURN);
            ctor.visitMaxs(0, 0);
            ctor.visitEnd();

            addGetter(cw, OPTION_ENTRY, "id", "Ljava/lang/String;");
            addGetter(cw, OPTION_ENTRY, "tab", menuTabDesc);
            addGetter(cw, OPTION_ENTRY, "section", "Ljava/lang/String;");
            addGetter(cw, OPTION_ENTRY, "label", "Ljava/lang/String;");
            addGetter(cw, OPTION_ENTRY, "description", "Ljava/lang/String;");

            cw.visitEnd();
            return cw.toByteArray();
        }

        private static void addGetter(ClassWriter cw, String owner, String fieldName, String fieldDesc) {
            MethodVisitor getter = cw.visitMethod(Opcodes.ACC_PUBLIC, fieldName, "()" + fieldDesc, null, null);
            getter.visitCode();
            getter.visitVarInsn(Opcodes.ALOAD, 0);
            getter.visitFieldInsn(Opcodes.GETFIELD, owner, fieldName, fieldDesc);
            getter.visitInsn(Opcodes.ARETURN);
            getter.visitMaxs(0, 0);
            getter.visitEnd();
        }

        private static byte[] generateButtonEntry() {
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER,
                    BUTTON_ENTRY, null, OPTION_ENTRY, null);
            cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "buttonLabel", "Ljava/lang/String;", null, null).visitEnd();
            cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL, "action", "Ljava/lang/Runnable;", null, null).visitEnd();

            String superCtorDesc = "(Ljava/lang/String;L" + MENU_TAB
                    + ";Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V";

            // Exact 8-arg String-label constructor
            String desc1 = "(Ljava/lang/String;L" + MENU_TAB
                    + ";Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/lang/Runnable;Ljava/util/function/Supplier;)V";
            MethodVisitor ctor1 = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", desc1, null, null);
            ctor1.visitCode();
            ctor1.visitVarInsn(Opcodes.ALOAD, 0);
            ctor1.visitVarInsn(Opcodes.ALOAD, 1);
            ctor1.visitVarInsn(Opcodes.ALOAD, 2);
            ctor1.visitVarInsn(Opcodes.ALOAD, 3);
            ctor1.visitVarInsn(Opcodes.ALOAD, 4);
            ctor1.visitVarInsn(Opcodes.ALOAD, 5);
            ctor1.visitMethodInsn(Opcodes.INVOKESPECIAL, OPTION_ENTRY, "<init>", superCtorDesc, false);
            ctor1.visitVarInsn(Opcodes.ALOAD, 0);
            ctor1.visitVarInsn(Opcodes.ALOAD, 6);
            ctor1.visitFieldInsn(Opcodes.PUTFIELD, BUTTON_ENTRY, "buttonLabel", "Ljava/lang/String;");
            ctor1.visitVarInsn(Opcodes.ALOAD, 0);
            ctor1.visitVarInsn(Opcodes.ALOAD, 7);
            ctor1.visitFieldInsn(Opcodes.PUTFIELD, BUTTON_ENTRY, "action", "Ljava/lang/Runnable;");
            ctor1.visitInsn(Opcodes.RETURN);
            ctor1.visitMaxs(0, 0);
            ctor1.visitEnd();

            // Competing 3.22.2+ overload where arg 6 is Supplier<String>
            String desc2 = "(Ljava/lang/String;L" + MENU_TAB
                    + ";Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;Ljava/util/function/Supplier;Ljava/lang/Runnable;Ljava/util/function/Supplier;)V";
            MethodVisitor ctor2 = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", desc2, null, null);
            ctor2.visitCode();
            ctor2.visitVarInsn(Opcodes.ALOAD, 0);
            ctor2.visitVarInsn(Opcodes.ALOAD, 1);
            ctor2.visitVarInsn(Opcodes.ALOAD, 2);
            ctor2.visitVarInsn(Opcodes.ALOAD, 3);
            ctor2.visitVarInsn(Opcodes.ALOAD, 4);
            ctor2.visitVarInsn(Opcodes.ALOAD, 5);
            ctor2.visitMethodInsn(Opcodes.INVOKESPECIAL, OPTION_ENTRY, "<init>", superCtorDesc, false);
            ctor2.visitVarInsn(Opcodes.ALOAD, 0);
            ctor2.visitLdcInsn("WRONG_OVERLOAD");
            ctor2.visitFieldInsn(Opcodes.PUTFIELD, BUTTON_ENTRY, "buttonLabel", "Ljava/lang/String;");
            ctor2.visitVarInsn(Opcodes.ALOAD, 0);
            ctor2.visitVarInsn(Opcodes.ALOAD, 7);
            ctor2.visitFieldInsn(Opcodes.PUTFIELD, BUTTON_ENTRY, "action", "Ljava/lang/Runnable;");
            ctor2.visitInsn(Opcodes.RETURN);
            ctor2.visitMaxs(0, 0);
            ctor2.visitEnd();

            cw.visitEnd();
            return cw.toByteArray();
        }

        private static byte[] generateThrowingEntry() {
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER,
                    THROWING_ENTRY, null, OPTION_ENTRY, null);

            String superCtorDesc = "(Ljava/lang/String;L" + MENU_TAB
                    + ";Ljava/lang/String;Ljava/lang/String;Ljava/lang/String;)V";
            MethodVisitor ctor = cw.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
            ctor.visitCode();
            ctor.visitVarInsn(Opcodes.ALOAD, 0);
            ctor.visitLdcInsn("throwing");
            ctor.visitInsn(Opcodes.ACONST_NULL);
            ctor.visitLdcInsn("Broken");
            ctor.visitLdcInsn("Broken");
            ctor.visitLdcInsn("Broken");
            ctor.visitMethodInsn(Opcodes.INVOKESPECIAL, OPTION_ENTRY, "<init>", superCtorDesc, false);
            ctor.visitInsn(Opcodes.RETURN);
            ctor.visitMaxs(0, 0);
            ctor.visitEnd();

            MethodVisitor tab = cw.visitMethod(Opcodes.ACC_PUBLIC, "tab", "()L" + MENU_TAB + ";", null, null);
            tab.visitCode();
            tab.visitTypeInsn(Opcodes.NEW, "java/lang/RuntimeException");
            tab.visitInsn(Opcodes.DUP);
            tab.visitLdcInsn("Simulated broken option entry");
            tab.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/RuntimeException", "<init>", "(Ljava/lang/String;)V", false);
            tab.visitInsn(Opcodes.ATHROW);
            tab.visitMaxs(0, 0);
            tab.visitEnd();

            cw.visitEnd();
            return cw.toByteArray();
        }

        private static byte[] generateOptionsCatalogue(boolean includeRegisterMethod) {
            ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER,
                    OPTIONS_CATALOGUE, null, "java/lang/Object", null);
            cw.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL,
                    "CONSUMERS", "Ljava/util/concurrent/CopyOnWriteArrayList;", null, null).visitEnd();

            MethodVisitor clinit = cw.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
            clinit.visitCode();
            clinit.visitTypeInsn(Opcodes.NEW, "java/util/concurrent/CopyOnWriteArrayList");
            clinit.visitInsn(Opcodes.DUP);
            clinit.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/util/concurrent/CopyOnWriteArrayList", "<init>", "()V", false);
            clinit.visitFieldInsn(Opcodes.PUTSTATIC, OPTIONS_CATALOGUE, "CONSUMERS",
                    "Ljava/util/concurrent/CopyOnWriteArrayList;");
            clinit.visitInsn(Opcodes.RETURN);
            clinit.visitMaxs(0, 0);
            clinit.visitEnd();

            if (includeRegisterMethod) {
                MethodVisitor reg = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC,
                        "register", "(Ljava/util/function/Consumer;)V", null, null);
                reg.visitCode();
                reg.visitFieldInsn(Opcodes.GETSTATIC, OPTIONS_CATALOGUE, "CONSUMERS",
                        "Ljava/util/concurrent/CopyOnWriteArrayList;");
                reg.visitVarInsn(Opcodes.ALOAD, 0);
                reg.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/concurrent/CopyOnWriteArrayList",
                        "addIfAbsent", "(Ljava/lang/Object;)Z", false);
                reg.visitInsn(Opcodes.POP);
                reg.visitInsn(Opcodes.RETURN);
                reg.visitMaxs(0, 0);
                reg.visitEnd();
            }

            cw.visitEnd();
            return cw.toByteArray();
        }
    }
}
