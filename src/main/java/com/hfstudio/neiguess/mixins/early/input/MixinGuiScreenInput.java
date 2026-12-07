package com.hfstudio.neiguess.mixins.early.input;

import java.awt.Rectangle;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.hfstudio.neiguess.api.ISuggestionField;
import com.hfstudio.neiguess.client.SuggestOverlay;
import com.hfstudio.neiguess.client.input.ISuggestionFieldAccess;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(GuiScreen.class)
public abstract class MixinGuiScreenInput implements ISuggestionFieldAccess {

    @Unique
    private Map<String, ISuggestionField> neiguess$fields;

    @Override
    public void neiguess$bindField(String id, ISuggestionField field) {
        if (field == null) {
            if (neiguess$fields != null) neiguess$fields.remove(id);
            return;
        }
        if (neiguess$fields == null) neiguess$fields = new LinkedHashMap<>();
        neiguess$fields.put(id, field);
    }

    @Override
    public ISuggestionField neiguess$focusedField() {
        if (neiguess$fields == null) return null;
        for (ISuggestionField field : neiguess$fields.values()) {
            if (!field.isFocused()) continue;
            Rectangle bounds = field.bounds();
            if (bounds != null && !bounds.isEmpty()) return field;
        }
        return null;
    }

    @WrapOperation(
        method = "handleInput",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiScreen;handleKeyboardInput()V"),
        require = 1)
    private void neiguess$capturePopupKey(GuiScreen screen, Operation<Void> original) {
        if (!Keyboard.getEventKeyState() || !SuggestOverlay.INSTANCE.handleExternalKey(screen, Keyboard.getEventKey()))
            original.call(screen);
    }

    @WrapOperation(
        method = "handleInput",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiScreen;handleMouseInput()V"),
        require = 1)
    private void neiguess$capturePopupMouse(GuiScreen screen, Operation<Void> original) {
        Minecraft minecraft = Minecraft.getMinecraft();
        int mouseX = Mouse.getEventX() * screen.width / minecraft.displayWidth;
        int mouseY = screen.height - Mouse.getEventY() * screen.height / minecraft.displayHeight - 1;
        if (!SuggestOverlay.INSTANCE.handleMouseInput(
            screen,
            mouseX,
            mouseY,
            Mouse.getEventButton(),
            Mouse.getEventButtonState(),
            Mouse.getEventDWheel())) original.call(screen);
    }
}
