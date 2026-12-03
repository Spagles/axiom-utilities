package dev.axiomutilities.mixin;

import com.moulberry.axiom.RayCaster;
import dev.axiomutilities.PlacementOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every Axiom tool (cursor preview, click and drag strokes) ends up in this raycast overload. */
@Mixin(value = RayCaster.class, remap = false)
public abstract class RayCasterMixin {
    @Inject(
        //? if >=26.1
        method = "raycast(Lnet/minecraft/world/level/Level;Lorg/joml/Vector3d;Lorg/joml/Vector3d;ZZZ)Lcom/moulberry/axiom/RayCaster$RaycastResult;",
        //? else
        //method = "raycast(Lnet/minecraft/class_1937;Lorg/joml/Vector3d;Lorg/joml/Vector3d;ZZZ)Lcom/moulberry/axiom/RayCaster$RaycastResult;",
        at = @At("RETURN"),
        cancellable = true,
        remap = false
    )
    private static void axiomutilities$offsetTarget(CallbackInfoReturnable<RayCaster.RaycastResult> cir) {
        RayCaster.RaycastResult original = cir.getReturnValue();
        RayCaster.RaycastResult shifted = PlacementOptions.apply(original);
        if (shifted != original) {
            cir.setReturnValue(shifted);
        }
    }

    /**
     * Booleans of raycast(Level, Vector3d, Vector3d, Z, Z, Z), confirmed from bytecode:
     * 0 = selection (hit the clipboard selection first), 1 = fluids (clip FluidState shapes),
     * 2 = nonSolid (also hit blocks without collision via their outline shape).
     * Forces 1 and 2 on so the tool cursor lands on water and grass instead of passing through them.
     */
    @ModifyVariable(
        //? if >=26.1
        method = "raycast(Lnet/minecraft/world/level/Level;Lorg/joml/Vector3d;Lorg/joml/Vector3d;ZZZ)Lcom/moulberry/axiom/RayCaster$RaycastResult;",
        //? else
        //method = "raycast(Lnet/minecraft/class_1937;Lorg/joml/Vector3d;Lorg/joml/Vector3d;ZZZ)Lcom/moulberry/axiom/RayCaster$RaycastResult;",
        at = @At("HEAD"),
        ordinal = 1,
        argsOnly = true,
        remap = false
    )
    private static boolean axiomutilities$forceFluids(boolean includeFluids) {
        if (PlacementOptions.forceFluids() && !axiomutilities$cameraEyeInFluid()) {
            return true;
        }
        return includeFluids;
    }

    @ModifyVariable(
        //? if >=26.1
        method = "raycast(Lnet/minecraft/world/level/Level;Lorg/joml/Vector3d;Lorg/joml/Vector3d;ZZZ)Lcom/moulberry/axiom/RayCaster$RaycastResult;",
        //? else
        //method = "raycast(Lnet/minecraft/class_1937;Lorg/joml/Vector3d;Lorg/joml/Vector3d;ZZZ)Lcom/moulberry/axiom/RayCaster$RaycastResult;",
        at = @At("HEAD"),
        ordinal = 2,
        argsOnly = true,
        remap = false
    )
    private static boolean axiomutilities$forceNonSolid(boolean includeNonSolid) {
        return PlacementOptions.forceNonSolid() ? true : includeNonSolid;
    }

    /**
     * Axiom's Tool.raycastBlock only enables fluid hits while the camera eye is outside water and lava
     * (otherwise the ray would immediately hit the fluid surrounding the camera). Mirror that guard,
     * so forcing fluids keeps the tools usable while swimming.
     */
    private static boolean axiomutilities$cameraEyeInFluid() {
        try {
            Entity camera = Minecraft.getInstance().getCameraEntity();
            return camera != null
                && (camera.isEyeInFluid(FluidTags.WATER) || camera.isEyeInFluid(FluidTags.LAVA));
        } catch (RuntimeException e) {
            return false;
        }
    }
}
