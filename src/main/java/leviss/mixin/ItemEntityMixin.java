package leviss.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import leviss.Visuals;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntityRenderer.class)
public class ItemEntityMixin {
    private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/CameraRenderState;)V";

    /** sin = -1 makes the vanilla bob offset exactly zero. */
    @ModifyExpressionValue(method = SUBMIT, require = 0, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin"))
    private float leviss$noBob(float original) {
        return Visuals.on("ITEMPHYS") ? -1f : original;
    }

    @ModifyExpressionValue(method = SUBMIT, require = 0,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"))
    private float leviss$noSpin(float original, @Local(argsOnly = true) ItemEntityRenderState state) {
        return Visuals.on("ITEMPHYS") ? state.bobOffset : original;
    }

    @Inject(method = SUBMIT, require = 0,
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose", shift = At.Shift.AFTER))
    private void leviss$layFlat(CallbackInfo ci, @Local(argsOnly = true) ItemEntityRenderState state,
            @Local(argsOnly = true) PoseStack pose) {
        if (!Visuals.on("ITEMPHYS")) return;
        var box = state.item.getModelBoundingBox();
        if (box.getZsize() > 0.07) return; // blocks stay upright
        pose.translate(0f, (float) box.minY - 0.04f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(90f));
    }
}
