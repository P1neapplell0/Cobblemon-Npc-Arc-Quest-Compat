package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import org.arcadia.arc_quest.dialogue.api.DialogueNode;
import org.arcadia.arc_quest.dialogue.runtime.DialogueSession;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(DialogueSession.class)
public interface DialogueSessionAccessors {
    @Invoker("setCurrentNode")
    void invokeSetCurrentNode(DialogueNode node);
}
