package dev.axiomutilities.mixin;

import com.moulberry.axiom.world_modification.BlockOrBiomeBuffer;
import com.moulberry.axiom.world_modification.Dispatcher;
import com.moulberry.axiom.world_modification.HistoryEntry;
import dev.axiomutilities.BlockUpdateOptions;
import dev.axiomutilities.TickSpreadTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks Axiom's {@link Dispatcher}: every change made by brushes and operations passes through
 * {@code push}, so it is the single place where automatic block updates can be applied.
 * <ul>
 *   <li>push HEAD - the pushed blocks are only in {@code entry.forwards()} while the world still
 *       holds the old states: the cascading {@code updateShape} runs here and writes its results
 *       into the same forwards/backwards buffers, which keeps everything undoable with Ctrl+Z.</li>
 *   <li>push TAIL - the optional server tick request is enqueued and spread tracking starts.</li>
 *   <li>tick TAIL - flushes deferred {@code AxiomServerboundTickBlocks} packets once the dispatch
 *       queue is empty, and runs the tracking session housekeeping.</li>
 *   <li>undo HEAD/TAIL - stops spread tracking for the undone entry and settles the boundary of
 *       the reverted zone, so the spread is fully reverted with Ctrl+Z.</li>
 * </ul>
 */
@Mixin(value = Dispatcher.class, remap = false)
public abstract class DispatcherMixin {
    @Inject(method = "push", at = @At("HEAD"), remap = false)
    private static void axiomutilities$beforePush(HistoryEntry<BlockOrBiomeBuffer> entry, CallbackInfo ci) {
        BlockUpdateOptions.onPushHead(entry);
    }

    @Inject(method = "push", at = @At("TAIL"), remap = false)
    private static void axiomutilities$afterPush(HistoryEntry<BlockOrBiomeBuffer> entry, CallbackInfo ci) {
        BlockUpdateOptions.onPushTail(entry);
    }

    @Inject(method = "tick", at = @At("TAIL"), remap = false)
    private static void axiomutilities$onTick(CallbackInfo ci) {
        TickSpreadTracker.onClientTick();
    }

    @Inject(method = "undo", at = @At("HEAD"), remap = false)
    private static void axiomutilities$beforeUndo(CallbackInfo ci) {
        TickSpreadTracker.onUndoStart();
    }

    @Inject(method = "undo", at = @At("TAIL"), remap = false)
    private static void axiomutilities$afterUndo(CallbackInfo ci) {
        TickSpreadTracker.onUndoEnd();
    }
}
