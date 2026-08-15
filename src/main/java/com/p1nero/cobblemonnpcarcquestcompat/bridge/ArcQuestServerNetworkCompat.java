package com.p1nero.cobblemonnpcarcquestcompat.bridge;

import com.p1nero.cobblemonnpcarcquestcompat.CobblemonNpcArcQuestCompatMod;
import com.p1nero.cobblemonnpcarcquestcompat.network.CompatDialoguePacket;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Registers this compatibility mod's payload codec on a dedicated server.
 * Arc Quest owns and registers its own payload namespace.
 */
public final class ArcQuestServerNetworkCompat {
    private ArcQuestServerNetworkCompat() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar compat = event.registrar(CobblemonNpcArcQuestCompatMod.MOD_ID).versioned("1");
        compat.playToClient(CompatDialoguePacket.TYPE, CompatDialoguePacket.STREAM_CODEC, (packet, context) -> {
        });
    }
}
