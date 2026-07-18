package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Screen.class)
public abstract class ScreenAccessors {
    @Invoker("addRenderableWidget")
    public abstract <T extends GuiEventListener & Renderable & NarratableEntry> T cobblemonNpcArcQuestCompat$addRenderableWidget(T widget);

    @Invoker("setInitialFocus")
    public abstract void cobblemonNpcArcQuestCompat$setInitialFocus(GuiEventListener listener);

    @Invoker("removeWidget")
    public abstract void cobblemonNpcArcQuestCompat$removeWidget(GuiEventListener listener);
}
