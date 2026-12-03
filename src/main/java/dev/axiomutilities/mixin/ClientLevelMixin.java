package dev.axiomutilities.mixin;

import dev.axiomutilities.TickSpreadTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Captures the block changes the server verifies on the client. Both
 * {@code ClientPacketListener.handleBlockUpdate} (single block updates, e.g. spreading water) and
 * the per-section update lambda end up in
 * {@link ClientLevel#setServerVerifiedBlockState(BlockPos, BlockState, int)}, which applies the
 * server state to the level only when the position was not predicted locally. Axiom applies its
 * own modifications as whole chunk packets and therefore never passes through this method, so the
 * injections below see exactly the server-driven changes (fluid spread, falling sand, ...).
 *
 * <ul>
 *   <li>HEAD - remembers the current state of the position before it is overwritten.</li>
 *   <li>TAIL - only if the state really changed, forwards it to {@link TickSpreadTracker} so the
 *       original state can be written into the undo buffer of the active history entry.</li>
 * </ul>
 */
// The vanilla class is remapped at runtime: on the obfuscated versions (1.20.1-1.21.11) the
// mixin must be remapped by Loom (default `remap = true`, generates the refmap), while the
// unobfuscated 26.x builds must not remap anything.
//? if >=26.1
@Mixin(value = ClientLevel.class, remap = false)
//? else
//@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
    //? if >=26.1
    @Inject(method = "setServerVerifiedBlockState", at = @At("HEAD"), remap = false)
    //? else
    //@Inject(method = "setServerVerifiedBlockState", at = @At("HEAD"))
    private void axiomutilities$captureOldState(BlockPos pos, BlockState state, int flags, CallbackInfo ci) {
        if (TickSpreadTracker.hasActiveSession()) {
            TickSpreadTracker.captureOldState(pos, ((ClientLevel) (Object) this).getBlockState(pos));
        }
    }

    //? if >=26.1
    @Inject(method = "setServerVerifiedBlockState", at = @At("TAIL"), remap = false)
    //? else
    //@Inject(method = "setServerVerifiedBlockState", at = @At("TAIL"))
    private void axiomutilities$afterServerVerified(BlockPos pos, BlockState state, int flags, CallbackInfo ci) {
        BlockState oldState = TickSpreadTracker.consumeCaptured(pos);
        if (oldState == null) {
            return;
        }
        ClientLevel level = (ClientLevel) (Object) this;
        BlockState current = level.getBlockState(pos);
        if (current != state || current == oldState) {
            // Not applied (prediction verified / outside the world) or a no-op update.
            return;
        }
        TickSpreadTracker.onServerBlockUpdate(level, pos, oldState, state);
    }
}
