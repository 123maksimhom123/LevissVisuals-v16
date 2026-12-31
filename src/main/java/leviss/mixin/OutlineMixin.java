package leviss.mixin;

import leviss.Visuals;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LevelRenderer.class)
public class OutlineMixin {
    @ModifyVariable(method = "renderHitOutline", at = @At("HEAD"), argsOnly = true)
    private int leviss$color(int color) {
        return Visuals.on("OUTLINE") ? Visuals.rainbow() : color;
    }

    @ModifyVariable(method = "renderHitOutline", at = @At("HEAD"), argsOnly = true)
    private float leviss$width(float width) {
        return Visuals.on("OUTLINE") ? width * 1.8f : width;
    }
}
