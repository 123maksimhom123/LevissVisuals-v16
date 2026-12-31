package leviss.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import leviss.Visuals;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Only the client copy of the world is changed, the server never sees it. */
@Mixin(Level.class)
public class LevelMixin {
    private boolean leviss$client() { return ((Level) (Object) this).isClientSide(); }

    @ModifyReturnValue(method = "getDayTime", at = @At("RETURN"))
    private long leviss$time(long original) {
        if (!leviss$client() || !Visuals.on("TIME")) return original;
        long[] times = {12500L, 18000L, 6000L};
        return times[Visuals.level("TIME")];
    }

    @ModifyReturnValue(method = "getRainLevel", at = @At("RETURN"))
    private float leviss$rain(float original) {
        if (!leviss$client() || !Visuals.on("WEATHER")) return original;
        return Visuals.level("WEATHER") == 0 ? 0f : 1f;
    }

    @ModifyReturnValue(method = "getThunderLevel", at = @At("RETURN"))
    private float leviss$thunder(float original) {
        return leviss$client() && Visuals.on("WEATHER") ? 0f : original;
    }
}
