package leviss.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import leviss.Visuals;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.SkyRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public class SkyMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void leviss$sky(CallbackInfo ci, @Local(argsOnly = true) SkyRenderState state) {
        if (!Visuals.on("SKY")) return;
        int[] colors = {0xFF5B2A9E, 0xFF0B0B2E, 0xFF081A2B};
        int style = Visuals.level("SKY");
        state.skyColor = colors[style];
        state.starBrightness = style == 0 ? 0.6f : 1f;
        state.sunriseAndSunsetColor = 0;
    }
}
