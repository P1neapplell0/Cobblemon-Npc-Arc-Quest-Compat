package com.p1nero.cobblemonnpcarcquestcompat.bridge;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.arcadia.arc_quest.Arc_Quest;
import com.p1nero.cobblemonnpcarcquestcompat.network.CompatDialoguePacket;
import org.arcadia.arc_quest.dialogue.network.C2SDialogueChoicePacket;
import org.arcadia.arc_quest.dialogue.network.S2CDialogueTranscriptDeltaPacket;
import org.arcadia.arc_quest.dialogue.network.S2CDialogueTranscriptSnapshotPacket;
import org.arcadia.arc_quest.guide.network.*;
import org.arcadia.arc_quest.quest.network.C2SClaimCollectionRewardPacket;
import org.arcadia.arc_quest.quest.network.C2SRequestQuestActionPacket;
import org.arcadia.arc_quest.quest.network.C2SSubmitOfferPacket;
import org.arcadia.arc_quest.quest.network.S2CDeltaProgressPacket;
import org.arcadia.arc_quest.quest.network.S2COfferSubmitResultPacket;
import org.arcadia.arc_quest.quest.network.S2CQuestActionResultPacket;
import org.arcadia.arc_quest.quest.network.S2CSyncFlagsVarsPacket;
import org.arcadia.arc_quest.quest.network.S2CSyncFullDataPacket;
import org.arcadia.arc_quest.quest.network.S2CSyncMarkersPacket;
import org.arcadia.arc_quest.quest.network.S2CSyncQuestStatePacket;
import org.arcadia.arc_quest.trade.network.C2SRequestTradePacket;
import org.arcadia.arc_quest.trade.network.C2SRequestTradeSyncPacket;
import org.arcadia.arc_quest.trade.gacha.network.C2SConfirmDrawPacket;
import org.arcadia.arc_quest.trade.gacha.network.C2SDrawGachaPacket;
import org.arcadia.arc_quest.trade.gacha.network.C2SGachaControlPacket;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Arc Quest 1.0 registers client handler method references on both sides.
 * Those references load Minecraft's Screen class on a dedicated server. The
 * server still needs the payload types, so we register the server-safe subset
 * with no-op S2C handlers here; the normal Arc Quest registration remains on
 * the client distribution.
 */
public final class ArcQuestServerNetworkCompat {
    private ArcQuestServerNetworkCompat() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar arcQuest = event.registrar(Arc_Quest.MOD_ID).versioned("1");

        // The payload types still need to be registered on the server so the
        // client can receive Arc Quest sync packets. Their handlers are
        // intentionally no-ops here; the real client handlers are registered
        // by Arc Quest on the client distribution. Arc Quest 1.0's gacha,
        // trade and native dialogue screen payload classes directly reference
        // Screen subclasses, so those payloads cannot be loaded on a dedicated
        // server. Cobblemon dialogue uses CompatDialoguePacket below instead.
        registerClient(arcQuest, S2CSyncFullDataPacket.TYPE, S2CSyncFullDataPacket.STREAM_CODEC);
        registerClient(arcQuest, S2CSyncQuestStatePacket.TYPE, S2CSyncQuestStatePacket.STREAM_CODEC);
        registerClient(arcQuest, S2CDeltaProgressPacket.TYPE, S2CDeltaProgressPacket.STREAM_CODEC);
        registerClient(arcQuest, S2CSyncFlagsVarsPacket.TYPE, S2CSyncFlagsVarsPacket.STREAM_CODEC);
        registerClient(arcQuest, S2CSyncMarkersPacket.TYPE, S2CSyncMarkersPacket.STREAM_CODEC);
        registerClient(arcQuest, S2CQuestActionResultPacket.TYPE, S2CQuestActionResultPacket.STREAM_CODEC);
        registerClient(arcQuest, S2COfferSubmitResultPacket.TYPE, S2COfferSubmitResultPacket.STREAM_CODEC);
        registerClient(arcQuest, S2CDialogueTranscriptSnapshotPacket.TYPE, S2CDialogueTranscriptSnapshotPacket.STREAM_CODEC);
        registerClient(arcQuest, S2CDialogueTranscriptDeltaPacket.TYPE, S2CDialogueTranscriptDeltaPacket.STREAM_CODEC);
        registerClient(arcQuest, S2COpenGuidePacket.TYPE, S2COpenGuidePacket.STREAM_CODEC);
        registerClient(arcQuest, S2CSyncGuideStatePacket.TYPE, S2CSyncGuideStatePacket.STREAM_CODEC);

        arcQuest.playToServer(C2SRequestQuestActionPacket.TYPE, C2SRequestQuestActionPacket.STREAM_CODEC,
                C2SRequestQuestActionPacket::handle);
        arcQuest.playToServer(C2SSubmitOfferPacket.TYPE, C2SSubmitOfferPacket.STREAM_CODEC,
                C2SSubmitOfferPacket::handle);
        arcQuest.playToServer(C2SClaimCollectionRewardPacket.TYPE, C2SClaimCollectionRewardPacket.STREAM_CODEC,
                C2SClaimCollectionRewardPacket::handle);
        arcQuest.playToServer(C2SGachaControlPacket.TYPE, C2SGachaControlPacket.STREAM_CODEC,
                C2SGachaControlPacket::handle);
        arcQuest.playToServer(C2SDrawGachaPacket.TYPE, C2SDrawGachaPacket.STREAM_CODEC,
                C2SDrawGachaPacket::handle);
        arcQuest.playToServer(C2SConfirmDrawPacket.TYPE, C2SConfirmDrawPacket.STREAM_CODEC,
                C2SConfirmDrawPacket::handle);
        arcQuest.playToServer(C2SRequestTradePacket.TYPE, C2SRequestTradePacket.STREAM_CODEC,
                C2SRequestTradePacket::handle);
        arcQuest.playToServer(C2SRequestTradeSyncPacket.TYPE, C2SRequestTradeSyncPacket.STREAM_CODEC,
                C2SRequestTradeSyncPacket::handle);
        arcQuest.playToServer(C2SDialogueChoicePacket.TYPE, C2SDialogueChoicePacket.STREAM_CODEC,
                C2SDialogueChoicePacket::handle);
        arcQuest.playToServer(C2SMarkGuideSeenPacket.TYPE, C2SMarkGuideSeenPacket.STREAM_CODEC,
                C2SMarkGuideSeenPacket::handle);

        PayloadRegistrar compat = event.registrar("cobblemonnpcarcquestcompat").versioned("1");
        compat.playToClient(CompatDialoguePacket.TYPE, CompatDialoguePacket.STREAM_CODEC, (packet, context) -> {
        });
    }

    private static <T extends CustomPacketPayload> void registerClient(
            PayloadRegistrar registrar,
            CustomPacketPayload.Type<T> type,
            StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        registrar.playToClient(type, codec, (packet, context) -> {
        });
    }
}
