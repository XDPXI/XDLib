package dev.xdpxi.xdlib.api.v7.asm;

import java.lang.instrument.ClassFileTransformer;
import java.security.ProtectionDomain;
import java.util.Objects;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/**
 * {@link ClassFileTransformer} that patches exactly one class with the ASM tree API. It handles the
 * class name check, reading, frame computation and writing. Subclasses only implement {@link
 * #patch(ClassNode)}.
 *
 * <p>By default a failure inside {@link #patch(ClassNode)} propagates, so a broken patch is not
 * hidden. Use {@link #AsmClassTransformer(String, boolean)} with {@code failSoft = true} to leave
 * the class unchanged and print the error instead.
 */
public abstract class AsmClassTransformer implements ClassFileTransformer {
  private final String targetInternalName;
  private final boolean failSoft;

  /**
   * @param targetClass the class to patch, in internal ({@code a/b/C}) or dotted ({@code a.b.C})
   *     form
   */
  protected AsmClassTransformer(String targetClass) {
    this(targetClass, false);
  }

  /**
   * @param targetClass the class to patch, in internal ({@code a/b/C}) or dotted ({@code a.b.C})
   *     form
   * @param failSoft when true, an exception in {@link #patch(ClassNode)} leaves the class unchanged
   */
  protected AsmClassTransformer(String targetClass, boolean failSoft) {
    this.targetInternalName = Objects.requireNonNull(targetClass, "targetClass").replace('.', '/');
    this.failSoft = failSoft;
  }

  /** Internal name (slashes) of the class this transformer patches. */
  public final String getTargetInternalName() {
    return targetInternalName;
  }

  /** Modify the class in place. */
  protected abstract void patch(ClassNode node);

  @Override
  public final byte[] transform(
      ClassLoader loader,
      String className,
      Class<?> classBeingRedefined,
      ProtectionDomain protectionDomain,
      byte[] classfileBuffer) {
    if (!targetInternalName.equals(className)) {
      return null;
    }
    try {
      ClassNode node = new ClassNode(Opcodes.ASM9);
      new ClassReader(classfileBuffer)
          .accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
      patch(node);
      ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS);
      node.accept(writer);
      return writer.toByteArray();
    } catch (Throwable t) {
      if (failSoft) {
        t.printStackTrace();
        return null;
      }
      throw t;
    }
  }
}
