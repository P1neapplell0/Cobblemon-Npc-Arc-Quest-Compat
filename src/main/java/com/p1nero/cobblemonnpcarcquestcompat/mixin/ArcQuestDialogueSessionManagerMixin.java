package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import com.p1nero.cobblemonnpcarcquestcompat.bridge.CobblemonDialogueBridge;
import net.minecraft.server.level.ServerPlayer;
import org.arcadia.arc_quest.dialogue.runtime.DialogueSession;
import org.arcadia.arc_quest.dialogue.runtime.DialogueSessionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DialogueSessionManager.class)
public abstract class ArcQuestDialogueSessionManagerMixin {
    @Inject(method = "sendNodeToClient", at = @At("HEAD"), cancellable = true)
    private void cobblemonNpcArcQuestCompat$skipHoldingNode(DialogueSession session, boolean openMode,
                                                          boolean triggerNodeEntry, CallbackInfo ci) {
        // Wait for Cobblemon to produce the actual next page instead of displaying a placeholder.
        if (CobblemonDialogueBridge.isHoldingNode(session)) ci.cancel();
    }

    // The packet-facing overload validates session ID, revision and epoch before calling this one.
    @Inject(method = "handleAutoAdvance(Lnet/minecraft/server/level/ServerPlayer;)V",
            at = @At("HEAD"), cancellable = true)
    private void cobblemonNpcArcQuestCompat$auto(ServerPlayer player, CallbackInfo ci) {
        DialogueSession session = ((DialogueSessionManager) (Object) this).getSession(player);
        if (CobblemonDialogueBridge.handleAutoAdvance(session)) ci.cancel();
    }

    @Inject(method = "endDialogue(Lnet/minecraft/server/level/ServerPlayer;Lorg/arcadia/arc_quest/dialogue/runtime/DialogueSession;)V",
            at = @At("HEAD"))
    private void cobblemonNpcArcQuestCompat$end(ServerPlayer player, DialogueSession session, CallbackInfo ci) {
        CobblemonDialogueBridge.arcSessionEnding(player, session);
    }

    @Inject(method = "onPlayerLogout", at = @At("HEAD"))
    private void cobblemonNpcArcQuestCompat$logout(ServerPlayer player, CallbackInfo ci) {
        CobblemonDialogueBridge.logout(player);
    }
}
