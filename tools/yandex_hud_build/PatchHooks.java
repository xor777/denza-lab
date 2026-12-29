import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.immutable.*;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.builder.*;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
import com.android.tools.smali.dexlib2.rewriter.*;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.util.List;
import java.util.ArrayList;

/** Adds context entry and automotive guidance factory hooks to SHA-pinned code. */
public final class PatchHooks {
    public static void main(String[] args) throws Exception {
        String kind = args[2];
        String owner = kind.equals("context") ? "Lcom/yandex/mapkit/MapKitFactory;"
                : "Lihr0;";
        String name = kind.equals("context") ? "initialize" : "a";
        String parameter = kind.equals("context") ? "Landroid/content/Context;" : "Lcom/yandex/mapkit/navigation/automotive/Navigation;";
        int[] matches = {0}, calls = {0};
        DexFile input = DexFileFactory.loadDexFile(new File(args[0]), Opcodes.forApi(26));
        DexRewriter rewriter = new DexRewriter(new RewriterModule() {
            @Override public Rewriter<Method> getMethodRewriter(Rewriters unused) {
                return method -> {
                    if (!method.getDefiningClass().equals(owner) || !method.getName().equals(name)
                            || !method.getParameterTypes().equals(List.of(parameter))) return method;
                    matches[0]++;
                    MutableMethodImplementation code = new MutableMethodImplementation(method.getImplementation());

                    ImmutableMethodReference hook = new ImmutableMethodReference("Ldev/denza/hud/probe/HudModule;",
                            kind.equals("context") ? "initialize" : "attach",
                            kind.equals("context") ? List.of(parameter) : List.of("Ljava/lang/Object;", "Ljava/lang/Object;"), "V");
                    if (kind.equals("context")) {
                        // R8 reuses the Context parameter register later in this method.
                        // Capture it at entry; the module defers all work to the main queue.
                        code.addInstruction(0, new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE, code.getRegisterCount() - 1, 1, hook));
                        calls[0]++;
                    } else {
                        // Since 31.7.1 Navigator no longer exposes navigation() on Guidance. Capture the exact
                        // Navigation passed to the AUTO factory and its result as a pair.
                        // R8 overwrites the wrapper argument register with the return value.
                        List<BuilderInstruction> ins = code.getInstructions();
                        for (int i = 0; i + 1 < ins.size(); i++) {
                            if (ins.get(i).getOpcode() != Opcode.INVOKE_STATIC_RANGE) continue;
                            RegisterRangeInstruction invoke = (RegisterRangeInstruction) ins.get(i);
                            MethodReference factory = (MethodReference) ((ReferenceInstruction) invoke).getReference();
                            if (!factory.getDefiningClass().equals("Lcom/yandex/navikit/NaviKitNativeFactory;")
                                    || !factory.getName().equals("createNavigationGuidance")) continue;
                            if (invoke.getRegisterCount() != 6 || factory.getParameterTypes().size() != 6
                                    || !factory.getParameterTypes().get(5).toString().equals(parameter)
                                    || !factory.getReturnType().equals("Lcom/yandex/navikit/guidance/Guidance;")
                                    || ins.get(i + 1).getOpcode() != Opcode.MOVE_RESULT_OBJECT)
                                throw new IllegalStateException("Unexpected automotive factory signature");
                            int navigation = invoke.getStartRegister() + 5;
                            int guidance = ((OneRegisterInstruction) ins.get(i + 1)).getRegisterA();
                            if (navigation == guidance) throw new IllegalStateException("Navigation was overwritten");
                            code.addInstruction(i + 2, new BuilderInstruction35c(Opcode.INVOKE_STATIC,
                                    2, guidance, navigation, 0, 0, 0, hook));
                            calls[0]++;
                        }
                    }
                    return new ImmutableMethod(method.getDefiningClass(), method.getName(), method.getParameters(),
                            method.getReturnType(), method.getAccessFlags(), method.getAnnotations(),
                            method.getHiddenApiRestrictions(), code);
                };
            }
        });
        // Materialize once: lazy rewriters may otherwise invoke the transformation repeatedly.
        ImmutableDexFile output = ImmutableDexFile.of(rewriter.getDexFileRewriter().rewrite(input));
        if (matches[0] != 1 || calls[0] != 1) throw new IllegalStateException("Unexpected hook shape: " + matches[0] + "/" + calls[0]);
        if (kind.equals("guidance")) {
            // Relocate the patched class so a full source dex cannot overflow its method table.
            List<ClassDef> kept = new ArrayList<>(), moved = new ArrayList<>();
            for (ClassDef value : output.getClasses()) (value.getType().equals(owner) ? moved : kept).add(value);
            if (moved.size() != 1) throw new IllegalStateException("Relocation mismatch");
            DexPool.writeTo(args[1], new ImmutableDexFile(input.getOpcodes(), kept));
            DexPool.writeTo(args[3], new ImmutableDexFile(input.getOpcodes(), moved));
        } else DexPool.writeTo(args[1], output);
        System.out.println(kind + ": one method, one hook; classes=" + output.getClasses().size());
    }
}
