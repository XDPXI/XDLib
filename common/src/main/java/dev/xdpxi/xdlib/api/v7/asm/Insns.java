package dev.xdpxi.xdlib.api.v7.asm;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.function.Predicate;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Small helpers for finding and inserting bytecode with the ASM tree API. */
public final class Insns {
  private Insns() {}

  /** Returns the first method with this name. Throws if none exists. */
  public static MethodNode method(ClassNode node, String name) {
    return node.methods.stream()
        .filter(m -> name.equals(m.name))
        .findFirst()
        .orElseThrow(() -> new NoSuchElementException("No method " + name + " in " + node.name));
  }

  /** Returns the first instruction in the method that matches. Throws if none matches. */
  public static AbstractInsnNode find(MethodNode method, Predicate<AbstractInsnNode> filter) {
    for (AbstractInsnNode insn : method.instructions) {
      if (filter.test(insn)) {
        return insn;
      }
    }
    throw new NoSuchElementException("No matching instruction in " + method.name);
  }

  /** Finds the first load or store of a local variable slot. */
  public static AbstractInsnNode findVar(MethodNode method, int slot) {
    return find(method, i -> i instanceof VarInsnNode && ((VarInsnNode) i).var == slot);
  }

  /** Finds the first store ({@code ASTORE}) of a local variable slot. */
  public static AbstractInsnNode findAStore(MethodNode method, int slot) {
    return find(
        method,
        i ->
            i instanceof VarInsnNode
                && i.getOpcode() == Opcodes.ASTORE
                && ((VarInsnNode) i).var == slot);
  }

  /** Finds the first call to {@code owner.name}, whatever the descriptor. */
  public static MethodInsnNode findCall(MethodNode method, String owner, String name) {
    return (MethodInsnNode)
        find(
            method,
            i ->
                i instanceof MethodInsnNode
                    && owner.equals(((MethodInsnNode) i).owner)
                    && name.equals(((MethodInsnNode) i).name));
  }

  /** Returns every {@code RETURN} (void return) instruction in the method. */
  public static List<AbstractInsnNode> returns(MethodNode method) {
    List<AbstractInsnNode> result = new ArrayList<>();
    for (AbstractInsnNode insn : method.instructions) {
      if (insn.getOpcode() == Opcodes.RETURN) {
        result.add(insn);
      }
    }
    return result;
  }

  /**
   * Builds a call to a static method. The given local variable slots are pushed as arguments
   * ({@code ALOAD}), in order, before the call.
   */
  public static InsnList callStatic(
      String owner, String name, String descriptor, int... objectSlots) {
    InsnList list = new InsnList();
    for (int slot : objectSlots) {
      list.add(new VarInsnNode(Opcodes.ALOAD, slot));
    }
    list.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, name, descriptor, false));
    return list;
  }

  /**
   * Same as {@link #callStatic(String, String, String, int...)}, using a {@link Type} method
   * descriptor.
   */
  public static InsnList callStatic(
      String owner, String name, Type methodType, int... objectSlots) {
    return callStatic(owner, name, methodType.getDescriptor(), objectSlots);
  }

  /** Inserts the list at the start of the method. */
  public static void insertAtStart(MethodNode method, InsnList list) {
    method.instructions.insert(list);
  }

  /** Inserts a copy of the list before every {@code RETURN} in the method. */
  public static void insertBeforeReturns(
      MethodNode method, java.util.function.Supplier<InsnList> list) {
    for (AbstractInsnNode ret : returns(method)) {
      method.instructions.insertBefore(ret, list.get());
    }
  }
}
