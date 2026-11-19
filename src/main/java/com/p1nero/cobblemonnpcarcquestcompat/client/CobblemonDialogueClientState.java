package com.p1nero.cobblemonnpcarcquestcompat.client;

import com.cobblemon.mod.common.net.messages.client.dialogue.DialogueOpenedPacket;
import com.cobblemon.mod.common.net.messages.client.dialogue.dto.DialogueInputDTO;
import com.bedrockk.molang.runtime.MoLangRuntime;
import com.bedrockk.molang.runtime.MoParams;
import com.cobblemon.mod.common.api.molang.ExpressionLike;
import com.cobblemon.mod.common.api.molang.MoLangFunctions;
import com.cobblemon.mod.common.client.gui.dialogue.DialogueScreen;
import com.cobblemon.mod.common.util.MoLangExtensionsKt;
import com.p1nero.cobblemonnpcarcquestcompat.CobblemonNpcArcQuestCompatMod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/** Client-side copy of the input token from Cobblemon's suppressed packet. */
public final class CobblemonDialogueClientState {
    private static final Logger LOGGER = LoggerFactory.getLogger("CobblemonNpcArcQuestCompat");
    private static UUID dialogueId;
    private static UUID textInputId;

    private CobblemonDialogueClientState() {
    }

    public static void capture(DialogueOpenedPacket packet) {
        dialogueId = packet.getDialogueDTO().getDialogueId();
        DialogueInputDTO input = packet.getDialogueDTO().getDialogueInput();
        if (input != null && input.getInputType() == DialogueInputDTO.InputType.TEXT) {
            textInputId = input.getInputId();
        } else {
            textInputId = null;
        }
    }

    /** Runs Cobblemon page client-actions without opening Cobblemon's screen. */
    public static void runClientActions(DialogueOpenedPacket packet) {
        var actions = packet.getDialogueDTO().getCurrentPageDTO().getClientActions();
        if (actions == null || actions.isEmpty()) return;

        try {
            DialogueScreen screen = new DialogueScreen(packet.getDialogueDTO());
            MoLangRuntime runtime = screen.getRuntime();
            registerDialogueFunctions(screen, runtime);
            for (String action : actions) {
                if (action == null || action.isBlank()) continue;
                try {
                    ExpressionLike expression = MoLangExtensionsKt.asExpressionLike(action);
                    expression.resolve(runtime, Collections.emptyMap());
                } catch (Throwable error) {
                    LOGGER.warn("Cobblemon dialogue client action failed: {}", action, error);
                }
            }
        } catch (Throwable error) {
            LOGGER.warn("Could not initialize Cobblemon dialogue client-action runtime", error);
        }
    }

    @SuppressWarnings("unchecked")
    private static void registerDialogueFunctions(DialogueScreen screen, MoLangRuntime runtime) throws Exception {
        // dialogueMoLangFunctions is a private Kotlin companion property. Its
        // compiler-generated accessor is public, but its Function1 type is not
        // needed here, so reflection avoids a Kotlin stdlib compile dependency.
        Method accessor = DialogueScreen.class.getDeclaredMethod("access$getDialogueMoLangFunctions$cp");
        accessor.setAccessible(true);
        Iterable<?> functions = (Iterable<?>) accessor.invoke(null);
        HashMap<String, Function<MoParams, Object>> resolved = new HashMap<>();
        for (Object function : functions) {
            Method invoke = function.getClass().getMethod("invoke", Object.class);
            invoke.setAccessible(true);
            Object value = invoke.invoke(function, screen);
            if (!(value instanceof Map<?, ?> map)) continue;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                if (entry.getKey() instanceof String key && entry.getValue() instanceof Function<?, ?> fn) {
                    resolved.put(key, (Function<MoParams, Object>) fn);
                }
            }
        }
        MoLangFunctions.INSTANCE.addFunctions(runtime.getEnvironment().query, resolved);
    }

    public static void clear(UUID closedDialogueId) {
        if (closedDialogueId != null && closedDialogueId.equals(dialogueId)) {
            dialogueId = null;
            textInputId = null;
        }
    }

    public static UUID textInputId(String arcDialogueId) {
        if (dialogueId == null || !CobblemonNpcArcQuestCompatMod.bridgeDialogueId(dialogueId).equals(arcDialogueId)) {
            return null;
        }
        return textInputId;
    }
}
