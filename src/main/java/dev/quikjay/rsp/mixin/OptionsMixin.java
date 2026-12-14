package dev.quikjay.rsp.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.quikjay.rsp.ServerPacks;
import net.minecraft.client.Options;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Options.class)
abstract class OptionsMixin {
    // Keep transient IDs out of options.txt, but let vanilla reload for server-only moves.
    @ModifyExpressionValue(method = "updateResourcePacks",
            at = @At(value = "INVOKE", target = "Ljava/util/List;equals(Ljava/lang/Object;)Z"))
    private boolean rsp$orderUnchanged(boolean sameLocalIds, PackRepository repository) {
        return sameLocalIds && !ServerPacks.changed(repository);
    }
}
