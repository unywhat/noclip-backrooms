package dev.noclip.mixin;

import dev.noclip.Levels;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The tooltip of Jade would name everything that hides in the dark. */
@Pseudo @Mixin(targets = "snownee.jade.overlay.OverlayRenderer", remap = false) abstract class JadeMixin { @Inject(method = "renderOverlay478757", at = @At("HEAD"), cancellable = true, require = 0, remap = false) private static void noclip$quiet(CallbackInfo c) { Minecraft m = Minecraft.getInstance(); if (Levels.of(m.level) != null && m.player != null && !m.player.isCreative()) c.cancel(); } }
