package com.p1nero.cobblemonnpcarcquestcompat.mixin;

import com.cobblemon.mod.common.net.messages.server.dialogue.InputToDialoguePacket;
import com.p1nero.cobblemonnpcarcquestcompat.client.CobblemonDialogueClientState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import org.arcadia.arc_quest.client.hud.dialogue.DialogueScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Objects;
import java.util.UUID;

/** Adds the only Cobblemon input type which Arc Quest does not provide. */
@Mixin(DialogueScreen.class)
public abstract class ArcQuestDialogueScreenMixin {
    @Shadow @Final
    private String dialogueId;

    @Unique
    private UUID cobblemonNpcArcQuestCompat$inputId;

    @Unique
    private boolean cobblemonNpcArcQuestCompat$submitted;

    @Unique
    private EditBox cobblemonNpcArcQuestCompat$textInput;

    @Inject(method = "init", at = @At("TAIL"))
    private void cobblemonNpcArcQuestCompat$init(CallbackInfo ci) {
        cobblemonNpcArcQuestCompat$textInput = null; // Screen.init clears the widget list.
        cobblemonNpcArcQuestCompat$syncTextInput();
    }

    @Inject(method = "updateNode", at = @At("TAIL"))
    private void cobblemonNpcArcQuestCompat$updateNode(CallbackInfo ci) {
        cobblemonNpcArcQuestCompat$syncTextInput();
    }

    @Unique
    private void cobblemonNpcArcQuestCompat$syncTextInput() {
        DialogueScreen screen = (DialogueScreen) (Object) this;
        UUID inputId = CobblemonDialogueClientState.textInputId(dialogueId);
        if (cobblemonNpcArcQuestCompat$textInput != null) {
            if (cobblemonNpcArcQuestCompat$inputId.equals(inputId)) return;
            ((ScreenAccessors) (Object) screen).cobblemonNpcArcQuestCompat$removeWidget(cobblemonNpcArcQuestCompat$textInput);
            cobblemonNpcArcQuestCompat$textInput = null;
        }
        if (!Objects.equals(cobblemonNpcArcQuestCompat$inputId, inputId)) {
            cobblemonNpcArcQuestCompat$submitted = false;
        }
        cobblemonNpcArcQuestCompat$inputId = inputId;
        if (inputId == null) return;
        int width = screen.width;
        int height = screen.height;
        int inputWidth = Math.max(120, Math.min(320, width - 40));
        cobblemonNpcArcQuestCompat$textInput = new EditBox(screen.getMinecraft().font,
                (width - inputWidth) / 2, Math.max(20, height - 84), inputWidth, 20,
                Component.translatable("cobblemonnpcarcquestcompat.dialogue.input"));
        cobblemonNpcArcQuestCompat$textInput.setMaxLength(512);
        cobblemonNpcArcQuestCompat$textInput.setEditable(!cobblemonNpcArcQuestCompat$submitted);
        cobblemonNpcArcQuestCompat$textInput.setHint(Component.translatable("cobblemonnpcarcquestcompat.dialogue.input_hint"));
        ((ScreenAccessors) (Object) screen).cobblemonNpcArcQuestCompat$addRenderableWidget(cobblemonNpcArcQuestCompat$textInput);
        ((ScreenAccessors) (Object) screen).cobblemonNpcArcQuestCompat$setInitialFocus(cobblemonNpcArcQuestCompat$textInput);
    }

    @Unique
    private void cobblemonNpcArcQuestCompat$submit() {
        if (cobblemonNpcArcQuestCompat$textInput == null
                || cobblemonNpcArcQuestCompat$submitted
                || !cobblemonNpcArcQuestCompat$inputId.equals(CobblemonDialogueClientState.textInputId(dialogueId))) return;
        String value = cobblemonNpcArcQuestCompat$textInput.getValue().trim();
        if (value.isEmpty()) return;
        new InputToDialoguePacket(cobblemonNpcArcQuestCompat$inputId, value).sendToServer();
        cobblemonNpcArcQuestCompat$submitted = true;
        cobblemonNpcArcQuestCompat$textInput.setEditable(false);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void cobblemonNpcArcQuestCompat$key(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (cobblemonNpcArcQuestCompat$textInput == null) return;
        if (keyCode == 257 || keyCode == 335) {
            cobblemonNpcArcQuestCompat$submit();
            cir.setReturnValue(true);
            return;
        }
        if (keyCode != 256 && cobblemonNpcArcQuestCompat$textInput.keyPressed(keyCode, scanCode, modifiers)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void cobblemonNpcArcQuestCompat$mouse(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (cobblemonNpcArcQuestCompat$textInput != null
                && cobblemonNpcArcQuestCompat$textInput.mouseClicked(mouseX, mouseY, button)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void cobblemonNpcArcQuestCompat$renderTextInput(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (cobblemonNpcArcQuestCompat$textInput != null) {
            cobblemonNpcArcQuestCompat$textInput.render(graphics, mouseX, mouseY, partialTick);
        }
    }
}
