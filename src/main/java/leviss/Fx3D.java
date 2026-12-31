package leviss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.*;
import leviss.Config.Mod;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Real 3D geometry in the world: wings, kill effects, jump waves and the target marker. */
final class Fx3D {
    private record Kill(Vec3 pos, long start, int style, long seed) {}
    private record Wave(Vec3 pos, long start) {}

    private static final List<Kill> KILLS = new ArrayList<>();
    private static final List<Wave> WAVES = new ArrayList<>();
    private static final float LIFE = 2.6f;
    private static float phase;
    private static long last = System.nanoTime();

    static void wave(Vec3 pos) { WAVES.add(new Wave(pos, System.currentTimeMillis())); }

    static void kill(Minecraft mc, Vec3 pos) {
        int style = Mod.KILLFX.level - 1;
        if (style < 0) {
            List<Integer> owned = new ArrayList<>();
            for (int i = 1; i < Mod.KILLFX.levels.length; i++) if (Shop.unlocked(Mod.KILLFX, i)) owned.add(i - 1);
            style = owned.get(new Random().nextInt(owned.size()));
        }
        spawn(mc, pos, style);
    }

    private static void spawn(Minecraft mc, Vec3 pos, int style) {
        happy = System.currentTimeMillis();
        long seed = System.nanoTime();
        if (KILLS.size() >= 8) KILLS.remove(0);
        KILLS.add(new Kill(pos, System.currentTimeMillis(), style, seed));
        var sound = style == 0 ? SoundEvents.LIGHTNING_BOLT_THUNDER
            : style == 3 ? SoundEvents.FIREWORK_ROCKET_TWINKLE : style == 4 ? SoundEvents.FIRECHARGE_USE : SoundEvents.AMETHYST_BLOCK_BREAK;
        mc.level.playLocalSound(pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, style == 0 ? 0.35f : 1f, 1f, false);
    }

    /** Shows the chosen kill effect a few blocks ahead, so it can be tried from the menu. */
    static void preview(Minecraft mc) { preview(mc, Mod.KILLFX.level - 1); }

    /** style -1 means random. */
    static void preview(Minecraft mc, int style) {
        if (mc.player == null || mc.level == null) return;
        double yaw = Math.toRadians(mc.player.getYRot());
        Vec3 at = mc.player.position().add(-Math.sin(yaw) * 4, 0, Math.cos(yaw) * 4);
        if (style < 0) kill(mc, at); else spawn(mc, at, style);
    }

    static void clear() { KILLS.clear(); WAVES.clear(); }

    static void render(WorldRenderContext ctx) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        long now = System.currentTimeMillis(), nano = System.nanoTime();
        float dt = Math.min(0.05f, (nano - last) / 1e9f);
        last = nano;
        KILLS.removeIf(k -> now - k.start > LIFE * 1000);
        WAVES.removeIf(w -> now - w.start > 700);

        Vec3 cam = ctx.worldState().cameraRenderState.pos;
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        var p = mc.player;

        boolean wings = Mod.WINGS.on && !mc.options.getCameraType().isFirstPerson() && !p.isInvisible()
            && !p.isSpectator() && !p.isSleeping() && !p.isVisuallySwimming() && !p.isFallFlying();
        boolean air = !p.onGround();
        float speed = air ? 9f : p.isSprinting() ? 6f : 2.2f;
        phase = (phase + dt * speed * Config.wingSpeed) % (float) (Math.PI * 200);
        float amp = air ? 0.55f : p.isSprinting() ? 0.38f : 0.22f;
        Vec3 body = p.getPosition(partial);
        float yaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot);
        boolean crouch = p.isCrouching();

        LivingEntity target = Mod.TARGETRING.on ? World.target() : null;
        Vec3 mark = target == null ? null : target.getPosition(partial);

        Vec3 petPos = Mod.PET.on && !p.isSpectator() && !p.isInvisible() ? follow(body, yaw, dt) : null;
        Vector3f petAt = petPos == null ? null : vec(petPos, cam);
        float petFacing = petYaw;

        if (!wings && petAt == null && mark == null && KILLS.isEmpty() && WAVES.isEmpty() && !Scene.active) return;
        List<Kill> kills = List.copyOf(KILLS);
        List<Wave> waves = List.copyOf(WAVES);

        ctx.commandQueue().submitCustomGeometry(new PoseStack(), RenderTypes.lightning(), (matrix, buffer) -> {
            Pen pen = new Pen(matrix, buffer);
            if (petAt != null) pet(pen, petAt, petFacing, now);
            if (wings) wings(pen, vec(body, cam), yaw, amp, crouch);
            if (mark != null) marker(pen, vec(mark, cam), target.getBbHeight(), target.getBbWidth(), now);
            for (Wave w : waves) {
                float t = (now - w.start) / 700f;
                Vector3f at = vec(w.pos, cam).add(0, 0.05f, 0);
                pen.ring(at, 0.3f + ease(t) * 1.8f, 0.14f * (1 - t), Config.accent(0), 1 - t);
                pen.ring(at, 0.2f + ease(t) * 1.1f, 0.07f * (1 - t), Config.accent(0.6f), 1 - t);
            }
            if (Scene.active) scene(pen, vec(body, cam), vec(Scene.spot(), cam), yaw);
            for (Kill k : kills) {
                float t = (now - k.start) / 1000f;
                Vector3f at = vec(k.pos, cam);
                switch (k.style) {
                    case 0 -> lightning(pen, at, t, k.seed);
                    case 1 -> crystals(pen, at, t, k.seed);
                    case 2 -> vortex(pen, at, t);
                    case 3 -> newYear(pen, at, t, k.seed);
                    case 4 -> phoenix(pen, at, t, k.seed);
                    case 5 -> swords(pen, at, t, k.seed);
                    default -> portal(pen, at, t, k.seed);
                }
            }
        });
    }

    /** Own sword and effects for the five cinematic scenes. */
    private static void scene(Pen pen, Vector3f feet, Vector3f spot, float yaw) {
        float t = Scene.now();
        float[] p = Scene.pose();
        double turn = Math.toRadians(yaw) + p[8] * Math.PI * 2;
        Vector3f fwd = new Vector3f((float) -Math.sin(turn), 0, (float) Math.cos(turn));
        Vector3f right = new Vector3f(-fwd.z, 0, fwd.x);
        Vector3f base = new Vector3f(Scene.forward(yaw)), side = new Vector3f(-base.z, 0, base.x);
        float[] o = Scene.move();
        Vector3f origin = new Vector3f(feet);
        feet = new Vector3f(feet).add(new Vector3f(side).mul(o[0])).add(new Vector3f(base).mul(o[1]));
        Vector3f hand = new Vector3f(feet).add(0, 1.38f - 0.2f * p[7] + p[9] / 16f, 0)
            .add(new Vector3f(right).mul(0.34f + 0.6f * (float) Math.sin(p[2])))
            .add(new Vector3f(fwd).mul(0.6f * (float) Math.sin(-p[1])))
            .add(0, -0.6f * (float) (Math.cos(p[1]) * Math.cos(p[2])), 0);
        float b = p[1] - 1.3f;
        Vector3f tip = new Vector3f(hand).add(new Vector3f(fwd).mul(1.2f * (float) Math.sin(-b)))
            .add(0, -1.2f * (float) Math.cos(b), 0);
        int[] colors = {0xFFFFE14D, 0xFFFF5A36, 0xFF4DE8FF, 0xFFFFC83D, 0xFFB46BFF, 0xFFE8F4FF};
        int c = colors[Config.sliceStyle];
        pen.blade(hand, tip, 0.09f, 0.03f, c, 1f);
        pen.beam(hand, tip, 0.07f, 0.01f, c, 0.35f);
        float hit = t - 1.9f, fade = Math.max(0, 1 - hit / 1.6f);
        Vector3f core = new Vector3f(spot).add(0, 1f, 0);
        switch (Config.sliceStyle) {
            case 0 -> {
                if (hit > 0 && hit < 0.8f) {
                    Vector3f last = new Vector3f(feet).add(0, 1f, 0);
                    for (int i = 1; i <= 10; i++) {
                        Vector3f next = new Vector3f(feet).add(0, 1f, 0).lerp(core, i / 8f)
                            .add(0, i % 2 == 0 ? 0.25f : -0.25f, 0);
                        pen.beam(last, next, 0.07f, 0.07f, c, 1 - hit);
                        last = next;
                    }
                }
            }
            case 1 -> {
                if (hit > 0) for (int i = 0; i < 3; i++)
                    pen.ring(new Vector3f(spot).add(0, 0.1f, 0), hit * (3 - i), 0.18f * fade, c, fade);
                if (hit > 0) for (int i = 0; i < 8; i++) {
                    Vector3f at = new Vector3f(spot).add((float) Math.cos(i * 0.785) * 1.4f, 0, (float) Math.sin(i * 0.785) * 1.4f);
                    pen.crystal(at, new Vector3f(0, Math.min(1.6f, hit * 5), 0), 0.22f, c, fade);
                }
            }
            case 2 -> {
                for (int i = 0; i < 5; i++)
                    pen.arcs(new Vector3f(feet).add(0, 0.2f + i * 0.45f, 0), 0.8f + i * 0.25f * Math.min(1, t), 0.06f,
                        t * (6 + i), c, Math.max(0, 1 - t / 4f));
            }
            case 3 -> {
                Vector3f above = new Vector3f(feet).add(0, 3f, 0);
                if (t > 1f) pen.star(above, Math.min(0.8f, (t - 1) * 1.5f), 0.3f, 0.12f, t * 2, c, 1f);
                for (int i = 0; i < 3; i++)
                    pen.ring(new Vector3f(feet).add(0, (t * 1.2f + i * 0.8f) % 2.4f, 0), 0.9f, 0.04f, c, 0.8f);
            }
            case 5 -> {
                Vector3f prev = null;
                for (float[] w : Scene.trail()) {
                    Vector3f at = new Vector3f(origin).add(new Vector3f(side).mul(w[0]))
                        .add(new Vector3f(base).mul(w[1])).add(0, 1f + w[2], 0);
                    float a = Math.max(0, 1 - (t - w[3]) / 1.8f);
                    if (prev != null && a > 0) {
                        pen.beam(prev, at, 0.02f, 0.14f * a, c, a);
                        double r = w[3] * 17;
                        Vector3f cut = new Vector3f((float) Math.cos(r) * 1.3f, (float) Math.sin(r * 1.7) * 0.9f, (float) Math.sin(r) * 1.3f);
                        pen.blade(new Vector3f(core).sub(cut), new Vector3f(core).add(cut), 0.12f * a, 0.02f, 0xFF8FD8FF, a);
                    }
                    prev = at;
                }
                float land = t - 3.2f, a = Math.max(0, 1 - land / 1.2f);
                if (land > 0 && a > 0) {
                    Vector3f ground = new Vector3f(spot).add(0, 0.08f, 0);
                    for (int i = 0; i < 3; i++) pen.ring(ground, land * (7 - i * 2), 0.2f * a, c, a);
                    for (int i = 0; i < 12; i++) {
                        float len = Math.min(3.5f, land * 14) * (1 - i % 3 * 0.2f);
                        pen.beam(ground, new Vector3f(ground).add((float) Math.cos(i * 0.5236) * len, 0,
                            (float) Math.sin(i * 0.5236) * len), 0.1f * a, 0.01f, c, a);
                    }
                    pen.beam(ground, new Vector3f(ground).add(0, 7, 0), 0.6f * a, 0.05f, 0xFF8FD8FF, a * 0.7f);
                }
            }
            default -> {
                if (hit > 0) for (int s = -1; s <= 1; s += 2) {
                    Vector3f from = new Vector3f(core).add(new Vector3f(right).mul(1.8f * s)).add(0, 1.4f, 0);
                    Vector3f to = new Vector3f(core).add(new Vector3f(right).mul(-1.8f * s)).add(0, -1f, 0);
                    pen.blade(from, to, 0.2f * fade, 0.04f, c, fade);
                }
            }
        }
    }

    private static Vector3f vec(Vec3 world, Vec3 cam) {
        return new Vector3f((float) (world.x - cam.x), (float) (world.y - cam.y), (float) (world.z - cam.z));
    }

    private static float ease(float t) {
        t = Math.max(0, Math.min(1, t));
        return 1 - (1 - t) * (1 - t) * (1 - t);
    }

    // ---------------------------------------------------------------- wings

    private static final int[][] WING_COLORS = {
        {0, 0}, {0xFFF4C2, 0xFFFFFF}, {0x3AA8FF, 0xC8F6FF}, {0xFF2A00, 0xFFC233}, {0x6A2CFF, 0xFF5FD2},
        {0x8A1FD0, 0xFF3355}, {0x22D3EE, 0xFF6AD5}, {0x35E0FF, 0xE8FDFF}};

    private static void wings(Pen pen, Vector3f feet, float yaw, float amp, boolean crouch) {
        float rad = (float) Math.toRadians(yaw);
        Vector3f back = new Vector3f(Mth.sin(rad), 0, -Mth.cos(rad));
        Vector3f right = new Vector3f(-Mth.cos(rad), 0, -Mth.sin(rad));
        int style = Mod.WINGS.level;
        int inner = style == 0 ? Config.accent(0) : WING_COLORS[style][0];
        int outer = style == 0 ? Config.accent(0.7f) : WING_COLORS[style][1];
        float scale = Config.wingSize;
        for (int side = -1; side <= 1; side += 2) {
            Wing w = new Wing(feet, back, right, side, amp, crouch, scale);
            if (style == 5) { dragon(pen, w, scale, inner, outer); continue; }
            if (style == 6) { butterfly(pen, w, inner, outer); continue; }
            if (style == 7) { blades(pen, w, scale, inner, outer); continue; }
            // shoulder, elbow, wrist, tip as (span, height)
            float[][] bone = {{0.05f, 0f}, {0.45f, 0.38f}, {0.92f, 0.50f}, {1.45f, 0.22f}};
            for (int i = 0; i < 3; i++)
                pen.beam(w.at(bone[i][0], bone[i][1], 0), w.at(bone[i + 1][0], bone[i + 1][1], 0),
                    (0.055f - i * 0.013f) * scale, (0.042f - i * 0.013f) * scale, outer, 0.85f);
            for (int layer = 0; layer < 2; layer++) {
                int count = layer == 0 ? 15 : 11;
                for (int i = 0; i < count; i++) {
                    float k = (i + 0.5f) / count;
                    float[] b = along(bone, k);
                    float len = (layer == 0 ? 0.42f + 0.62f * (float) Math.sin(k * 2.3f) : 0.22f + 0.2f * k);
                    float sway = 0.035f * Mth.sin(phase * 1.3f - i * 0.45f);
                    float tipU = b[0] + len * (0.08f + 0.75f * k * k);
                    float tipV = b[1] - len * (1f - 0.45f * k * k) + sway;
                    float depth = layer == 0 ? 0.015f : -0.035f;
                    Vector3f root = w.at(b[0], b[1], depth), tip = w.at(tipU, tipV, depth + 0.03f);
                    int color = Ui.mix(0xFF000000 | inner, 0xFF000000 | outer, layer == 0 ? k : k * 0.5f);
                    pen.blade(root, tip, (layer == 0 ? 0.125f : 0.105f) * scale, 0.022f * scale, color,
                        layer == 0 ? 0.62f : 0.8f);
                }
            }
            pen.crystal(w.at(0.92f, 0.50f, 0), new Vector3f(0, 0.11f * scale, 0), 0.05f * scale, outer, 1f);
        }
    }

    private static void dragon(Pen pen, Wing w, float s, int membrane, int bone) {
        Vector3f root = w.at(0.05f, 0, 0), elbow = w.at(0.55f, 0.45f, 0), wrist = w.at(0.95f, 0.62f, 0);
        float[][] tips = {{1.75f, 0.55f}, {1.55f, -0.10f}, {1.10f, -0.50f}, {0.55f, -0.55f}};
        pen.beam(root, elbow, 0.06f * s, 0.045f * s, bone, 0.9f);
        pen.beam(elbow, wrist, 0.045f * s, 0.035f * s, bone, 0.9f);
        for (float[] t : tips) pen.beam(wrist, w.at(t[0], t[1], 0), 0.03f * s, 0.004f, bone, 0.85f);
        for (int i = 0; i + 1 < tips.length; i++) {
            // scalloped edge: the middle of each panel is pulled towards the wrist
            Vector3f a = w.at(tips[i][0], tips[i][1], 0), b = w.at(tips[i + 1][0], tips[i + 1][1], 0);
            Vector3f mid = w.at((tips[i][0] + tips[i + 1][0]) * 0.46f, (tips[i][1] + tips[i + 1][1]) * 0.5f + 0.1f, 0.02f);
            pen.quad(wrist, a, mid, b, membrane, 0.4f, i % 2 == 0 ? 1f : 0.75f);
        }
        pen.quad(wrist, w.at(0.55f, -0.55f, 0), root, elbow, membrane, 0.4f, 0.65f);
        pen.crystal(wrist, new Vector3f(0, 0.2f * s, 0), 0.035f * s, 0xFFFFFF, 0.9f);
    }

    private static void butterfly(Pen pen, Wing w, int inner, int outer) {
        float[][] upper = {{0.35f, 0.55f}, {0.85f, 0.85f}, {1.35f, 0.75f}, {1.40f, 0.35f}, {0.95f, 0.05f}, {0.05f, 0f}};
        float[][] lower = {{0.60f, -0.10f}, {0.95f, -0.40f}, {0.80f, -0.80f}, {0.40f, -0.70f}, {0.15f, -0.35f}, {0.05f, 0f}};
        for (float[][] lobe : new float[][][]{upper, lower}) {
            Vector3f root = w.at(0.05f, 0, 0), prev = root;
            int i = 0;
            for (float[] p : lobe) {
                Vector3f next = w.at(p[0], p[1], 0);
                int color = Ui.mix(0xFF000000 | inner, 0xFF000000 | outer, i++ / 5f);
                pen.quad(root, prev, next, root, color, 0.32f, 1f);
                pen.beam(prev, next, 0.022f, 0.022f, color, 0.95f);
                pen.beam(root, next, 0.010f, 0.004f, color, 0.6f);
                pen.spin(w.at(p[0] * 0.78f, p[1] * 0.78f, 0), 0.045f, 0.03f, phase, 0xFFFFFF, 0.85f);
                prev = next;
            }
        }
    }

    /** Floating energy swords, fanned out without touching the back. */
    private static void blades(Pen pen, Wing w, float s, int inner, int outer) {
        for (int i = 0; i < 5; i++) {
            float a = 0.95f - i * 0.42f, bob = 0.05f * Mth.sin(phase * 1.2f - i * 0.9f);
            float cu = Mth.cos(a), cv = Mth.sin(a), len = 1.15f - i * 0.11f;
            Vector3f from = w.at(cu * 0.32f, cv * 0.32f + bob, 0), to = w.at(cu * (0.32f + len), cv * (0.32f + len) + bob, 0);
            pen.blade(from, to, 0.085f * s, 0.025f * s, Ui.mix(0xFF000000 | inner, 0xFF000000 | outer, i / 4f), 0.8f);
            pen.beam(from, to, 0.012f, 0.002f, 0xFFFFFF, 0.9f);
            pen.spin(from, 0.07f, 0.045f, phase, outer, 0.9f);
        }
    }

    /** Point on the bone chain, k from 0 (shoulder) to 1 (tip). */
    private static float[] along(float[][] bone, float k) {
        float s = k * (bone.length - 1);
        int i = Math.min((int) s, bone.length - 2);
        float f = s - i;
        return new float[]{Mth.lerp(f, bone[i][0], bone[i + 1][0]), Mth.lerp(f, bone[i][1], bone[i + 1][1])};
    }

    /** Turns wing coordinates into world space; the outer part lags behind the flap. */
    private record Wing(Vector3f feet, Vector3f back, Vector3f right, int side, float amp, boolean crouch, float scale) {
        Vector3f at(float u, float v, float depth) {
            float flap = 0.45f + amp * Mth.sin(phase - u * 0.9f);
            float out = 0.07f + Mth.cos(flap) * u * scale;
            float behind = 0.17f + (crouch ? 0.12f : 0) + Mth.sin(flap) * u * scale + depth;
            float up = (crouch ? 1.05f : 1.30f) + v * scale + amp * 0.12f * u * Mth.sin(phase - u * 1.4f + 1.2f);
            return new Vector3f(feet).add(0, up, 0)
                .add(new Vector3f(right).mul(out * side))
                .add(new Vector3f(back).mul(behind));
        }
    }

    // ---------------------------------------------------------------- pets

    private static Vec3 petPos;
    private static float petYaw, idle;
    private static long happy;

    /** The pet drifts towards a spot behind the right shoulder and looks where it is going. */
    private static Vec3 follow(Vec3 owner, float yaw, float dt) {
        double rad = Math.toRadians(yaw);
        Vec3 goal = owner.add(-Math.cos(rad) * 1.2 + Math.sin(rad) * 0.6, 0, -Math.sin(rad) * 1.2 - Math.cos(rad) * 0.6);
        if (petPos == null || petPos.distanceTo(goal) > 12) petPos = goal;
        Vec3 next = petPos.lerp(goal, 1 - Math.exp(-dt * 5));
        boolean moving = next.distanceTo(petPos) > dt * 0.4;
        float want = moving ? (float) Math.toDegrees(Math.atan2(-(next.x - petPos.x), next.z - petPos.z)) : yaw;
        petYaw = Mth.rotLerp(Math.min(1, dt * 8), petYaw, want);
        petPos = next;
        idle = moving ? 0 : idle + dt;
        return petPos;
    }

    private static void pet(Pen pen, Vector3f at, float yaw, long now) {
        float t = now / 1000f, cheer = (now - happy) / 1200f;
        Vector3f base = new Vector3f(at);
        if (cheer < 1) { // jumps, spins and throws stars after a kill
            base.add(0, Math.abs(Mth.sin(cheer * Mth.PI * 2)) * 0.45f, 0);
            yaw += cheer * 720;
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6 + t * 4;
                pen.spin(new Vector3f(at).add(Mth.cos(a) * 0.5f, 0.5f + cheer, Mth.sin(a) * 0.5f), 0.07f, 0.045f, t * 6, 0xFF5FA2, 1 - cheer);
            }
        }
        float rad = (float) Math.toRadians(yaw);
        Model m = new Model(pen, base, new Vector3f(-Mth.cos(rad), 0, -Mth.sin(rad)), new Vector3f(-Mth.sin(rad), 0, Mth.cos(rad)));
        boolean eyes = t % 3.4f > 0.15f, sit = idle > 4 && cheer >= 1;
        float swing = sit ? 0 : Mth.sin(t * 9) * 0.07f;
        switch (Mod.PET.level) {
            case 0 -> { // dragon: neck, jaw, legs, two-joint wings, breathes fire
                float y = 1.1f + Mth.sin(t * 3) * 0.12f, flap = Mth.sin(t * 8), breath = t % 4;
                m.box(0, y, 0, .14f, .12f, .2f, 0x8E3DFF);
                m.box(0, y - .09f, .02f, .1f, .04f, .16f, 0xFFD58A);
                m.box(0, y + .1f, .22f, .08f, .08f, .08f, 0x9B4DFF);
                m.box(0, y + .2f, .32f, .13f, .1f, .11f, 0xB77BFF);
                m.box(0, y + .17f, .46f, .08f, .045f, .08f, 0xC08CFF);
                m.box(0, y + .1f - (breath < .8f ? .04f : 0), .43f, .07f, .025f, .07f, 0x7A2CE0);
                for (int s = -1; s <= 1; s += 2) {
                    if (eyes) m.box(s * .075f, y + .24f, .44f, .025f, .025f, .01f, 0xFFF04A);
                    pen.blade(m.at(s * .07f, y + .29f, .28f), m.at(s * .14f, y + .5f, .12f), .035f, .035f, 0xFFD54A, 1f);
                    m.box(s * .1f, y - .15f, .1f, .035f, .06f, .045f, 0x7A2CE0);
                    m.box(s * .1f, y - .15f, -.12f, .045f, .07f, .06f, 0x7A2CE0);
                    Vector3f root = m.at(s * .12f, y + .08f, 0), mid = m.at(s * .45f, y + .2f + flap * .16f, .02f);
                    Vector3f tip = m.at(s * .8f, y + .08f + flap * .38f, -.1f), back = m.at(s * .1f, y - .02f, -.16f);
                    pen.quad(root, mid, m.at(s * .4f, y - .08f + flap * .1f, -.24f), back, 0xFF4D8D, .6f, 1f);
                    pen.quad(mid, tip, m.at(s * .55f, y - .1f + flap * .22f, -.28f), m.at(s * .4f, y - .08f + flap * .1f, -.24f), 0xD93DA0, .6f, 1f);
                    pen.beam(root, mid, .028f, .02f, 0xFFB3D1, 1f);
                    pen.beam(mid, tip, .02f, .005f, 0xFFB3D1, 1f);
                }
                for (int i = 1; i <= 6; i++)
                    m.box(Mth.sin(t * 4 - i * .7f) * .035f * i, y - .02f * i, -.19f - i * .09f, .095f - i * .012f, .085f - i * .011f, .055f, i % 2 == 0 ? 0xB77BFF : 0x8E3DFF);
                if (breath < .8f)
                    for (int i = 0; i < 8; i++) {
                        float k = (breath * 2 + i / 8f) % 1f;
                        pen.spin(m.at(Mth.sin(i * 2.1f) * k * .14f, y + .13f + Mth.cos(i * 1.7f) * k * .1f, .55f + k * .55f), .04f + k * .04f, .03f + k * .03f, t * 9, Ui.mix(0xFFFFE04A, 0xFFFF2A00, k), 1 - k);
                    }
            }
            case 1, 5 -> { // fox and cat: walk, sit down when you stand still
                boolean cat = Mod.PET.level == 5;
                int fur = cat ? 0xC9CEDD : 0xFF7A1F, light = cat ? 0xFFFFFF : 0xFFF1DD, dark = cat ? 0x8D93A8 : 0xC9560F;
                float low = sit ? -.08f : Math.abs(swing) * .3f, lift = sit ? .08f : 0;
                m.box(0, .34f + low, -.04f, .13f, .12f, .2f, fur);
                m.box(0, .37f + low + lift, .13f, .12f, .13f, .09f, light);
                m.box(0, .55f + low + lift, .28f, .15f, .12f, .12f, fur);
                m.box(0, .5f + low + lift, .43f, .065f, .045f, .045f, light);
                m.box(0, .53f + low + lift, .48f, .022f, .018f, .012f, 0xFF4DA6);
                for (int s = -1; s <= 1; s += 2) {
                    if (eyes) m.box(s * .07f, .59f + low + lift, .41f, .028f, .03f, .01f, cat ? 0x35E07A : 0x7DF9FF);
                    float twitch = t % 2.7f < .2f && s > 0 ? .05f : 0;
                    pen.blade(m.at(s * .1f, .65f + low + lift, .26f), m.at(s * (.14f + twitch), .88f + low + lift, .26f), .06f, .03f, dark, 1f);
                    m.box(s * .08f, .11f, .13f + swing * s, .04f, .11f, .04f, dark);
                    m.box(s * .1f, sit ? .07f : .11f, -.16f - swing * s, .045f, sit ? .07f : .11f, sit ? .09f : .04f, dark);
                }
                Vector3f prev = m.at(0, .38f + low, -.22f);
                for (int i = 1; i <= 5; i++) {
                    float k = i / 5f;
                    Vector3f next = m.at(Mth.sin(t * 4 - k * 2) * .18f * k, .38f + low + k * (cat ? .45f : .28f), -.22f - k * (cat ? .26f : .45f));
                    float r = cat ? .035f : .05f + Mth.sin(k * 2.8f) * .07f;
                    pen.beam(prev, next, r, cat ? .03f : .05f + Mth.sin(k * 2.8f + .5f) * .05f, i == 5 ? light : fur, 1f);
                    prev = next;
                }
            }
            case 2 -> { // ghost with a lantern
                float y = .9f + Mth.sin(t * 2.5f) * .15f;
                m.box(0, y + .14f, 0, .16f, .14f, .14f, 0xBFEFFF);
                m.box(0, y - .06f, 0, .19f, .07f, .16f, 0x9BD8FF);
                for (int i = -1; i <= 1; i++)
                    pen.blade(m.at(i * .12f, y - .1f, 0), m.at(i * .14f + Mth.sin(t * 6 + i) * .05f, y - .4f, -.14f), .06f, .1f, 0x7AC8FF, .7f);
                for (int s = -1; s <= 1; s += 2) {
                    if (eyes) m.box(s * .06f, y + .17f, .15f, .03f, .045f, .01f, 0xFF4DA6);
                    pen.beam(m.at(s * .18f, y + .02f, 0), m.at(s * .3f, y + .08f + Mth.sin(t * 3 + s) * .06f, .1f), .035f, .02f, 0xBFEFFF, .9f);
                }
                pen.spin(m.at(.32f, y - .04f, .12f), .08f, .06f, t * 2, 0xFFB52E, 1f);
                pen.arcs(m.at(0, y + .4f, 0), .16f, .035f, t * 3, 0xFFD54A, 1f);
            }
            case 3 -> { // snowman that hops
                float y = sit ? 0 : Math.abs(Mth.sin(t * 5)) * .16f;
                m.box(0, y + .17f, 0, .2f, .17f, .2f, 0xDDEEFF);
                m.box(0, y + .47f, 0, .14f, .13f, .14f, 0xEEF6FF);
                m.box(0, y + .72f, 0, .11f, .11f, .11f, 0xFFFFFF);
                m.box(0, y + .605f, 0, .15f, .03f, .15f, 0x2FE06A);
                pen.blade(m.at(0, y + .71f, .11f), m.at(0, y + .7f, .3f), .03f, .03f, 0xFF8A1F, 1f);
                for (int s = -1; s <= 1; s += 2) {
                    if (eyes) m.box(s * .045f, y + .76f, .12f, .018f, .018f, .01f, 0x2244FF);
                    pen.beam(m.at(s * .14f, y + .5f, 0), m.at(s * .38f, y + .62f + Mth.sin(t * 5 + s) * .08f, 0), .02f, .012f, 0xC98A4B, 1f);
                }
                pen.blade(m.at(0, y + .82f, 0), m.at(Mth.sin(t * 4) * .1f, y + 1.14f, -.06f), .11f, .11f, 0xFF3B50, 1f);
                pen.spin(m.at(Mth.sin(t * 4) * .1f, y + 1.15f, -.06f), .05f, .05f, t * 4, 0xFFFFFF, 1f);
            }
            default -> { // phoenix chick with a burning tail
                float y = 1.15f + Mth.sin(t * 3.5f) * .13f, flap = Mth.sin(t * 9);
                m.box(0, y, 0, .11f, .11f, .14f, 0xFF8A1F);
                m.box(0, y + .17f, .12f, .1f, .09f, .09f, 0xFFC233);
                pen.blade(m.at(0, y + .16f, .2f), m.at(0, y + .12f, .34f), .035f, .03f, 0xFF3B50, 1f);
                for (int s = -1; s <= 1; s += 2) {
                    if (eyes) m.box(s * .05f, y + .2f, .215f, .02f, .022f, .008f, 0x66F7FF);
                    for (int i = 0; i < 5; i++) {
                        float k = i / 4f;
                        pen.blade(m.at(s * .1f, y + .03f, .06f - i * .04f), m.at(s * (.62f - k * .22f), y + .1f + flap * .28f - k * .14f, -.05f - k * .3f), .055f, .018f, Ui.mix(0xFFFFD54A, 0xFFFF2A00, k), .9f);
                    }
                }
                for (int i = -1; i <= 1; i++) {
                    pen.blade(m.at(0, y + .26f, .08f), m.at(i * .08f, y + .46f, -.04f), .025f, .02f, 0xFF3B50, 1f);
                    pen.blade(m.at(0, y, -.12f), m.at(i * .2f + Mth.sin(t * 6 + i) * .06f, y - .28f, -.7f), .06f, .02f, 0xFF5A00, .85f);
                }
                for (int i = 0; i < 8; i++) {
                    float k = (t * 1.2f + i / 8f) % 1f;
                    pen.spin(m.at(Mth.sin(i * 2.4f) * .18f * k, y - .15f - k * .5f, -.45f - k * .3f), .03f, .02f, t * 8, 0xFFB52E, 1 - k);
                }
            }
        }
    }

    /** Local pet coordinates: x right, y up, z forward. */
    private record Model(Pen pen, Vector3f origin, Vector3f right, Vector3f front) {
        Vector3f at(float x, float y, float z) {
            return new Vector3f(origin).add(right.x * x + front.x * z, y, right.z * x + front.z * z);
        }

        void box(float x, float y, float z, float w, float h, float d, int color) {
            Vector3f[] c = new Vector3f[8];
            for (int i = 0; i < 8; i++) c[i] = at(x + ((i & 1) == 0 ? -w : w), y + ((i & 2) == 0 ? -h : h), z + ((i & 4) == 0 ? -d : d));
            int[][] faces = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}, {2, 3, 7, 6}, {0, 1, 5, 4}};
            float[] shade = {.7f, .9f, .6f, .75f, 1f, .45f};
            for (int i = 0; i < 6; i++) pen.quad(c[faces[i][0]], c[faces[i][1]], c[faces[i][2]], c[faces[i][3]], color, .85f, shade[i]);
        }
    }

    // ---------------------------------------------------------------- target marker

    private static void marker(Pen pen, Vector3f at, float height, float width, long now) {
        float t = now / 1000f;
        float y = (Mth.sin(t * 3) + 1) / 2 * height;
        float r = width * 0.95f;
        pen.arcs(new Vector3f(at).add(0, y, 0), r, 0.07f, t * 2.5f, Config.accent(0), 0.9f);
        pen.arcs(new Vector3f(at).add(0, height - y, 0), r * 0.8f, 0.05f, -t * 3f, Config.accent(0.6f), 0.7f);
        Vector3f gem = new Vector3f(at).add(0, height + 0.65f + 0.07f * Mth.sin(t * 4), 0);
        pen.spin(gem, 0.2f, 0.13f, t * 3, Config.accent(0.3f), 0.95f);
    }

    // ---------------------------------------------------------------- kill effects

    private static void lightning(Pen pen, Vector3f at, float t, long seed) {
        float fade = Math.max(0, 1 - t / LIFE);
        float hit = t < 1.1f ? t : t - 1.1f;
        if (hit < 0.6f) {
            Random r = new Random(seed + (long) (t * 14));
            Vector3f prev = new Vector3f(at);
            for (int i = 1; i <= 14; i++) {
                Vector3f next = new Vector3f(at).add((r.nextFloat() - 0.5f) * 1.1f, i * 0.9f, (r.nextFloat() - 0.5f) * 1.1f);
                float power = 1 - hit / 0.6f;
                pen.beam(prev, next, 0.05f, 0.05f, 0xFFFFFF, power);
                pen.beam(prev, next, 0.17f, 0.17f, Config.accent(i / 14f), power * 0.35f);
                if (i % 3 == 0) pen.beam(next, new Vector3f(next).add((r.nextFloat() - 0.5f) * 2.4f, -r.nextFloat(), (r.nextFloat() - 0.5f) * 2.4f),
                    0.03f, 0.005f, Config.accent(0), power);
                prev = next;
            }
        }
        for (int i = 0; i < 3; i++) {
            float k = t * 1.2f - i * 0.18f;
            if (k > 0 && k < 1) pen.ring(new Vector3f(at).add(0, 0.05f + i * 0.02f, 0), ease(k) * 4f, 0.25f * (1 - k), Config.accent(i * 0.3f), 1 - k);
        }
        Random r = new Random(seed);
        for (int i = 0; i < 24; i++) {
            float a = r.nextFloat() * Mth.TWO_PI, d = 0.3f + r.nextFloat() * 1.2f, sp = 0.6f + r.nextFloat() * 1.6f;
            pen.spin(new Vector3f(at).add(Mth.cos(a) * d, t * sp, Mth.sin(a) * d), 0.09f, 0.045f, t * 6 + i, Config.accent(i / 24f), fade);
        }
    }

    private static void crystals(Pen pen, Vector3f at, float t, long seed) {
        float fade = t < 1.6f ? 1 : Math.max(0, 1 - (t - 1.6f));
        float grow = ease(t / 0.35f), burst = ease((t - 0.9f) / 1.2f);
        Random r = new Random(seed);
        for (int i = 0; i < 16; i++) {
            float a = i * Mth.TWO_PI / 16 + r.nextFloat() * 0.3f;
            float len = (0.45f + r.nextFloat() * 0.8f) * grow;
            Vector3f out = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            Vector3f base = new Vector3f(at).add(new Vector3f(out).mul(0.55f + burst * 2.6f)).add(0, burst * (0.5f + r.nextFloat() * 2), 0);
            Vector3f axis = new Vector3f(out).mul(0.55f + burst).add(0, 1, 0).normalize().mul(len);
            pen.crystal(base, axis, len * 0.2f, Ui.mix(0xFF3AA8FF, 0xFFD8FAFF, r.nextFloat()), fade * 0.8f);
        }
        pen.spin(new Vector3f(at).add(0, 1.1f + t * 0.4f, 0), 0.9f * grow, 0.34f * grow, t * 2.5f, 0x9BE8FF, fade);
        if (t < 1) pen.ring(new Vector3f(at).add(0, 0.05f, 0), 0.4f + ease(t) * 3f, 0.2f * (1 - t), 0xC8F6FF, 1 - t);
    }

    private static void vortex(Pen pen, Vector3f at, float t) {
        float fade = Math.max(0, Math.min(1, (LIFE - t) / 0.7f));
        for (int strand = 0; strand < 3; strand++) {
            Vector3f prev = null;
            for (int i = 0; i < 36; i++) {
                float k = i / 35f;
                float a = strand * Mth.TWO_PI / 3 + k * 7f + t * 5f;
                float radius = (1.5f - k * 1.2f) * ease(t / 0.4f);
                Vector3f point = new Vector3f(at).add(Mth.cos(a) * radius, k * 3.4f * ease(t / 1.2f), Mth.sin(a) * radius);
                if (prev != null) pen.beam(prev, point, 0.06f * (1 - k) + 0.01f, 0.06f * (1 - k), Config.accent(k + strand * 0.3f), fade * 0.85f);
                prev = point;
            }
        }
        float rise = 1f + ease(t / LIFE) * 3.2f;
        Vector3f soul = new Vector3f(at).add(0, rise, 0);
        pen.spin(soul, 0.42f, 0.24f, t * 4, 0xFFFFFF, fade * 0.9f);
        pen.arcs(soul, 0.6f, 0.05f, t * 5, Config.accent(0), fade);
        for (int i = 0; i < 4; i++) {
            float k = (t * 0.9f + i * 0.25f) % 1f;
            pen.ring(new Vector3f(at).add(0, 0.05f + k * 0.4f, 0), (1 - k) * 2.2f, 0.09f, Config.accent(i * 0.25f), k * fade);
        }
    }

    /** Segments of the digits, bits: top, upper right, lower right, bottom, lower left, upper left, middle. */
    private static final int[] YEAR = {0b1011011, 0b0111111, 0b1011011, 0b0000111};
    private static final float[][] SEGMENTS = {
        {0, 1, 1, 1}, {1, 1, 1, .5f}, {1, .5f, 1, 0}, {0, 0, 1, 0}, {0, 0, 0, .5f}, {0, .5f, 0, 1}, {0, .5f, 1, .5f}};

    private static void newYear(Pen pen, Vector3f at, float t, long seed) {
        float fade = Math.max(0, Math.min(1, (LIFE - t) / 0.6f));
        float rise = ease(t / 0.9f);
        Vector3f top = new Vector3f(at).add(0, 0.8f + rise * 2.6f, 0);
        pen.star(top, 0.75f * rise, 0.32f * rise, 0.14f, t * 3.2f, 0xFFD54A, fade);

        Vector3f across = new Vector3f(-at.z, 0, at.x);
        if (across.lengthSquared() < 1e-4f) across.set(1, 0, 0);
        across.normalize().rotateY(Mth.sin(t * 3) * 0.35f).mul(1.4f);
        for (int d = 0; d < 4; d++)
            for (int s = 0; s < 7; s++) {
                if ((YEAR[d] >> s & 1) == 0) continue;
                float[] seg = SEGMENTS[s];
                Vector3f a = new Vector3f(at).add(0, 1.0f + seg[1] * 0.85f * rise, 0).add(new Vector3f(across).mul(-0.78f + d * 0.42f + seg[0] * 0.3f));
                Vector3f b = new Vector3f(at).add(0, 1.0f + seg[3] * 0.85f * rise, 0).add(new Vector3f(across).mul(-0.78f + d * 0.42f + seg[2] * 0.3f));
                pen.beam(a, b, 0.038f, 0.038f, d % 2 == 0 ? 0xFF3B50 : 0x35E07A, fade);
            }

        if (t > 0.9f) {
            float k = ease((t - 0.9f) / 1.3f), drop = (t - 0.9f) * (t - 0.9f) * 0.5f;
            int[] colors = {0xFF3B50, 0xFFD54A, 0x35E07A, 0x4AB8FF, 0xC86BFF};
            Random r = new Random(seed);
            for (int i = 0; i < 70; i++) {
                Vector3f dir = new Vector3f(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, r.nextFloat() - 0.5f).normalize();
                float reach = 1.6f + r.nextFloat() * 1.6f;
                Vector3f head = new Vector3f(top).add(new Vector3f(dir).mul(k * reach)).sub(0, drop, 0);
                Vector3f tail = new Vector3f(top).add(new Vector3f(dir).mul(Math.max(0, k - 0.16f) * reach)).sub(0, drop * 0.8f, 0);
                pen.beam(tail, head, 0.004f, 0.03f, colors[i % colors.length], fade);
            }
        }
        if (t < 1) pen.ring(new Vector3f(at).add(0, 0.05f, 0), ease(t) * 3f, 0.22f * (1 - t), 0xFFD54A, 1 - t);
    }

    private static void phoenix(Pen pen, Vector3f at, float t, long seed) {
        float fade = Math.max(0, Math.min(1, (LIFE - t) / 0.5f));
        float y = 0.6f + ease(t / LIFE) * 4.5f, flap = Mth.sin(t * 11) * 0.6f, spin = t * 0.6f;
        Vector3f body = new Vector3f(at).add(0, y, 0);
        Vector3f side = new Vector3f(Mth.cos(spin), 0, Mth.sin(spin)), back = new Vector3f(-side.z, 0, side.x);
        pen.blade(new Vector3f(body).sub(0, 0.45f, 0), new Vector3f(body).add(0, 0.65f, 0), 0.17f, 0.17f, 0xFFD36A, fade);
        for (int s = -1; s <= 1; s += 2)
            for (int i = 0; i < 9; i++) {
                float k = i / 8f;
                Vector3f root = new Vector3f(body).add(new Vector3f(side).mul(s * (0.15f + k * 1.7f))).add(0, 0.2f + flap * k, 0);
                Vector3f tip = new Vector3f(root).add(new Vector3f(side).mul(s * (0.3f + k * 0.8f)))
                    .add(0, -1.1f + k * 0.8f + flap * 0.3f, 0).add(new Vector3f(back).mul(0.5f));
                pen.blade(root, tip, 0.16f, 0.05f, Ui.mix(0xFFFF2A00, 0xFFFFC233, k), fade * 0.85f);
            }
        for (int i = -2; i <= 2; i++)
            pen.beam(new Vector3f(body).sub(0, 0.3f, 0),
                new Vector3f(body).add(i * 0.22f * side.x, -1.5f + 0.15f * Mth.sin(t * 8 + i), i * 0.22f * side.z),
                0.06f, 0.005f, 0xFF6A00, fade);
        Random r = new Random(seed);
        for (int i = 0; i < 40; i++) {
            float a = r.nextFloat() * Mth.TWO_PI, k = (t * 0.8f + r.nextFloat()) % 1f;
            pen.spin(new Vector3f(at).add(Mth.cos(a) * k, k * y, Mth.sin(a) * k), 0.07f, 0.035f, t * 7, 0xFF8A1F, (1 - k) * fade);
        }
    }

    private static void swords(Pen pen, Vector3f at, float t, long seed) {
        float fade = Math.max(0, Math.min(1, (LIFE - t) / 0.5f));
        for (int i = 0; i < 8; i++) {
            float local = t - i * 0.07f;
            if (local < 0) continue;
            float fall = Math.min(1, local / 0.45f), a = i * Mth.TWO_PI / 8;
            float y = (1 - fall * fall) * 7f, burst = ease((t - 1.7f) / 0.8f);
            Vector3f point = new Vector3f(at).add(Mth.cos(a) * (1.5f + burst * 2), y + burst * 1.5f, Mth.sin(a) * (1.5f + burst * 2));
            Vector3f guard = new Vector3f(point).add(0, 1.25f, 0), across = new Vector3f(-Mth.sin(a) * 0.28f, 0, Mth.cos(a) * 0.28f);
            pen.blade(guard, point, 0.11f, 0.03f, Config.accent(i / 8f), fade * 0.85f);
            pen.beam(new Vector3f(guard).sub(across), new Vector3f(guard).add(across), 0.04f, 0.04f, 0xFFD54A, fade);
            pen.beam(guard, new Vector3f(guard).add(0, 0.38f, 0), 0.035f, 0.035f, 0xFFFFFF, fade);
            if (fall >= 1 && local < 1.0f) {
                float k = (local - 0.45f) / 0.55f;
                pen.ring(new Vector3f(point).add(0, 0.05f, 0), k * 0.9f, 0.1f * (1 - k), Config.accent(i / 8f), 1 - k);
            }
        }
        if (t > 1.1f) {
            float k = ease((t - 1.1f) / 0.6f), power = Math.max(0, 1 - (t - 1.1f) / 1.4f);
            pen.beam(new Vector3f(at), new Vector3f(at).add(0, 6 * k, 0), 0.35f * power, 0.05f, Config.accent(0), power);
            pen.ring(new Vector3f(at).add(0, 0.08f, 0), k * 3.5f, 0.25f * power, 0xFFFFFF, power);
        }
    }

    /** A tilted vortex in the air that swallows debris and then bursts. */
    private static void portal(Pen pen, Vector3f at, float t, long seed) {
        float fade = Math.max(0, Math.min(1, (LIFE - t) / 0.4f));
        float open = ease(t / 0.4f) * (1 - ease((t - 1.8f) / 0.35f));
        Vector3f core = new Vector3f(at).add(0, 2.2f, 0);
        for (int i = 0; i < 6; i++)
            pen.arcs(new Vector3f(core).add(0, i * 0.035f, 0), (0.35f + i * 0.24f) * open, 0.08f,
                t * (7 - i), Ui.mix(0xFFFFFFFF, 0xFF7A2CFF, i / 5f), fade * open);
        pen.spin(core, 0.45f * open, 0.3f * open, -t * 5, 0xFFFFFF, fade);
        Random r = new Random(seed);
        for (int i = 0; i < 45; i++) {
            float a = r.nextFloat() * Mth.TWO_PI, k = (t * 0.7f + r.nextFloat()) % 1f;
            float radius = (1 - k) * 2.8f, a2 = a + k * 5;
            Vector3f p = new Vector3f(core).add(Mth.cos(a2) * radius, (i % 7 - 3) * 0.3f * (1 - k), Mth.sin(a2) * radius);
            pen.beam(p, new Vector3f(p).lerp(core, 0.18f), 0.03f, 0.003f, Config.accent(i / 45f), k * open);
        }
        if (t > 2.0f) {
            float k = ease((t - 2.0f) / 0.6f);
            for (int i = 0; i < 26; i++) {
                Vector3f d = new Vector3f(r.nextFloat() - 0.5f, r.nextFloat() - 0.5f, r.nextFloat() - 0.5f).normalize();
                pen.beam(new Vector3f(core).add(new Vector3f(d).mul(k * 1.5f)), new Vector3f(core).add(new Vector3f(d).mul(k * 3.5f)),
                    0.05f, 0.004f, 0xD8B4FF, 1 - k);
            }
        }
    }

    // ---------------------------------------------------------------- shapes

    /** Draws shaded solids with glowing quads, both faces, so they look right from any side. */
    record Pen(PoseStack.Pose pose, VertexConsumer buffer) {
        private static final float[] SHADE = {1f, 0.72f, 0.5f, 0.85f};

        void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color, float alpha, float shade) {
            int al = (int) (Math.max(0, Math.min(1, alpha)) * 210);
            if (al < 3) return;
            int rgb = (int) ((color >> 16 & 255) * shade) << 16 | (int) ((color >> 8 & 255) * shade) << 8 | (int) ((color & 255) * shade);
            int argb = al << 24 | rgb;
            Vector3f[] q = {a, b, c, d};
            for (int i = 0; i < 4; i++) buffer.addVertex(pose, q[i].x, q[i].y, q[i].z).setColor(argb);
            for (int i = 3; i >= 0; i--) buffer.addVertex(pose, q[i].x, q[i].y, q[i].z).setColor(argb);
        }

        /** Two unit vectors perpendicular to the axis. */
        private static Vector3f[] frame(Vector3f axis) {
            Vector3f dir = new Vector3f(axis).normalize();
            Vector3f helper = Math.abs(dir.y) > 0.9f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
            Vector3f u = new Vector3f(dir).cross(helper).normalize();
            return new Vector3f[]{u, new Vector3f(dir).cross(u)};
        }

        private static Vector3f[] square(Vector3f center, Vector3f u, Vector3f v, float w, float h) {
            return new Vector3f[]{
                new Vector3f(center).add(u.x * w, u.y * w, u.z * w), new Vector3f(center).add(v.x * h, v.y * h, v.z * h),
                new Vector3f(center).add(-u.x * w, -u.y * w, -u.z * w), new Vector3f(center).add(-v.x * h, -v.y * h, -v.z * h)};
        }

        void beam(Vector3f a, Vector3f b, float ra, float rb, int color, float alpha) {
            Vector3f axis = new Vector3f(b).sub(a);
            if (axis.lengthSquared() < 1e-6f) return;
            Vector3f[] f = frame(axis), s = square(a, f[0], f[1], ra, ra), e = square(b, f[0], f[1], rb, rb);
            for (int i = 0; i < 4; i++) quad(s[i], s[(i + 1) % 4], e[(i + 1) % 4], e[i], color, alpha, SHADE[i]);
        }

        /** Pointed solid from base to base + axis, widest at the given fraction. */
        private void gem(Vector3f base, Vector3f axis, float w, float h, float at, int color, float alpha) {
            Vector3f[] f = frame(axis), m = square(new Vector3f(base).add(new Vector3f(axis).mul(at)), f[0], f[1], w, h);
            Vector3f tip = new Vector3f(base).add(axis);
            for (int i = 0; i < 4; i++) {
                quad(base, m[i], m[(i + 1) % 4], base, color, alpha, SHADE[(i + 2) % 4]);
                quad(tip, m[i], m[(i + 1) % 4], tip, color, alpha, SHADE[i]);
            }
        }

        void crystal(Vector3f base, Vector3f axis, float radius, int color, float alpha) {
            gem(base, axis, radius, radius, 0.4f, color, alpha);
        }

        void blade(Vector3f root, Vector3f tip, float width, float thick, int color, float alpha) {
            gem(root, new Vector3f(tip).sub(root), width, thick, 0.45f, color, alpha);
        }

        /** Octahedron spinning around the vertical axis. */
        void spin(Vector3f center, float half, float radius, float angle, int color, float alpha) {
            Vector3f u = new Vector3f(Mth.cos(angle) * radius, 0, Mth.sin(angle) * radius), v = new Vector3f(-u.z, 0, u.x);
            Vector3f[] m = {new Vector3f(center).add(u), new Vector3f(center).add(v), new Vector3f(center).sub(u), new Vector3f(center).sub(v)};
            Vector3f top = new Vector3f(center).add(0, half, 0), low = new Vector3f(center).sub(0, half, 0);
            for (int i = 0; i < 4; i++) {
                quad(top, m[i], m[(i + 1) % 4], top, color, alpha, SHADE[i]);
                quad(low, m[i], m[(i + 1) % 4], low, color, alpha, SHADE[(i + 2) % 4]);
            }
        }

        private void arc(Vector3f c, float radius, float tube, float from, float to, int steps, int color, float alpha) {
            Vector3f prev = null;
            for (int i = 0; i <= steps; i++) {
                float a = from + (to - from) * i / steps;
                Vector3f next = new Vector3f(c).add(Mth.cos(a) * radius, 0, Mth.sin(a) * radius);
                if (prev != null) beam(prev, next, tube, tube, color, alpha);
                prev = next;
            }
        }

        void ring(Vector3f c, float radius, float tube, int color, float alpha) {
            if (tube > 0.002f) arc(c, radius, tube / 2, 0, Mth.TWO_PI, 32, color, alpha);
        }

        /** Three separate arcs, so rotation is visible. */
        void arcs(Vector3f c, float radius, float tube, float angle, int color, float alpha) {
            for (int i = 0; i < 3; i++) {
                float from = angle + i * Mth.TWO_PI / 3;
                arc(c, radius, tube / 2, from, from + 1.4f, 8, color, alpha);
            }
        }

        /** Extruded five-pointed star, standing upright and spinning. */
        void star(Vector3f c, float outer, float inner, float depth, float angle, int color, float alpha) {
            Vector3f right = new Vector3f(Mth.cos(angle), 0, Mth.sin(angle));
            Vector3f thick = new Vector3f(-right.z, 0, right.x).mul(depth);
            Vector3f[] p = new Vector3f[10];
            for (int i = 0; i < 10; i++) {
                float a = (float) (Math.PI / 2 + i * Math.PI / 5), r = i % 2 == 0 ? outer : inner;
                p[i] = new Vector3f(c).add(new Vector3f(right).mul(Mth.cos(a) * r)).add(0, Mth.sin(a) * r, 0);
            }
            Vector3f front = new Vector3f(c).add(thick), rear = new Vector3f(c).sub(thick);
            for (int i = 0; i < 10; i++) {
                Vector3f a = p[i], b = p[(i + 1) % 10];
                quad(front, a, b, front, color, alpha, i % 2 == 0 ? 1f : 0.7f);
                quad(rear, a, b, rear, color, alpha, i % 2 == 0 ? 0.7f : 1f);
            }
        }
    }
}
