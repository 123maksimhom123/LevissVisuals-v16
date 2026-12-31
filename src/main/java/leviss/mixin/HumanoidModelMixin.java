package leviss.mixin;

import leviss.Scene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void leviss$scene(HumanoidRenderState state, CallbackInfo ci) {
        var player = Minecraft.getInstance().player;
        if (!Scene.active || player == null || !(state instanceof AvatarRenderState a) || a.id != player.getId()) return;
        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        float[] p = Scene.pose();
        m.rightArm.xRot = p[1]; m.rightArm.yRot = 0; m.rightArm.zRot = p[2];
        m.leftArm.xRot = p[3]; m.leftArm.yRot = 0; m.leftArm.zRot = p[4];
        m.rightLeg.xRot = p[5]; m.leftLeg.xRot = p[6];
        float c = p[7];
        m.body.xRot = 0.5f * c;
        m.head.y += 4.2f * c; m.body.y += 3.2f * c;
        m.rightArm.y += 3.2f * c; m.leftArm.y += 3.2f * c;
        m.rightLeg.z += 4f * c; m.leftLeg.z += 4f * c;
        m.root().yRot += p[8] * 6.2831855f;
        m.root().y -= p[9];
        float[] o = Scene.move();
        m.root().x -= o[0] * 17f;
        m.root().z -= o[1] * 17f;
    }
}
