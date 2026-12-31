package leviss.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import leviss.Badge;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Player.class)
public class NameMixin {
    @ModifyReturnValue(method = "getDisplayName", at = @At("RETURN"))
    private Component leviss$badge(Component original) {
        Player self = (Player) (Object) this;
        return self.level().isClientSide() ? Badge.nametag(self, original) : original;
    }
}
