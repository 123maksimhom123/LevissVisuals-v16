package leviss;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Random;
import leviss.Config.Mod;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** First-person 3D energy swords that replace the vanilla sword model. */
public final class Swords {
    static final int[][] COLORS = {
        {0x00E5FF, 0xC8FBFF}, {0x3A8CFF, 0xD8FAFF}, {0xFF2A00, 0xFFC233},
        {0x7A2CFF, 0xFF5FD2}, {0xFF2438, 0xFFFFFF}, {0xFFD500, 0xFFF7B0}};

    public static boolean active() { return Mod.SWORDSKIN.on; }

    public static void render(PoseStack pose, SubmitNodeCollector out, int side) {
        int skin = Mod.SWORDSKIN.level;
        float t = (System.currentTimeMillis() % 600000) / 1000f;
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (matrix, buffer) ->
            draw(new Fx3D.Pen(matrix, buffer), skin, side, t));
    }

    private static void draw(Fx3D.Pen pen, int skin, int side, float t) {
        int c = COLORS[skin][0], c2 = COLORS[skin][1];
        Vector3f axis = new Vector3f(-0.14f * side, 0.82f, -0.46f).normalize();
        Vector3f wide = new Vector3f(axis).cross(0, 0, 1).normalize();
        Vector3f thin = new Vector3f(axis).cross(wide).normalize();
        Blade b = new Blade(axis, wide, thin);

        pen.beam(b.at(-0.08f, 0), b.at(0.12f, 0), 0.022f, 0.022f, skin == 4 ? 0x2FE06A : 0x8A8FA8, 1f);
        pen.spin(b.at(-0.1f, 0), 0.045f, 0.035f, t * 3, c2, 1f);
        float guard = skin == 0 ? 0.07f : 0.13f;
        pen.beam(b.at(0.11f, -guard), b.at(0.14f, 0), 0.012f, 0.028f, c, 1f);
        pen.beam(b.at(0.14f, 0), b.at(0.11f, guard), 0.028f, 0.012f, c, 1f);
        pen.spin(b.at(0.14f, 0), 0.05f, 0.04f, -t * 4, 0xFFFFFF, 0.9f);

        int parts = 8;
        for (int i = 0; i < parts; i++) {
            float k0 = i / (float) parts, k1 = (i + 1) / (float) parts;
            int color = skin == 4 ? (i % 2 == 0 ? c : c2) : Ui.mix(0xFF000000 | c, 0xFF000000 | c2, k1);
            float s0 = 0.14f + k0 * 0.62f, s1 = 0.14f + k1 * 0.62f;
            float bend0 = skin == 0 ? 0.09f * k0 * k0 * side : 0, bend1 = skin == 0 ? 0.09f * k1 * k1 * side : 0;
            float w0 = 0.055f * (1 - k0 * k0 * 0.5f), w1 = i == parts - 1 ? 0 : 0.055f * (1 - k1 * k1 * 0.5f);
            Vector3f m0 = b.at(s0, bend0), m1 = b.at(s1, bend1);
            for (int edge = -1; edge <= 1; edge += 2) {
                pen.quad(m0, b.at(s0, bend0 + w0 * edge), b.at(s1, bend1 + w1 * edge), m1, color, 0.85f, edge < 0 ? 1f : 0.7f);
                pen.beam(b.at(s0, bend0 + w0 * edge), b.at(s1, bend1 + w1 * edge), 0.004f, 0.004f, c2, 1f);
            }
            pen.beam(m0, m1, 0.008f, 0.008f, 0xFFFFFF, 0.6f + 0.4f * Mth.sin(t * 6 - i * 0.7f));
        }

        Random r = new Random((long) (t * 12));
        switch (skin) {
            case 0 -> { // pulses running up the blade
                for (int i = 0; i < 3; i++) {
                    float k = (t * 1.4f + i / 3f) % 1f;
                    pen.spin(b.at(0.14f + k * 0.62f, 0.09f * k * k * side), 0.02f, 0.085f * (1 - k * 0.5f), t * 8, c, 1 - k);
                }
            }
            case 1 -> { // orbiting ice
                for (int i = 0; i < 4; i++) {
                    float a = t * 3 + i * Mth.HALF_PI, s = 0.25f + i * 0.14f;
                    pen.crystal(b.around(s, a, 0.13f), new Vector3f(axis).mul(0.09f), 0.022f, c2, 0.9f);
                }
            }
            case 2 -> { // flames
                for (int i = 0; i < 12; i++) {
                    float k = (t * 1.8f + i * 0.083f) % 1f, s = 0.16f + (i % 6) * 0.11f, edge = i < 6 ? 1 : -1;
                    Vector3f root = b.at(s, 0.04f * edge);
                    Vector3f tip = b.at(s + 0.05f + k * 0.16f, (0.06f + k * 0.09f) * edge);
                    pen.blade(root, tip, 0.026f, 0.012f, Ui.mix(0xFFFFC233, 0xFFFF2A00, k), 1 - k);
                }
            }
            case 3 -> { // star helix
                for (int i = 0; i < 18; i++) {
                    float k = i / 18f;
                    pen.spin(b.around(0.14f + k * 0.64f, k * 12 - t * 5, 0.1f), 0.022f, 0.012f, t * 6, Ui.mix(0xFF7A2CFF, 0xFFFF5FD2, k), 1f);
                }
            }
            case 4 -> { // snow falling off the blade
                for (int i = 0; i < 10; i++) {
                    float k = (t * 0.8f + i * 0.1f) % 1f;
                    pen.spin(b.at(0.2f + (i % 5) * 0.13f, (i % 2 == 0 ? 0.09f : -0.09f)).sub(0, k * 0.22f, 0), 0.015f, 0.012f, t * 4, 0xFFFFFF, 1 - k);
                }
            }
            default -> { // electric arcs
                for (int arc = 0; arc < 3; arc++) {
                    float from = 0.15f + r.nextFloat() * 0.4f;
                    Vector3f prev = b.at(from, 0);
                    for (int i = 1; i <= 4; i++) {
                        Vector3f next = b.at(from + i * 0.07f, (r.nextFloat() - 0.5f) * 0.24f);
                        pen.beam(prev, next, 0.007f, 0.005f, c2, 1f);
                        prev = next;
                    }
                }
            }
        }
    }

    /** Sword coordinates: distance along the blade and across it. */
    private record Blade(Vector3f axis, Vector3f wide, Vector3f thin) {
        Vector3f at(float s, float across) {
            return new Vector3f(axis).mul(s).add(new Vector3f(wide).mul(across));
        }

        Vector3f around(float s, float angle, float radius) {
            return at(s, Mth.cos(angle) * radius).add(new Vector3f(thin).mul(Mth.sin(angle) * radius));
        }
    }
}
