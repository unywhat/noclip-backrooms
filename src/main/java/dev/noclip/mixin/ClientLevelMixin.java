package dev.noclip.mixin;

import dev.noclip.client.ClientSetup;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientLevel.class) abstract class ClientLevelMixin { @Inject(method = "sendBlockUpdated", at = @At("HEAD")) private void noclip$changed(BlockPos p, BlockState a, BlockState b, int f, CallbackInfo c) { ClientSetup.changed((ClientLevel) (Object) this, p); } }
