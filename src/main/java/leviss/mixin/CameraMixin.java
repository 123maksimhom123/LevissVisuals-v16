package leviss.mixin;

import leviss.FreeLook;
import leviss.Scene;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Camera.class)
public class CameraMixin {
    @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"), index = 0)
    private float leviss$yaw(float v) { return Scene.active ? Scene.yaw() : FreeLook.active ? FreeLook.yaw : v; }

    @ModifyArg(method = "setup", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;setRotation(FF)V"), index = 1)
    private float leviss$pitch(float v) { return Scene.active ? Scene.pitch() : FreeLook.active ? FreeLook.pitch : v; }
}
