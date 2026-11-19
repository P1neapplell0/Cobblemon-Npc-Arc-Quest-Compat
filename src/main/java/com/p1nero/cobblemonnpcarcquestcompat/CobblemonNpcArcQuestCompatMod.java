package com.p1nero.cobblemonnpcarcquestcompat;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;

import java.util.UUID;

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

    public static String bridgeDialogueId(UUID cobblemonDialogueId) {
        return MOD_ID + ":bridge/" + cobblemonDialogueId;
    }

    public CobblemonNpcArcQuestCompatMod() {
        LOGGER.info("Cobblemon NPC dialogue compatibility with Arc Quest enabled");
    }
}
