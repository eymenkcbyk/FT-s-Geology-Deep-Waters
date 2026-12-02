package com.jeladastudios.ftsdeepwaters.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Turns every read of the world's bottom in {@link LandFloorMixin}'s classes into {@code DeepWorld.landFloor}. */
public final class LandFloorPlugin implements IMixinConfigPlugin {
    private static final String WORLD = "com/jeladastudios/ftsdeepwaters/world/DeepWorld";

    @Override
    public void postApply(String targetClassName, ClassNode target, String mixinClassName, IMixinInfo mixin) {
        if (!mixinClassName.endsWith(".LandFloorMixin")) return;
        for (MethodNode method : target.methods) {
            for (AbstractInsnNode insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && call.desc.equals("()I")
                        && (call.name.equals("getMinBuildHeight") || call.name.equals("m_141937_"))
                        && (call.getOpcode() == Opcodes.INVOKEINTERFACE || call.getOpcode() == Opcodes.INVOKEVIRTUAL)) {
                    call.setOpcode(Opcodes.INVOKESTATIC);
                    call.owner = WORLD;
                    call.name = "landFloor";
                    call.desc = "(Lnet/minecraft/world/level/LevelHeightAccessor;)I";
                    call.itf = false;
                }
            }
        }
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode target, String mixinClassName, IMixinInfo mixin) {
    }
}
