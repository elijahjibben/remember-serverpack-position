package dev.quikjay.rsp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.quikjay.rsp.PackOrder;
import dev.quikjay.rsp.ServerPacks;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.server.packs.repository.Pack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(PackSelectionModel.EntryBase.class)
abstract class EntryMixin {
    @Shadow @Final private Pack pack;
    @Shadow protected abstract List<Pack> getSelfList();

    // Make the group movable only in the menu. Keep internal server-to-server edges locked.
    @WrapOperation(method = {"isFixedPosition", "canMoveUp", "canMoveDown"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/Pack;isFixedPosition()Z"))
    private boolean rsp$fixed(Pack other, Operation<Boolean> original) {
        if (ServerPacks.isServer(other)) return other != pack && ServerPacks.isServer(pack);
        return original.call(other);
    }

    @Inject(method = "move", at = @At(value = "INVOKE",
            target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void rsp$moveGroup(int step, CallbackInfo ci) {
        PackOrder.finishMove(getSelfList(), pack, step, ServerPacks::isServer);
    }
}
