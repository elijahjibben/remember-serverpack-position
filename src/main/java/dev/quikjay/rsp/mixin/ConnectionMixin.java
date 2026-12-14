package dev.quikjay.rsp.mixin;

import dev.quikjay.rsp.ServerPacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientCommonPacketListenerImpl.class)
abstract class ConnectionMixin {
    @Shadow @Final protected ServerData serverData;

    // Bind before the download is queued, even during the configuration phase.
    @Inject(method = "handleResourcePackPush", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/resources/server/DownloadedPackSource;pushPack(Ljava/util/UUID;Ljava/net/URL;Ljava/lang/String;)V"))
    private void rsp$rememberAddress(CallbackInfo ci) {
        ServerPacks.connect(Minecraft.getInstance().getResourcePackRepository(), serverData == null ? null : serverData.ip);
    }
}
