package leviss;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.concurrent.ThreadLocalRandom;
import leviss.Config.Mod;
import leviss.mixin.OverlayAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

/** Logic behind the Visuals+ modules, shared with their mixins. */
public final class Visuals {
    public static boolean on(String name) { return Mod.valueOf(name).on; }
    public static int level(String name) { return Mod.valueOf(name).level; }
    public static int accent(float offset) { return Config.accent(offset); }

    public static int rainbow() {
        return 0xFF000000 | java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 3000 / 3000f, 0.8f, 1f);
    }

    private static int hitColor = 0xFF0000;
    private static int auroraTicks;

    static void tick(Minecraft mc) {
        hitFlash(mc);
        if (Mod.SKY.on && Mod.SKY.level == 2) aurora(mc);
    }

    /** Repaints the vanilla red rows of the damage overlay texture. */
    private static void hitFlash(Minecraft mc) {
        int[] colors = {Config.accent(0) & 0xFFFFFF, 0x22FF66, 0x2277FF, 0xFFE022, 0xFFFFFF};
        int want = Mod.HITCOLOR.on ? colors[Mod.HITCOLOR.level] : 0xFF0000;
        if (want == hitColor || (Mod.HITCOLOR.on && Mod.HITCOLOR.level == 0 && mc.level.getGameTime() % 4 != 0)) return;
        var texture = ((OverlayAccessor) mc.gameRenderer.overlayTexture()).leviss$texture();
        NativeImage pixels = texture.getPixels();
        if (pixels == null) return;
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 16; x++) pixels.setPixel(x, y, 0xB2000000 | want);
        texture.upload();
        hitColor = want;
    }

    private static void aurora(Minecraft mc) {
        if (++auroraTicks % 4 != 0) return;
        var p = mc.player;
        var r = ThreadLocalRandom.current();
        double t = auroraTicks / 90.0;
        for (int band = 0; band < 2; band++)
            for (int i = -14; i <= 14; i++) {
                double x = p.getX() + i * 5 + r.nextDouble(-2, 2);
                double z = p.getZ() - 45 + band * 90 + Math.sin(i * 0.35 + t + band) * 8;
                double y = p.getY() + 35 + Math.sin(i * 0.2 + t) * 4;
                for (int j = 0; j < 3; j++) {
                    int color = Ui.mix(0x33FF99, 0x9B5CFF, j / 2f) & 0xFFFFFF;
                    mc.level.addParticle(new DustParticleOptions(color, 4f), true, true,
                        x, y + j * 4 + r.nextDouble(2), z, 0, 0, 0);
                }
            }
    }

    /** View model offsets and the custom swing. Returns the swing value vanilla should still animate. */
    public static float hand(PoseStack pose, int side, float swing, ItemStack stack, SubmitNodeCollector out) {
        if (Mod.SWORDTRAIL.on && swing > 0 && stack.is(ItemTags.SWORDS)) trail(pose, side, swing, out);
        if (Mod.VIEWMODEL.on) {
            float[] v = Config.VIEW;
            pose.translate(v[1] * side, v[2], v[3]);
            pivot(pose, side, 1);
            pose.scale(v[0], v[0], v[0]);
            pivot(pose, side, -1);
        }
        if (!Mod.SWING.on || swing <= 0) return swing;
        float wave = (float) Math.sin(swing * Math.PI);
        float fast = (float) Math.sin(Math.sqrt(swing) * Math.PI);
        pivot(pose, side, 1);
        switch (Mod.SWING.level) {
            case 0 -> {
                pose.mulPose(Axis.XP.rotationDegrees(-55 * fast));
                pose.mulPose(Axis.YP.rotationDegrees(-20 * side * wave));
            }
            case 1 -> pose.mulPose(Axis.XP.rotationDegrees(-360 * swing));
            case 2 -> pose.translate(-0.15f * side * wave, 0.05f * wave, -0.45f * wave);
            default -> {
                pose.translate(0, 0.25f * (float) Math.sin(swing * Math.PI * 2), 0);
                pose.mulPose(Axis.XP.rotationDegrees(-90 * fast));
            }
        }
        pivot(pose, side, -1);
        return 0;
    }

    /** Moves to (or from) the place where the item is held, so scaling and rotation happen around it. */
    private static void pivot(PoseStack pose, int side, int dir) {
        pose.translate(0.56f * side * dir, -0.52f * dir, -0.72f * dir);
    }

    private static void trail(PoseStack pose, int side, float swing, SubmitNodeCollector out) {
        float head = Math.min(1f, swing * 1.5f);
        float tail = Math.max(0f, head - 0.55f);
        float fade = Math.min(1f, (1f - swing) * 2f);
        int color = Mod.SWORDSKIN.on ? Swords.COLORS[Mod.SWORDSKIN.level][0] : Config.accent(0) & 0xFFFFFF;
        int color2 = Mod.SWORDSKIN.on ? Swords.COLORS[Mod.SWORDSKIN.level][1] : Config.accent(0.6f) & 0xFFFFFF;
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (matrix, buffer) -> {
            int steps = 16;
            for (int i = 0; i < steps; i++) {
                float k0 = i / (float) steps, k1 = (i + 1) / (float) steps;
                float[] a = point(side, tail + (head - tail) * k0, 0.32f), b = point(side, tail + (head - tail) * k0, 0.62f);
                float[] c = point(side, tail + (head - tail) * k1, 0.62f), d = point(side, tail + (head - tail) * k1, 0.32f);
                int alpha = (int) (170 * fade * k1);
                int in = alpha / 4 << 24 | color, edge = alpha << 24 | color2;
                float[][] quad = {a, b, c, d};
                int[] tint = {in, edge, edge, in};
                for (int v = 0; v < 4; v++) buffer.addVertex(matrix, quad[v][0], quad[v][1], quad[v][2]).setColor(tint[v]);
                for (int v = 3; v >= 0; v--) buffer.addVertex(matrix, quad[v][0], quad[v][1], quad[v][2]).setColor(tint[v]);
            }
        });
    }

    private static float[] point(int side, float k, float radius) {
        double angle = Math.toRadians(25 + 150 * k);
        return new float[]{side * (0.25f + (float) Math.cos(angle) * radius), -0.45f + (float) Math.sin(angle) * radius, -0.95f};
    }
}
