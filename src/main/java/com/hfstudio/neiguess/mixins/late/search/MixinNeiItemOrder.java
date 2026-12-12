package com.hfstudio.neiguess.mixins.late.search;

import java.util.ArrayList;

import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.asdflj.nech.utils.matching.Initials;
import com.hfstudio.neiguess.client.ItemIndexes;
import com.hfstudio.neiguess.client.NeiBridge;
import com.hfstudio.neiguess.client.PinyinBridge;

import codechicken.nei.ItemPanel;

@Mixin(value = ItemPanel.class, remap = false)
public abstract class MixinNeiItemOrder {

    @Inject(method = "updateItemList", at = @At("HEAD"), require = 1)
    private static void neiguess$prioritizeInitials(ArrayList<ItemStack> items, CallbackInfo ci) {
        Initials initials = PinyinBridge.initials(
            NeiBridge.text()
                .trim());
        if (initials != null) initials.prioritize(items, ItemIndexes::nameOf, false);
    }
}
