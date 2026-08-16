package com.p1nero.cobblemonnpcarcquestcompat.bridge;

import com.cobblemon.mod.common.api.dialogue.ActiveDialogue;
import com.cobblemon.mod.common.api.dialogue.Dialogue;
import com.cobblemon.mod.common.api.dialogue.DialoguePage;
import com.cobblemon.mod.common.api.dialogue.DialogueSpeaker;
import com.cobblemon.mod.common.api.dialogue.DialogueText;
import com.cobblemon.mod.common.api.dialogue.input.DialogueAutoContinueInput;
import com.cobblemon.mod.common.api.dialogue.input.DialogueInput;
import com.cobblemon.mod.common.api.dialogue.input.DialogueOption;
import com.cobblemon.mod.common.api.dialogue.input.DialogueOptionSetInput;
import com.cobblemon.mod.common.api.dialogue.input.DialogueTextInput;
import com.cobblemon.mod.common.api.dialogue.input.ActiveInput;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.arcadia.arc_quest.dialogue.api.DialogueAction;
import org.arcadia.arc_quest.dialogue.api.DialogueChoice;
import org.arcadia.arc_quest.dialogue.api.DialogueCondition;
import org.arcadia.arc_quest.dialogue.api.DialogueContext;
import org.arcadia.arc_quest.dialogue.api.DialogueNode;
import org.arcadia.arc_quest.dialogue.api.DialogueTextContext;
import org.arcadia.arc_quest.dialogue.api.DialogueTree;
import org.arcadia.arc_quest.dialogue.api.RegisteredConditions;
import org.arcadia.arc_quest.dialogue.runtime.DialogueSession;
import org.arcadia.arc_quest.dialogue.runtime.DialogueSessionManager;
import org.arcadia.arc_quest.npc.spec.NpcInteractionPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.p1nero.cobblemonnpcarcquestcompat.mixin.DialogueSessionAccessors;
import com.p1nero.cobblemonnpcarcquestcompat.mixin.DialogueSessionManagerAccessors;
import com.p1nero.cobblemonnpcarcquestcompat.network.CompatDialoguePacket;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.lang.reflect.Method;

/**
 * Adapts the live Cobblemon dialogue state machine to an Arc Quest dialogue
 * session. The Cobblemon object remains authoritative; Arc Quest only renders
 * the current page and sends the player's input back to Cobblemon.
 */
public final class CobblemonDialogueBridge {
    private static final Logger LOGGER = LoggerFactory.getLogger("CobblemonNpcArcQuestCompat");
    private static final String HOLDING_NODE = "__cobblemon_holding";

    private static final Map<UUID, BridgeSession> SESSIONS = new ConcurrentHashMap<>();
    private static final Set<UUID> REPLACING_ARC_SESSION = ConcurrentHashMap.newKeySet();
    private static final Set<UUID> STOPPING_FROM_COBBLEMON = ConcurrentHashMap.newKeySet();

    private CobblemonDialogueBridge() {
    }

    public static void start(ActiveDialogue active) {
        if (active == null || active.getPlayerEntity() == null || active.getCompletion().isDone()) return;
        ServerPlayer player = active.getPlayerEntity();
        if (player.level().isClientSide()) return;

        BridgeSession old = SESSIONS.remove(player.getUUID());
        if (old != null) old.dispose();

        try {
            BridgeSession state = new BridgeSession(active);
            SESSIONS.put(player.getUUID(), state);
            REPLACING_ARC_SESSION.add(player.getUUID());
            try {
                state.arcSession = arcQuestManager()
                        .invokeStartDialogue(player, active.getNpc(), state.tree,
                                new DialogueContext()
                                        .put("playerName", player.getName().getString())
                                        .put("npcName", active.getNpc() == null ? "" : active.getNpc().getDisplayName().getString()),
                                NpcInteractionPolicy.PARALLEL_PRIVATE);
            } finally {
                REPLACING_ARC_SESSION.remove(player.getUUID());
            }
            if (state.arcSession == null) {
                SESSIONS.remove(player.getUUID(), state);
                state.dispose();
                LOGGER.warn("Arc Quest could not start a bridge session for {}", player.getGameProfile().getName());
            }
        } catch (Throwable error) {
            BridgeSession state = SESSIONS.remove(player.getUUID());
            if (state != null) state.dispose();
            LOGGER.error("Failed to bridge Cobblemon dialogue for {}", player.getGameProfile().getName(), error);
        }
    }

    /** Called after Cobblemon changes its current page. */
    public static void pageChanged(ActiveDialogue active) {
        if (active == null || active.getPlayerEntity() == null || active.getCompletion().isDone()) return;
        BridgeSession state = SESSIONS.get(active.getPlayerEntity().getUUID());
        if (state == null || state.active != active) return;
        DialogueSession session = state.arcSession;
        if (session == null || session.isEnded()) {
            start(active);
            return;
        }

        String nodeId = state.nodeFor(active.getCurrentPage());
        if (nodeId == null) {
            // A script may replace or append pages at runtime. Rebuilding the
            // tree is the only correct fallback for an immutable Arc Quest tree.
            start(active);
            return;
        }

        try {
            DialogueNode node = state.tree.getNode(nodeId);
            if (node == null) {
                start(active);
                return;
            }
            ((DialogueSessionAccessors) (Object) session).invokeSetCurrentNode(node);
            if (net.neoforged.fml.loading.FMLEnvironment.dist.isDedicatedServer()) {
                sendNodeToClient(session, false);
            } else {
                sendNodeThroughArcQuest(session, false);
            }
        } catch (Throwable error) {
            LOGGER.error("Failed to update Arc Quest dialogue page for {}", active.getPlayerEntity().getGameProfile().getName(), error);
            start(active);
        }
    }

    /** Called before Cobblemon removes its active dialogue. */
    public static void stopped(ServerPlayer player) {
        if (player == null) return;
        BridgeSession state = SESSIONS.remove(player.getUUID());
        if (state == null) return;

        state.dispose();
        STOPPING_FROM_COBBLEMON.add(player.getUUID());
        try {
            DialogueSessionManager.INSTANCE.endDialogue(player);
            if (net.neoforged.fml.loading.FMLEnvironment.dist.isDedicatedServer()) {
                sendClose(player);
            } else {
                arcQuestManager().invokeSendClose(player);
            }
        } finally {
            STOPPING_FROM_COBBLEMON.remove(player.getUUID());
        }
    }

    /**
     * Arc Quest's auto-advance packet is redirected to Cobblemon's active
     * input. This covers no-input pages and timed auto-continue pages.
     */
    public static boolean handleAutoAdvance(ServerPlayer player) {
        BridgeSession state = player == null ? null : SESSIONS.get(player.getUUID());
        if (state == null || state.active.getCompletion().isDone()) return false;

        DialogueInput input = state.active.getActiveInput().getDialogueInput();
        if (input instanceof DialogueTextInput) {
            // Text is submitted through the Cobblemon packet from the client
            // EditBox. Clicking the background must not submit an empty string.
            return true;
        }
        scheduleInput(state, "");
        return true;
    }

    /**
     * Returns whether the Arc Quest session is the rendering session owned by
     * this bridge. During Arc Quest's initial send, invokeStartDialogue has not
     * returned yet, so the session is identified by the exact generated tree.
     */
    public static boolean owns(DialogueSession session) {
        if (session == null || session.getPlayer() == null) return false;
        BridgeSession state = SESSIONS.get(session.getPlayer().getUUID());
        if (state == null || state.active.getCompletion().isDone()) return false;
        return state.arcSession == session
                || (state.arcSession == null && state.tree == session.getTree());
    }

    /** Returns whether a player's established Arc Quest session belongs to this bridge. */
    public static boolean ownsPlayerSession(ServerPlayer player) {
        if (player == null) return false;
        BridgeSession state = SESSIONS.get(player.getUUID());
        return state != null && state.arcSession != null
                && !state.active.getCompletion().isDone();
    }

    /** Sends a node without loading Arc Quest's client-only S2C packet class. */
    public static void sendNodeToClient(DialogueSession session, boolean openMode) {
        if (session == null || session.getCurrentNode() == null) return;
        Component speaker = session.processDialogueText(session.getCurrentNode().speaker());
        if (speaker == null || speaker.getString().isBlank()) speaker = Component.empty();
        Component text = ensureRenderableText(session.processDialogueText(session.getCurrentNode().text()));
        List<org.arcadia.arc_quest.dialogue.api.DialogueChoice> visible = session.getVisibleChoices();
        Component[] choices = new Component[visible.size()];
        for (int i = 0; i < visible.size(); i++) choices[i] = session.processDialogueText(visible.get(i).text());
        CompatDialoguePacket packet = new CompatDialoguePacket(
                session.getTree().dialogueId(), speaker, text, choices,
                session.getCurrentNode().isTerminal(),
                !session.getCurrentNode().hasChoices() && session.getCurrentNode().autoNextId() != null,
                session.getCurrentNode().delayMs(), session.getEntityId());
        PacketDistributor.sendToPlayer(session.getPlayer(), packet);
    }

    public static void sendClose(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, CompatDialoguePacket.closePacket());
    }

    /**
     * Arc Quest 1.0 has shipped both two- and three-argument versions of this
     * private method. Resolve the available signature at runtime so the
     * compatibility mod does not fail during Mixin application or class load.
     */
    private static void sendNodeThroughArcQuest(DialogueSession session, boolean openMode) throws Exception {
        DialogueSessionManager manager = DialogueSessionManager.INSTANCE;
        Method method;
        try {
            method = DialogueSessionManager.class.getDeclaredMethod(
                    "sendNodeToClient", DialogueSession.class, boolean.class, boolean.class);
            method.setAccessible(true);
            method.invoke(manager, session, openMode, true);
        } catch (NoSuchMethodException legacy) {
            method = DialogueSessionManager.class.getDeclaredMethod(
                    "sendNodeToClient", DialogueSession.class, boolean.class);
            method.setAccessible(true);
            method.invoke(manager, session, openMode);
        }
    }

    /** Called when a LambdaAction from an Arc Quest choice is selected. */
    private static void scheduleInput(BridgeSession state, String value) {
        if (state == null) return;
        ServerPlayer player = state.active.getPlayerEntity();
        player.server.execute(() -> {
            if (SESSIONS.get(player.getUUID()) != state || state.active.getCompletion().isDone()) return;
            ActiveInput input = state.active.getActiveInput();
            UUID inputId = input.getInputId();
            input.handle(value);
            if (SESSIONS.get(player.getUUID()) == state
                    && !state.active.getCompletion().isDone()
                    && state.active.getActiveInput().getInputId().equals(inputId)) {
                // Invalid/non-selectable inputs are intentionally re-rendered
                // instead of leaving the Arc Quest screen on the holding node.
                pageChanged(state.active);
            }
        });
    }

    /** Called by the Arc Quest manager mixin before it ends a session. */
    public static void arcSessionEnding(ServerPlayer player, DialogueSession session) {
        if (player == null || session == null || REPLACING_ARC_SESSION.contains(player.getUUID())
                || STOPPING_FROM_COBBLEMON.contains(player.getUUID())) return;
        BridgeSession state = SESSIONS.get(player.getUUID());
        if (state == null || state.arcSession != session) return;

        // DialogueSessionManager removes its session after this hook. Deferring
        // the Cobblemon escape action avoids removing a replacement session
        // created by that action from inside the manager's own end method.
        player.server.execute(() -> {
            if (SESSIONS.get(player.getUUID()) != state || state.active.getCompletion().isDone()) return;
            state.active.escape();
        });
    }

    public static void logout(ServerPlayer player) {
        if (player == null) return;
        BridgeSession state = SESSIONS.remove(player.getUUID());
        if (state != null) state.dispose();
    }

    private static DialogueSessionManagerAccessors arcQuestManager() {
        return (DialogueSessionManagerAccessors) (Object) DialogueSessionManager.INSTANCE;
    }

    private static Component componentOf(DialogueText text, ActiveDialogue active) {
        if (text == null) return Component.empty();
        try {
            Component component = text.invoke(active);
            return component == null ? Component.empty() : component;
        } catch (Throwable error) {
            LOGGER.warn("Cobblemon dialogue text failed to resolve", error);
            return Component.empty();
        }
    }

    private static Component pageText(DialoguePage page, ActiveDialogue active) {
        MutableComponent result = Component.empty();
        boolean first = true;
        for (DialogueText line : page.getLines()) {
            if (!first) result.append("\n");
            result.append(componentOf(line, active));
            first = false;
        }
        return ensureRenderableText(result);
    }

    /** Arc Quest assumes every rendered dialogue body has at least one wrapped line. */
    private static Component ensureRenderableText(Component text) {
        return text == null || text.getString().isBlank() ? Component.literal(" ") : text;
    }

    private static Component pageSpeaker(DialoguePage page, ActiveDialogue active) {
        Dialogue dialogue = active.getDialogueReference();
        String speakerId = page.getSpeaker();
        if (speakerId == null || speakerId.isBlank()) return Component.empty();
        DialogueSpeaker speaker = dialogue.getSpeakers().get(speakerId);
        return speaker == null ? Component.literal(speakerId) : componentOf(speaker.getName(), active);
    }

    private static boolean optionAvailable(DialogueOption option, ActiveDialogue active) {
        try {
            return option.isVisible().invoke(active) && option.isSelectable().invoke(active);
        } catch (Throwable error) {
            LOGGER.warn("Cobblemon dialogue option predicate failed", error);
            return false;
        }
    }

    private static int delayFor(DialogueInput input) {
        if (input instanceof DialogueAutoContinueInput auto) {
            return (int) Math.max(0, Math.min(Integer.MAX_VALUE, Math.round(auto.getDelay() * 1000F)));
        }
        // Cobblemon's no-input and text-input pages wait for an explicit
        // packet. The holding auto-node is intentionally effectively infinite.
        return Integer.MAX_VALUE;
    }

    private static final class BridgeSession {
        private final ActiveDialogue active;
        private final DialogueTree tree;
        private final Map<DialoguePage, String> pageNodes = new ConcurrentHashMap<>();
        private final Set<String> conditionNames = ConcurrentHashMap.newKeySet();
        private DialogueSession arcSession;

        private BridgeSession(ActiveDialogue active) {
            this.active = active;
            this.tree = buildTree(active, pageNodes, conditionNames);
        }

        private String nodeFor(DialoguePage page) {
            return pageNodes.get(page);
        }

        private void dispose() {
            for (String condition : conditionNames) RegisteredConditions.unregister(condition);
            conditionNames.clear();
        }
    }

    private static DialogueTree buildTree(ActiveDialogue active,
                                          Map<DialoguePage, String> pageNodes,
                                          Set<String> conditionNames) {
        Dialogue dialogue = active.getDialogueReference();
        List<DialoguePage> pages = dialogue.getPages();
        if (pages.isEmpty()) {
            DialogueNode empty = DialogueNode.builder("page_0")
                    .speaker("").text(" ").autoNext(HOLDING_NODE).delay(Integer.MAX_VALUE).build();
            DialogueNode holding = DialogueNode.builder(HOLDING_NODE)
                    .speaker("").text(" ").autoNext(HOLDING_NODE).delay(Integer.MAX_VALUE).build();
            return new DialogueTree("cobblemonnpcarcquestcompat:bridge/" + active.getDialogueId(),
                    org.arcadia.arc_quest.dialogue.api.DialogueText.literal(" "), "page_0",
                    Map.of("page_0", empty, HOLDING_NODE, holding), null);
        }

        Map<String, DialogueNode> nodes = new LinkedHashMap<>();
        for (int pageIndex = 0; pageIndex < pages.size(); pageIndex++) {
            DialoguePage page = pages.get(pageIndex);
            String nodeId = "page_" + pageIndex;
            pageNodes.put(page, nodeId);

            org.arcadia.arc_quest.dialogue.api.DialogueText speaker =
                    org.arcadia.arc_quest.dialogue.api.DialogueText.of((DialogueTextContext ignored) ->
                            pageSpeaker(page, active));
            org.arcadia.arc_quest.dialogue.api.DialogueText body =
                    org.arcadia.arc_quest.dialogue.api.DialogueText.of((DialogueTextContext ignored) ->
                            pageText(page, active));

            DialogueNode.Builder builder = DialogueNode.builder(nodeId)
                    .speaker(speaker)
                    .text(body);
            DialogueInput input = page.getInput();
            if (input instanceof DialogueOptionSetInput options) {
                List<DialogueChoice> choices = new ArrayList<>();
                List<DialogueOption> allOptions = options.getOptions();
                for (int optionIndex = 0; optionIndex < allOptions.size(); optionIndex++) {
                    final DialogueOption option = allOptions.get(optionIndex);
                    final int originalIndex = optionIndex;
                    String conditionName = RegisteredConditions.autoRegister((player, npc) ->
                            optionAvailable(option, active));
                    conditionNames.add(conditionName);
                    DialogueCondition condition = new DialogueCondition.CustomCondition(conditionName);
                    org.arcadia.arc_quest.dialogue.api.DialogueText optionText =
                            org.arcadia.arc_quest.dialogue.api.DialogueText.of((DialogueTextContext ignored) ->
                                    componentOf(option.getText(), active));
                    BiConsumer<ServerPlayer, Entity> action = (player, npc) ->
                            scheduleInput(findSession(active), option.getValue());
                    choices.add(new DialogueChoice(
                            "option_" + pageIndex + "_" + originalIndex,
                            optionText,
                            HOLDING_NODE,
                            List.of(condition),
                            List.of(new DialogueAction.LambdaAction(action)),
                            true, 0, org.arcadia.arc_quest.dialogue.api.CooldownType.NONE,
                            0, 0, null, null, List.of()));
                }
                builder.choices(choices);
            } else {
                builder.autoNext(HOLDING_NODE).delay(delayFor(input));
            }
            nodes.put(nodeId, builder.build());
        }

        DialogueNode holding = DialogueNode.builder(HOLDING_NODE)
                .speaker(org.arcadia.arc_quest.dialogue.api.DialogueText.literal(""))
                .text(org.arcadia.arc_quest.dialogue.api.DialogueText.literal(" "))
                .autoNext(HOLDING_NODE)
                .delay(Integer.MAX_VALUE)
                .build();
        nodes.put(HOLDING_NODE, holding);

        return new DialogueTree("cobblemonnpcarcquestcompat:bridge/" + active.getDialogueId(),
                org.arcadia.arc_quest.dialogue.api.DialogueText.literal(" "),
                pageNodes.get(pages.get(Math.max(0, Math.min(pages.size() - 1, active.getCurrentPageIndex())))), nodes, null);
    }

    private static BridgeSession findSession(ActiveDialogue active) {
        return SESSIONS.get(active.getPlayerEntity().getUUID());
    }
}
