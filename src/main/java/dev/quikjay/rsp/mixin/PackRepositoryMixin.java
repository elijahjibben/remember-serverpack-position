package dev.quikjay.rsp.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.quikjay.rsp.ServerPacks;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(PackRepository.class)
abstract class PackRepositoryMixin {
    @ModifyReturnValue(method = "rebuildSelected", at = @At("RETURN"))
    private List<Pack> rsp$applyOrder(List<Pack> original) {
        return ServerPacks.restore((PackRepository) (Object) this, original);
    }
}
