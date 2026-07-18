package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import com.p1nero.cobblemonnpcarcquestcompat.bridge.ArcQuestServerNetworkCompat;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.arcadia.arc_quest.quest.network.ArcQuestNetwork;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.neoforged.fml.loading.FMLEnvironment;

@Mixin(ArcQuestNetwork.class)
public abstract class ArcQuestNetworkMixin {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void cobblemonNpcArcQuestCompat$serverRegister(RegisterPayloadHandlersEvent event, CallbackInfo ci) {
        if (FMLEnvironment.dist.isDedicatedServer()) {
            ArcQuestServerNetworkCompat.register(event);
            ci.cancel();
        }
    }

    @Inject(method = "sendTranscriptSnapshotPacket", at = @At("HEAD"), cancellable = true)
    private static void cobblemonNpcArcQuestCompat$skipTranscriptSnapshot(CallbackInfo ci) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isDedicatedServer()) ci.cancel();
    }
}
