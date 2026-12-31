package leviss;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.CameraType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.EntityHitResult;

public final class Scene {
    static LivingEntity target, dead;
    static long hitAt, promptUntil, fxAt;
    static int streak;
    static PlayerSkin victim;
    static void attack(Minecraft mc) {
        if (mc.hitResult instanceof EntityHitResult r && r.getEntity() instanceof LivingEntity e) {
            target = e; hitAt = System.currentTimeMillis();
        }
    }

    static void tick(Minecraft mc) {
        if (active && (mc.player == null || mc.screen != null || mc.player.hurtTime > 0
                || time() > 5f)) stop(mc);
        if (mc.player == null) return;
        long now = System.currentTimeMillis();
        if (target != null && target != dead && target.level() == mc.level && target.isDeadOrDying() && now - hitAt < 4000) {
            dead = target; spot = dead.position(); streak = now - fxAt < 15000 ? streak + 1 : 1; fxAt = now;
            victim = dead instanceof AbstractClientPlayer p ? p.getSkin() : null;
            if (Config.sliceOwned) promptUntil = now + 5000;
        }
        long age = now - fxAt;
        if (now < promptUntil && mc.screen == null && InputConstants.isKeyDown(mc.getWindow(), 257)) {
            promptUntil = 0; play(mc);
        }
    }

    static void prompt(GuiGraphics g, Minecraft mc) {
        long age = System.currentTimeMillis() - fxAt;
        if (Config.Mod.KILLFX.on && age < 1500) {
            float k = 1 + 2 * Math.max(0, 1 - age / 200f);
            g.pose().pushMatrix();
            g.pose().translate(g.guiWidth() / 2f, g.guiHeight() / 4f);
            g.pose().scale(2 * k, 2 * k);
            g.drawCenteredString(mc.font, streak > 1 ? "KILL x" + streak : "KILL", 0, -4, Config.accent(0));
            g.pose().popMatrix();
            if (age < 120) g.fill(0, 0, g.guiWidth(), g.guiHeight(), 0x40FFFFFF);
        }
        long left = promptUntil - System.currentTimeMillis();
        if (left <= 0) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() - 70;
        Ui.round(g, x - 100, y, 200, 22, 6, 0xE0101018);
        g.drawCenteredString(mc.font, "Програти анімацію? Натисни ENTER", x, y + 6, 0xFFFFFFFF);
        Ui.rect(g, x - 96, y + 18, (int) (192 * left / 5000), 2, Config.accent(0));
    }

    public static boolean active;
    private static long start;
    private static float baseYaw;
    private static CameraType before;
    private static Vec3 spot;

    private static float time() { return (System.currentTimeMillis() - start) / 1000f; }

    private static float smooth(float from, float to) {
        float k = Math.max(0, Math.min(1, (time() - from) / (to - from)));
        return k * k * (3 - 2 * k);
    }

    static void play(Minecraft mc) {
        if (mc.player == null || active) return;
        before = mc.options.getCameraType();
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        baseYaw = mc.player.getYRot();
        if (spot == null || spot.distanceTo(mc.player.position()) > 16)
            spot = mc.player.position().add(Vec3.directionFromRotation(0, baseYaw).scale(5));
        start = System.currentTimeMillis();
        active = true;
    }

    static void stop(Minecraft mc) {
        active = false;
        mc.options.setCameraType(before);
    }

    static final String[] NAMES = {"Блискавичний розріз", "Метеор", "Вихор", "Королівський салют", "Тіньовий хрест", "Тисяча розрізів"};

    public static float yaw() {
        float t = time();
        return baseYaw + switch (Config.sliceStyle) {
            case 5 -> -30 + 60 * smooth(0, 4.5f);
            case 1 -> 90 + 50 * smooth(2f, 4.5f);
            case 2 -> 180 + t * 70;
            case 3 -> 180 - 35 + 70 * smooth(0, 4.5f);
            case 4 -> t < 1.4f ? 140 : t < 2.6f ? -90 : 200;
            default -> 180 - 90 * smooth(0, 1.6f) - 90 * smooth(1.6f, 2.1f) - 35 * smooth(2.8f, 4.5f);
        };
    }
    public static float pitch() {
        return switch (Config.sliceStyle) {
            case 5 -> 28 - 18 * smooth(2.4f, 3.2f);
            case 1 -> -8 + 30 * smooth(1.6f, 2.4f);
            case 2 -> 30;
            case 3 -> -5 + 15 * smooth(2f, 4f);
            case 4 -> 12;
            default -> 5 + 20 * smooth(0, 1.6f) - 12 * smooth(1.6f, 2.1f);
        };
    }

    // time, right arm x, right arm z, left arm x, left arm z, right leg, left leg, crouch, spin (turns), jump (pixels)
    private static final float[][][] POSES = {
        {{0,0,0,0,0,0,0,0,0,0}, {1f,.6f,.3f,-.9f,-.5f,-.6f,.7f,1,0,0}, {1.8f,.8f,.4f,-1f,-.5f,-.7f,.8f,1,0,0},
         {2f,-1.6f,1.3f,.8f,-.3f,.9f,-.8f,.6f,0,0}, {3.2f,-.4f,1.1f,.4f,-.2f,.5f,-.4f,.3f,0,0}, {4.5f,0,.1f,0,-.1f,0,0,0,0,0}},
        {{0,0,0,0,0,0,0,0,0,0}, {.8f,.5f,.2f,.5f,-.2f,0,0,1,0,0}, {1.5f,-3f,.2f,-3f,-.2f,-.9f,.4f,0,0,26},
         {2f,-.5f,.1f,-.5f,-.1f,-1.2f,.6f,1,0,0}, {3.4f,-.5f,.1f,-.5f,-.1f,-1.2f,.6f,1,0,0}, {4.5f,0,0,0,0,0,0,0,0,0}},
        {{0,0,0,0,0,0,0,0,0,0}, {.7f,-.4f,1.5f,-.4f,-1.5f,0,0,.5f,0,0}, {2.8f,-.4f,1.6f,-.4f,-1.6f,.3f,-.3f,.2f,3,5},
         {3.4f,-2.4f,.6f,.3f,-.3f,.4f,-.4f,.4f,3,0}, {4.5f,0,0,0,0,0,0,0,3,0}},
        {{0,0,0,0,0,0,0,0,0,0}, {1f,-3.1f,.1f,0,-.4f,0,0,0,0,0}, {2f,-3.1f,.3f,-.3f,-1.2f,0,0,0,0,3},
         {3f,-.9f,-.6f,.5f,-.3f,-.5f,.5f,1,0,0}, {4.5f,0,0,0,0,0,0,0,0,0}},
        {{0,0,0,0,0,0,0,0,0,0}, {1f,-1.5f,-.8f,-1.5f,.8f,-.5f,.5f,.8f,0,0}, {1.7f,-2.3f,-.9f,-2.3f,.9f,-.5f,.5f,.8f,0,0},
         {2f,-.6f,1.4f,-.6f,-1.4f,.8f,-.8f,1,1,8}, {3.4f,-.3f,1f,-.3f,-1f,.4f,-.4f,.5f,1,0}, {4.5f,0,0,0,0,0,0,0,1,0}},
        {{0,0,0,0,0,0,0,0,0,0}, {1f,.7f,.3f,-.8f,-.4f,-.7f,.8f,1,0,0}, {1.2f,-1.5f,1.4f,1.1f,-.5f,1.2f,-1.2f,.7f,0,0},
         {1.4f,.9f,.6f,-1.6f,-1.3f,-1.2f,1.2f,.7f,0,0}, {1.6f,-1.5f,1.4f,1.1f,-.5f,1.2f,-1.2f,.7f,0,0},
         {1.8f,.9f,.6f,-1.6f,-1.3f,-1.2f,1.2f,.7f,0,0}, {2f,-1.5f,1.4f,1.1f,-.5f,1.2f,-1.2f,.7f,0,0},
         {2.5f,-3f,.3f,-3f,-.3f,-1f,.3f,0,0,0}, {3f,-3.1f,.3f,-3.1f,-.3f,-1.1f,.4f,0,0,0},
         {3.2f,-.4f,.2f,.9f,-.6f,-1.4f,.9f,1,0,0}, {4.5f,-.4f,.2f,.9f,-.6f,-1.4f,.9f,1,0,0}}};

    /** Dash path: time, side and forward offset from the enemy, height. */
    private static final float[][] PATH = {{1.2f,-2.5f,0,0}, {1.4f,2.5f,1.5f,0}, {1.6f,0,-2,0}, {1.8f,-2,2,0},
        {2f,2.5f,-.5f,0}, {2.5f,0,-.5f,4}, {3f,0,-.5f,4.3f}, {3.2f,0,-1,0}, {4.5f,0,-1,0}};

    /** Visual offset of the model: right, forward, up (blocks) and facing angle. The player never really moves. */
    public static float[] move() {
        float[] out = new float[4];
        var p = net.minecraft.client.Minecraft.getInstance().player;
        if (Config.sliceStyle != 5 || p == null || spot == null) return out;
        double yaw = Math.toRadians(baseYaw), dx = spot.x - p.getX(), dz = spot.z - p.getZ();
        float ef = (float) (-Math.sin(yaw) * dx + Math.cos(yaw) * dz);
        float er = (float) (-Math.cos(yaw) * dx - Math.sin(yaw) * dz);
        float t = time(), pt = 1f, pr = 0, pf = 0, pu = 0;
        for (float[] k : PATH) {
            float r = er + k[1], f = ef + k[2];
            if (t <= k[0]) {
                float a = smooth(pt, k[0]);
                out[0] = pr + (r - pr) * a; out[1] = pf + (f - pf) * a; out[2] = pu + (k[3] - pu) * a;
                break;
            }
            out[0] = pr = r; out[1] = pf = f; out[2] = pu = k[3]; pt = k[0];
        }
        out[3] = (float) Math.atan2(er - out[0], ef - out[1]);
        return out;
    }
    /** Waypoints already passed, for the dash trails: right, forward, up, time. */
    public static java.util.List<float[]> trail() {
        var list = new java.util.ArrayList<float[]>();
        var p = net.minecraft.client.Minecraft.getInstance().player;
        double yaw = Math.toRadians(baseYaw), dx = spot.x - p.getX(), dz = spot.z - p.getZ();
        float ef = (float) (-Math.sin(yaw) * dx + Math.cos(yaw) * dz);
        float er = (float) (-Math.cos(yaw) * dx - Math.sin(yaw) * dz);
        list.add(new float[]{0, 0, 0, 1f});
        for (float[] k : PATH) if (time() >= k[0]) list.add(new float[]{er + k[1], ef + k[2], k[3], k[0]});
        return list;
    }

    public static float[] pose() {
        float[][] keys = POSES[Config.sliceStyle];
        float t = time();
        int i = 0;
        while (i < keys.length - 2 && t > keys[i + 1][0]) i++;
        float k = smooth(keys[i][0], keys[i + 1][0]);
        float[] out = new float[10];
        for (int j = 1; j < 10; j++) out[j] = keys[i][j] + (keys[i + 1][j] - keys[i][j]) * k;
        float[] m = move();
        out[8] += m[3] / 6.2831855f;
        out[9] += m[2] * 16;
        return out;
    }
    public static org.joml.Vector3f forward(float yaw) {
        double a = Math.toRadians(yaw);
        return new org.joml.Vector3f((float) -Math.sin(a), 0, (float) Math.cos(a));
    }
    public static float now() { return time(); }
    public static Vec3 spot() { return spot; }

    /** Overlay while the scene plays. Returns true to hide the normal HUD. */
    static boolean overlay(GuiGraphics g, Minecraft mc) {
        if (!active) return false;
        float t = time();
        int w = g.guiWidth(), h = g.guiHeight();
        if (t > 1.9f && t < 2.05f) g.fill(0, 0, w, h, 0x90FFFFFF);
        if (t > 2.6f && (Config.sliceStyle == 0 || Config.sliceStyle == 4)) {
            float k = smooth(2.6f, 3.8f);
            g.pose().pushMatrix();
            g.pose().translate(w * (0.65f - 0.15f * k), h * 0.3f + (h * 0.55f - 20) * k * k);
            g.pose().scale(1 + 2.5f * k, 1 + 2.5f * k);
            g.pose().rotate(k * 6.53f);
            if (victim != null) PlayerFaceRenderer.draw(g, victim, -16, -16, 32);
            else g.fill(-16, -16, 16, 16, 0xFF5FA052);
            g.pose().popMatrix();
        }
        g.fill(0, 0, w, h / 9, 0xFF000000);
        g.fill(0, h - h / 9, w, h, 0xFF000000);
        if (t > 3.4f) g.drawCenteredString(mc.font, NAMES[Config.sliceStyle], w / 2, h / 9 + 12, Config.accent(0));
        return true;
    }
}
