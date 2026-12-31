package leviss.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import leviss.Visuals;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogMixin {
    @ModifyReturnValue(method = "computeFogColor", at = @At("RETURN"))
    private Vector4f leviss$color(Vector4f original) {
        if (!Visuals.on("FOG")) return original;
        int c = Visuals.accent(0);
        return new Vector4f((c >> 16 & 255) / 340f, (c >> 8 & 255) / 340f, (c & 255) / 340f, original.w);
    }

    @Inject(method = "setupFog", require = 0,
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getDevice()Lcom/mojang/blaze3d/systems/GpuDevice;"))
    private void leviss$density(CallbackInfoReturnable<Vector4f> cir, @Local FogData data) {
        if (!Visuals.on("FOG")) return;
        float[] ends = {128f, 72f, 36f};
        float end = ends[Visuals.level("FOG")];
        data.environmentalStart = Math.min(data.environmentalStart, 0f);
        data.environmentalEnd = Math.min(data.environmentalEnd, end);
    }
}
