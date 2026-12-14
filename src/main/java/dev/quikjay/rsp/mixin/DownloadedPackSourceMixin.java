package dev.quikjay.rsp.mixin;

import dev.quikjay.rsp.ServerPacks;
import net.minecraft.client.resources.server.DownloadedPackSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DownloadedPackSource.class)
abstract class DownloadedPackSourceMixin {
    @Inject(method = {"cleanupAfterDisconnect", "configureForLocalWorld"}, at = @At("HEAD"))
    private void rsp$forgetAddress(CallbackInfo ci) {
        ServerPacks.disconnect();
    }
}
