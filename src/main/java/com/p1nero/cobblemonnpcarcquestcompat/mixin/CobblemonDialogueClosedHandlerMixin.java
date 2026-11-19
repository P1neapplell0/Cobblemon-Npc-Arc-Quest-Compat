package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import com.cobblemon.mod.common.client.net.dialogue.DialogueClosedHandler;
import com.cobblemon.mod.common.net.messages.client.dialogue.DialogueClosedPacket;
import com.p1nero.cobblemonnpcarcquestcompat.client.CobblemonDialogueClientState;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.Inject;

@Mixin(DialogueClosedHandler.class)
public abstract class CobblemonDialogueClosedHandlerMixin {
    @Inject(method = "handle(Lcom/cobblemon/mod/common/net/messages/client/dialogue/DialogueClosedPacket;Lnet/minecraft/client/Minecraft;)V", at = @At("HEAD"))
    private void cobblemonNpcArcQuestCompat$close(DialogueClosedPacket packet, Minecraft client, CallbackInfo ci) {
        CobblemonDialogueClientState.clear(packet.getDialogueId());
    }
}
