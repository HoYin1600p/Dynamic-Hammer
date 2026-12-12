package dev.hoyin1600p.dynamichammer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.hoyin1600p.dynamichammer.logic.HammerPositionLogic;
import dev.hoyin1600p.dynamichammer.network.ConfigureHammerPacket;
import dev.hoyin1600p.dynamichammer.network.ModNetwork;
import dev.hoyin1600p.dynamichammer.network.ResizeHammerPacket;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.ConstantDynamic;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Label;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.TypePath;

/**
 * Verifies dedicated-server safety by confirming that the mod entry point and common/server
 * classes contain no bytecode references to client-only classes.
 */
final class ServerIsolationTest {
    private static final List<Class<?>> COMMON_AND_SERVER_CLASSES = List.of(
            DynamicHammer.class,
            HammerSettings.class,
            HammerPositionLogic.class,
            ModNetwork.class,
            ConfigureHammerPacket.class,
            ResizeHammerPacket.class
    );

    @Test
    void commonAndServerClassesNeverReferenceClientClasses() throws IOException {
        ClassLoader loader = ServerIsolationTest.class.getClassLoader();
        Deque<String> queue = new ArrayDeque<>();
        Set<String> visited = new LinkedHashSet<>();

        for (Class<?> root : COMMON_AND_SERVER_CLASSES) {
            queue.add(root.getName().replace('.', '/'));
        }
        queue.add("dev/hoyin1600p/dynamichammer/network/NetworkCompletion");

        List<String> violations = new ArrayList<>();
        while (!queue.isEmpty()) {
            String internalName = queue.removeFirst();
            if (!visited.add(internalName)) {
                continue;
            }
            byte[] bytecode = readClassBytes(loader, internalName);
            List<String> nestedClasses = new ArrayList<>();
            scanBytecode(internalName, bytecode, violations, nestedClasses);
            for (String nested : nestedClasses) {
                if (!visited.contains(nested)) {
                    queue.addLast(nested);
                }
            }
        }

        assertTrue(
                violations.isEmpty(),
                () -> "Found forbidden client references in common/server classes:\n"
                        + String.join("\n", violations)
        );
    }

    @Test
    void bytecodeScannerCatchesClientReferences() {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER,
                "dev/hoyin1600p/dynamichammer/SyntheticLeak", null, "java/lang/Object", null);
        cw.visitField(Opcodes.ACC_PRIVATE, "screen", "Lnet/minecraft/client/gui/screens/Screen;", null, null)
                .visitEnd();
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "leak", "()V", null, null);
        mv.visitCode();
        mv.visitLdcInsn(Type.getObjectType("net/minecraftforge/client/ConfigGuiHandler$ConfigGuiFactory"));
        mv.visitInsn(Opcodes.POP);
        mv.visitMethodInsn(
                Opcodes.INVOKESTATIC,
                "dev/hoyin1600p/dynamichammer/client/ui/VaultOptionsIntegration",
                "registerIfAvailable",
                "()V",
                false
        );
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();

        List<String> violations = new ArrayList<>();
        scanBytecode("dev/hoyin1600p/dynamichammer/SyntheticLeak", cw.toByteArray(), violations, new ArrayList<>());
        assertFalse(violations.isEmpty(), "Scanner must flag forbidden client bytecode references");
        assertTrue(violations.stream().anyMatch(v -> v.contains("net/minecraft/client/")));
        assertTrue(violations.stream().anyMatch(v -> v.contains("ConfigGuiHandler")));
        assertTrue(violations.stream().anyMatch(v -> v.contains("dev/hoyin1600p/dynamichammer/client/")));
    }

    private static byte[] readClassBytes(ClassLoader loader, String internalName) throws IOException {
        try (InputStream stream = loader.getResourceAsStream(internalName + ".class")) {
            assertNotNull(stream, "Missing compiled class file for " + internalName);
            return stream.readAllBytes();
        }
    }

    private static void scanBytecode(
            String className,
            byte[] bytecode,
            List<String> violations,
            List<String> nestedClasses
    ) {
        String nestedPrefix = className + "$";
        ClassReader reader = new ClassReader(bytecode);
        reader.accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public void visit(
                    int version,
                    int access,
                    String name,
                    String signature,
                    String superName,
                    String[] interfaces
            ) {
                check(className, "class signature", signature, violations);
                check(className, "superclass", superName, violations);
                if (interfaces != null) {
                    for (String iface : interfaces) {
                        check(className, "interface", iface, violations);
                    }
                }
            }

            @Override
            public void visitInnerClass(String name, String outerName, String innerName, int access) {
                check(className, "innerClass", name, violations);
                if (name != null && name.startsWith(nestedPrefix)) {
                    nestedClasses.add(name);
                }
            }

            @Override
            public AnnotationVisitor visitAnnotation(String descriptor, boolean visible) {
                check(className, "annotation", descriptor, violations);
                return annotationScanner(className, "annotation", violations);
            }

            @Override
            public AnnotationVisitor visitTypeAnnotation(
                    int typeRef,
                    TypePath typePath,
                    String descriptor,
                    boolean visible
            ) {
                check(className, "typeAnnotation", descriptor, violations);
                return annotationScanner(className, "typeAnnotation", violations);
            }

            @Override
            public FieldVisitor visitField(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    Object value
            ) {
                String context = "field " + name;
                check(className, context, descriptor, violations);
                check(className, context, signature, violations);
                checkObject(className, context, value, violations);
                return new FieldVisitor(Opcodes.ASM9) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                        check(className, context + " annotation", desc, violations);
                        return annotationScanner(className, context + " annotation", violations);
                    }
                };
            }

            @Override
            public MethodVisitor visitMethod(
                    int access,
                    String name,
                    String descriptor,
                    String signature,
                    String[] exceptions
            ) {
                String context = "method " + name + descriptor;
                check(className, context, descriptor, violations);
                check(className, context, signature, violations);
                if (exceptions != null) {
                    for (String exception : exceptions) {
                        check(className, context + " throws", exception, violations);
                    }
                }
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public AnnotationVisitor visitAnnotation(String desc, boolean visible) {
                        check(className, context + " annotation", desc, violations);
                        return annotationScanner(className, context + " annotation", violations);
                    }

                    @Override
                    public AnnotationVisitor visitParameterAnnotation(int parameter, String desc, boolean visible) {
                        check(className, context + " param annotation", desc, violations);
                        return annotationScanner(className, context + " param annotation", violations);
                    }

                    @Override
                    public void visitTypeInsn(int opcode, String type) {
                        check(className, context + " typeInsn", type, violations);
                    }

                    @Override
                    public void visitFieldInsn(int opcode, String owner, String fieldName, String fieldDesc) {
                        check(className, context + " fieldInsn", owner, violations);
                        check(className, context + " fieldInsn", fieldDesc, violations);
                    }

                    @Override
                    public void visitMethodInsn(
                            int opcode,
                            String owner,
                            String methodName,
                            String methodDesc,
                            boolean isInterface
                    ) {
                        check(className, context + " methodInsn", owner, violations);
                        check(className, context + " methodInsn", methodDesc, violations);
                    }

                    @Override
                    public void visitInvokeDynamicInsn(
                            String indyName,
                            String indyDesc,
                            Handle bsm,
                            Object... bsmArgs
                    ) {
                        check(className, context + " invokedynamic", indyDesc, violations);
                        checkObject(className, context + " invokedynamic bsm", bsm, violations);
                        if (bsmArgs != null) {
                            for (Object arg : bsmArgs) {
                                checkObject(className, context + " invokedynamic arg", arg, violations);
                            }
                        }
                    }

                    @Override
                    public void visitLdcInsn(Object value) {
                        checkObject(className, context + " ldc", value, violations);
                    }

                    @Override
                    public void visitMultiANewArrayInsn(String desc, int numDimensions) {
                        check(className, context + " multianewarray", desc, violations);
                    }

                    @Override
                    public void visitTryCatchBlock(Label start, Label end, Label handler, String type) {
                        check(className, context + " catch", type, violations);
                    }

                    @Override
                    public void visitLocalVariable(
                            String varName,
                            String varDesc,
                            String varSig,
                            Label start,
                            Label end,
                            int index
                    ) {
                        check(className, context + " local " + varName, varDesc, violations);
                        check(className, context + " local " + varName, varSig, violations);
                    }
                };
            }
        }, 0);
    }

    private static AnnotationVisitor annotationScanner(
            String className,
            String context,
            List<String> violations
    ) {
        return new AnnotationVisitor(Opcodes.ASM9) {
            @Override
            public void visit(String name, Object value) {
                checkObject(className, context, value, violations);
            }

            @Override
            public void visitEnum(String name, String descriptor, String value) {
                check(className, context, descriptor, violations);
            }

            @Override
            public AnnotationVisitor visitAnnotation(String name, String descriptor) {
                check(className, context, descriptor, violations);
                return this;
            }

            @Override
            public AnnotationVisitor visitArray(String name) {
                return this;
            }
        };
    }

    private static void checkObject(
            String className,
            String context,
            Object value,
            List<String> violations
    ) {
        if (value instanceof String str) {
            check(className, context, str, violations);
        } else if (value instanceof Type type) {
            check(className, context, type.getDescriptor(), violations);
        } else if (value instanceof Handle handle) {
            check(className, context, handle.getOwner(), violations);
            check(className, context, handle.getDesc(), violations);
        } else if (value instanceof ConstantDynamic condy) {
            check(className, context, condy.getDescriptor(), violations);
            checkObject(className, context, condy.getBootstrapMethod(), violations);
            for (int i = 0; i < condy.getBootstrapMethodArgumentCount(); i++) {
                checkObject(className, context, condy.getBootstrapMethodArgument(i), violations);
            }
        }
    }

    private static void check(
            String className,
            String context,
            String reference,
            List<String> violations
    ) {
        if (isForbidden(reference)) {
            violations.add(className + " (" + context + "): " + reference);
        }
    }

    private static boolean isForbidden(String text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        return text.contains("net/minecraft/client/")
                || text.contains("net.minecraft.client.")
                || text.contains("net/minecraftforge/client/")
                || text.contains("net.minecraftforge.client.")
                || text.contains("ConfigGuiHandler")
                || text.contains("dev/hoyin1600p/dynamichammer/client/")
                || text.contains("dev.hoyin1600p.dynamichammer.client.");
    }
}
