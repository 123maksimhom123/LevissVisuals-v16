package leviss.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import leviss.Badge;
import net.minecraft.client.Options;
import net.minecraft.server.level.ClientInformation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Options.class)
public class OptionsMixin {
    @ModifyReturnValue(method = "buildPlayerInformation", at = @At("RETURN"))
    private ClientInformation leviss$mark(ClientInformation o) {
        if (!Badge.enabled()) return o;
        return new ClientInformation(o.language(), o.viewDistance(), o.chatVisibility(), o.chatColors(),
            o.modelCustomisation() | Badge.BIT, o.mainHand(), o.textFilteringEnabled(), o.allowsListing(),
            o.particleStatus());
    }
}
