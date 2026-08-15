package com.p1nero.cobblemonnpcarcquestcompat;

import com.mojang.logging.LogUtils;
import com.p1nero.cobblemonnpcarcquestcompat.bridge.ArcQuestServerNetworkCompat;
import com.p1nero.cobblemonnpcarcquestcompat.client.CompatClientNetwork;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Cobblemon NPC dialogue compatibility layer.
 *
 * <p>The actual bridge is installed by the mixins listed in the mod metadata.
 * Keeping this entry point deliberately small is important: Cobblemon dialogue
 * data can be loaded by data packs long after mod construction.</p>
 */
@Mod(CobblemonNpcArcQuestCompatMod.MOD_ID)
public final class CobblemonNpcArcQuestCompatMod {
    public static final String MOD_ID = "cobblemonnpcarcquestcompat";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CobblemonNpcArcQuestCompatMod(IEventBus modEventBus) {
        if (FMLEnvironment.dist == Dist.CLIENT) {
            modEventBus.addListener(CompatClientNetwork::register);
        } else {
            modEventBus.addListener(ArcQuestServerNetworkCompat::register);
        }
        LOGGER.info("Cobblemon NPC dialogue compatibility with Arc Quest enabled");
    }
}
