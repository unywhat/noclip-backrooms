package dev.noclip.mixin;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.noclip.content.WaterBlock;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LiquidBlockRenderer.class) abstract class LiquidMixin { @Inject(method = "tesselate", at = @At("HEAD"), cancellable = true) private void noclip$own(BlockAndTintGetter l, BlockPos p, VertexConsumer v, BlockState s, FluidState f, CallbackInfo c) { if (s.getBlock() instanceof WaterBlock) c.cancel(); } }
