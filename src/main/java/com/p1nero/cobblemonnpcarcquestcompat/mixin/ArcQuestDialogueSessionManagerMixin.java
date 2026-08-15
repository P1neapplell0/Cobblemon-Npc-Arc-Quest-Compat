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
    @Inject(method = "sendNodeToClient(Lorg/arcadia/arc_quest/dialogue/runtime/DialogueSession;Z)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cobblemonNpcArcQuestCompat$sendNodeLegacy(DialogueSession session, boolean openMode, CallbackInfo ci) {
        cancelDedicatedNodeSend(session, openMode, ci);
    }

    @Inject(method = "sendNodeToClient(Lorg/arcadia/arc_quest/dialogue/runtime/DialogueSession;ZZ)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void cobblemonNpcArcQuestCompat$sendNodeWithTranscript(DialogueSession session, boolean openMode,
                                                                    boolean includeTranscript, CallbackInfo ci) {
        cancelDedicatedNodeSend(session, openMode, ci);
    }

    private void cancelDedicatedNodeSend(DialogueSession session, boolean openMode, CallbackInfo ci) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isDedicatedServer()) {
            CobblemonDialogueBridge.sendNodeToClient(session, openMode);
            ci.cancel();
        }
    }

    @Inject(method = "sendClose", at = @At("HEAD"), cancellable = true)
    private void cobblemonNpcArcQuestCompat$sendClose(ServerPlayer player, CallbackInfo ci) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isDedicatedServer()) {
            CobblemonDialogueBridge.sendClose(player);
            ci.cancel();
        }
    }

    @Inject(method = "handleAutoAdvance", at = @At("HEAD"), cancellable = true)
    private void cobblemonNpcArcQuestCompat$auto(ServerPlayer player, CallbackInfo ci) {
        if (CobblemonDialogueBridge.handleAutoAdvance(player)) ci.cancel();
    }

    @Inject(method = "endDialogue", at = @At("HEAD"))
    private void cobblemonNpcArcQuestCompat$end(ServerPlayer player, CallbackInfo ci) {
        DialogueSession session = ((DialogueSessionManager) (Object) this).getSession(player);
        CobblemonDialogueBridge.arcSessionEnding(player, session);
    }

    @Inject(method = "onPlayerLogout", at = @At("HEAD"))
    private void cobblemonNpcArcQuestCompat$logout(ServerPlayer player, CallbackInfo ci) {
        CobblemonDialogueBridge.logout(player);
    }
}
