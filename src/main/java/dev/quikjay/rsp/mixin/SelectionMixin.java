package dev.quikjay.rsp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.quikjay.rsp.ServerPacks;
import net.minecraft.client.gui.screens.packs.PackSelectionModel;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(PackSelectionModel.class)
abstract class SelectionMixin {
    @Shadow @Final private PackRepository repository;
    @Shadow @Final private List<Pack> selected;
    @Unique private final Map<String, Boolean> rsp$startsBelow = new HashMap<>();
    @Unique private String rsp$server;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void rsp$open(CallbackInfo ci) {
        rsp$server = ServerPacks.keyFor(repository);
        if (rsp$server != null) ServerPacks.snapshot(selected.reversed()).trackSelection(rsp$startsBelow);
    }

    // Vanilla also calls this on enable/disable. Track new rows without saving the temporary order.
    @Inject(method = "updateRepoSelectedList", at = @At("HEAD"))
    private void rsp$trackToggles(CallbackInfo ci) {
        if (rsp$server != null) ServerPacks.snapshot(selected.reversed()).trackSelection(rsp$startsBelow);
    }

    @WrapMethod(method = "commit")
    private void rsp$savePlacement(Operation<Void> original) {
        if (rsp$server == null) {
            original.call();
            return;
        }
        var current = ServerPacks.snapshot(selected.reversed());
        ServerPacks.commit(repository, rsp$server, current.changeFrom(rsp$startsBelow), () -> original.call());
    }
}
