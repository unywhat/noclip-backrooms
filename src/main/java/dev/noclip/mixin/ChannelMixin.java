package dev.noclip.mixin;

import com.mojang.blaze3d.audio.Channel;
import dev.noclip.client.Audio;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Channel.class) abstract class ChannelMixin { @Shadow @Final private int source; @Inject(method = "play", at = @At("HEAD")) private void noclip$echo(CallbackInfo c) { Audio.source(source); } }
