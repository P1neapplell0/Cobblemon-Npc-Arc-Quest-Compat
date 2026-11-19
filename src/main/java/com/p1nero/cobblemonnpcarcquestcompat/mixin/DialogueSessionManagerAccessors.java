package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.arcadia.arc_quest.dialogue.api.DialogueContext;
import org.arcadia.arc_quest.dialogue.api.DialogueTree;
import org.arcadia.arc_quest.dialogue.runtime.DialogueSession;
import org.arcadia.arc_quest.dialogue.runtime.DialogueSessionManager;
import org.arcadia.arc_quest.npc.spec.NpcInteractionPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DialogueSessionManager.class)
public interface DialogueSessionManagerAccessors {
    @Invoker("startDialogue")
    DialogueSession invokeStartDialogue(ServerPlayer player, Entity npc, DialogueTree tree,
                                        DialogueContext context, NpcInteractionPolicy policy);

    @Invoker("sendNodeToClient")
    void invokeSendNodeToClient(DialogueSession session, boolean openMode, boolean triggerNodeEntry);
}
