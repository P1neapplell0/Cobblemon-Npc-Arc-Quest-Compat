package com.p1nero.cobblemonnpcarcquestcompat.client;

import com.p1nero.cobblemonnpcarcquestcompat.CobblemonNpcArcQuestCompatMod;
import com.p1nero.cobblemonnpcarcquestcompat.network.CompatDialoguePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.arcadia.arc_quest.client.hud.dialogue.DialogueScreen;

/** Client registration/handler for the server-safe Arc Quest payload. */
public final class CompatClientNetwork {
    private CompatClientNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(CobblemonNpcArcQuestCompatMod.MOD_ID).versioned("1");
        registrar.playToClient(CompatDialoguePacket.TYPE, CompatDialoguePacket.STREAM_CODEC,
                CompatClientNetwork::handle);
    }

    private static void handle(CompatDialoguePacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (packet.close()) {
                CobblemonDialogueClientState.clear();
                if (minecraft.screen instanceof DialogueScreen) minecraft.setScreen(null);
                return;
            }
            Component[] choices = packet.choices() == null ? new Component[0] : packet.choices();
            minecraft.setScreen(new DialogueScreen(packet.dialogueId(), packet.speaker(), packet.text(),
                    choices, packet.terminal(), packet.autoNext(), packet.delayMs(), packet.entityId()));
        });
    }
}
