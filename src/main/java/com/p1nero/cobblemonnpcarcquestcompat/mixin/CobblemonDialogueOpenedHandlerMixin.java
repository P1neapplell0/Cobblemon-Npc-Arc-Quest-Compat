package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import com.cobblemon.mod.common.client.net.dialogue.DialogueOpenedHandler;
import com.cobblemon.mod.common.net.messages.client.dialogue.DialogueOpenedPacket;
import com.p1nero.cobblemonnpcarcquestcompat.client.CobblemonDialogueClientState;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevents Cobblemon's original screen from competing with Arc Quest. */
@Mixin(DialogueOpenedHandler.class)
public abstract class CobblemonDialogueOpenedHandlerMixin {
    @Inject(method = "handle(Lcom/cobblemon/mod/common/net/messages/client/dialogue/DialogueOpenedPacket;Lnet/minecraft/client/Minecraft;)V", at = @At("HEAD"), cancellable = true)
    private void cobblemonNpcArcQuestCompat$open(DialogueOpenedPacket packet, Minecraft client, CallbackInfo ci) {
        CobblemonDialogueClientState.capture(packet);
        CobblemonDialogueClientState.runClientActions(packet);
        ci.cancel();
    }
}
