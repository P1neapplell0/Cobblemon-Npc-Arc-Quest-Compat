package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import com.cobblemon.mod.common.api.dialogue.ActiveDialogue;
import com.cobblemon.mod.common.api.dialogue.DialogueManager;
import com.p1nero.cobblemonnpcarcquestcompat.bridge.CobblemonDialogueBridge;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DialogueManager.class)
public abstract class CobblemonDialogueManagerMixin {
    @Inject(method = "startDialogue(Lcom/cobblemon/mod/common/api/dialogue/ActiveDialogue;)V", at = @At("TAIL"))
    private static void cobblemonNpcArcQuestCompat$start(ActiveDialogue active, CallbackInfo ci) {
        CobblemonDialogueBridge.start(active);
    }

    @Inject(method = "stopDialogue(Lnet/minecraft/server/level/ServerPlayer;)V", at = @At("HEAD"))
    private static void cobblemonNpcArcQuestCompat$stop(ServerPlayer player, CallbackInfo ci) {
        CobblemonDialogueBridge.stopped(player);
    }
}
