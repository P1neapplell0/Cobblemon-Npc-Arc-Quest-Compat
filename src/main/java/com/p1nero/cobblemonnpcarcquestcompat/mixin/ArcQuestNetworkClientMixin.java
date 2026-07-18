package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import com.p1nero.cobblemonnpcarcquestcompat.client.CompatClientNetwork;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.arcadia.arc_quest.quest.network.ArcQuestNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ArcQuestNetwork.class)
public abstract class ArcQuestNetworkClientMixin {
    @Inject(method = "register", at = @At("HEAD"))
    private static void cobblemonNpcArcQuestCompat$clientRegister(RegisterPayloadHandlersEvent event, CallbackInfo ci) {
        CompatClientNetwork.register(event);
    }
}
