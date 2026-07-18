package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import com.cobblemon.mod.common.api.dialogue.ActiveDialogue;
import com.cobblemon.mod.common.api.dialogue.DialoguePage;
import com.p1nero.cobblemonnpcarcquestcompat.bridge.CobblemonDialogueBridge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ActiveDialogue.class)
public abstract class CobblemonActiveDialogueMixin {
    @Inject(method = "setPage(Lcom/cobblemon/mod/common/api/dialogue/DialoguePage;)V", at = @At("TAIL"))
    private void cobblemonNpcArcQuestCompat$page(DialoguePage page, CallbackInfo ci) {
        ActiveDialogue active = (ActiveDialogue) (Object) this;
        if (active.getInitialized() && !active.getCompletion().isDone()) {
            CobblemonDialogueBridge.pageChanged(active);
        }
    }
}
