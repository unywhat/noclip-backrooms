package dev.noclip.mixin;

import dev.noclip.content.WaterBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.Local;

/** Same as LiquidMixin, for Sodium. Skipped when Sodium isn't there. */
@Pseudo @Mixin(targets = "net.caffeinemc.mods.sodium.neoforge.render.FluidRendererImpl", remap = false) abstract class SodiumFluidMixin { @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0, remap = false) private void noclip$own(CallbackInfo c, @Local(argsOnly = true) BlockState s) { if (s.getBlock() instanceof WaterBlock) c.cancel(); } }
