package leviss.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import leviss.Visuals;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WeatherEffectRenderer.class)
public class WeatherMixin {
    @ModifyReturnValue(method = "getPrecipitationAt", at = @At("RETURN"))
    private Biome.Precipitation leviss$snow(Biome.Precipitation original) {
        if (!Visuals.on("WEATHER") || Visuals.level("WEATHER") == 0) return original;
        return Visuals.level("WEATHER") == 2 ? Biome.Precipitation.SNOW : Biome.Precipitation.RAIN;
    }
}
