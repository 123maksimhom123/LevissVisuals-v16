package leviss.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import leviss.Visuals;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ScreenEffectRenderer.class)
public class FireTotemMixin {
    @Inject(method = "renderFire", at = @At("HEAD"))
    private static void leviss$fireDown(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        pose.pushPose();
        if (Visuals.on("LOWFIRE")) pose.translate(0f, -0.3f, 0f);
    }

    @Inject(method = "renderFire", at = @At("RETURN"))
    private static void leviss$fireBack(CallbackInfo ci, @Local(argsOnly = true) PoseStack pose) {
        pose.popPose();
    }

    private static float leviss$totem(float v) {
        return Visuals.on("TOTEMANIM") ? v * (Visuals.level("TOTEMANIM") == 0 ? 0.55f : 0.3f) : v;
    }

    @ModifyArg(method = "renderItemActivationAnimation", require = 0, index = 0,
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private float leviss$totemX(float v) { return leviss$totem(v); }

    @ModifyArg(method = "renderItemActivationAnimation", require = 0, index = 1,
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private float leviss$totemY(float v) { return leviss$totem(v); }

    @ModifyArg(method = "renderItemActivationAnimation", require = 0, index = 2,
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private float leviss$totemZ(float v) { return leviss$totem(v); }
}
