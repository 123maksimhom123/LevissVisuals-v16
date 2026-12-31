package leviss;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import leviss.Config.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

/** Every effect here is a client-side particle placed in the world. */
final class World {
    private static LivingEntity target;
    private static long targetTime;
    private static final Map<LivingEntity, Long> VICTIMS = new HashMap<>();
    static int combo;
    static long comboTime;
    static double reach;
    private static int ticks;
    private static boolean wasGround = true;
    private static double lastX, lastZ;

    static LivingEntity target() {
        boolean valid = target != null && target.isAlive() && target.level() == Minecraft.getInstance().level && System.currentTimeMillis() - targetTime < 4000;
        return valid ? target : null;
    }

    static void attack(Minecraft mc) {
        if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity e)) return;
        combo = e == target && System.currentTimeMillis() - comboTime < 3000 ? combo + 1 : 1;
        comboTime = System.currentTimeMillis();
        reach = mc.player.getEyePosition().distanceTo(hit.getLocation());
        target = e;
        VICTIMS.put(e, System.currentTimeMillis());
        Shop.add(Shop.Kind.HITS, 1);
        if (!mc.player.onGround() && mc.player.getDeltaMovement().y < 0) Shop.add(Shop.Kind.CRITS, 1);
        targetTime = Hud.lastHit = System.currentTimeMillis();
        if (!Mod.HITFX.on) return;
        var at = hit.getLocation();
        var r = ThreadLocalRandom.current();
        for (int i = 0; i < amount(16); i++)
            mc.level.addParticle(i % 2 == 0 ? dust(i / 16f, 1f) : ParticleTypes.ENCHANTED_HIT,
                at.x, at.y, at.z, r.nextDouble(-0.6, 0.6), r.nextDouble(-0.3, 0.6), r.nextDouble(-0.6, 0.6));
    }

    private static DustParticleOptions dust(float offset, float scale) {
        return new DustParticleOptions(Config.accent(offset) & 0xFFFFFF, scale * Config.size);
    }

    private static int amount(int base) {
        double v = base * Config.density * (Minecraft.getInstance().getFps() < 100 ? 0.4 : 1);
        return (int) v + (ThreadLocalRandom.current().nextDouble() < v % 1 ? 1 : 0);
    }

    private static void spawn(Minecraft mc, ParticleOptions type, double x, double y, double z) {
        mc.level.addParticle(type, x, y, z, 0, 0, 0);
    }

    /** Scatter particles in a box around the player, keeping the view in front of the eyes clear. */
    private static void around(Minecraft mc, ParticleOptions type, int base, double radius, double low, double high) {
        var p = mc.player;
        var r = ThreadLocalRandom.current();
        for (int i = 0; i < amount(base); i++) {
            double dx = r.nextDouble(-radius, radius), dz = r.nextDouble(-radius, radius);
            if (dx * dx + dz * dz < 4) continue;
            spawn(mc, type, p.getX() + dx, p.getY() + r.nextDouble(low, high), p.getZ() + dz);
        }
    }

    static void tick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) return;
        ticks++;
        double x = p.getX(), y = p.getY(), z = p.getZ();

        if (Mod.SNOW.on) around(mc, ParticleTypes.SNOWFLAKE, 6, 12, 1, 8);
        if (Mod.SAKURA.on) around(mc, ParticleTypes.CHERRY_LEAVES, 4, 12, 2, 8);
        if (Mod.FIREFLIES.on) around(mc, ParticleTypes.FIREFLY, 2, 10, 0, 3);
        if (Mod.STARS.on) around(mc, ParticleTypes.END_ROD, 2, 14, 0, 9);

        boolean moved = Math.abs(x - lastX) + Math.abs(z - lastZ) > 0.05;
        if (Mod.TRAIL.on && moved)
            for (int i = 0; i < 3; i++) {
                double k = i / 3.0;
                spawn(mc, dust(i * 0.1f, 1.1f), x + (lastX - x) * k, y + 0.15, z + (lastZ - z) * k);
            }
        lastX = x; lastZ = z;

        boolean ground = p.onGround();
        if (Mod.JUMPCIRCLE.on && ground != wasGround && !p.isInWater() && !p.getAbilities().flying)
            Fx3D.wave(p.position());
        wasGround = ground;

        if (p.hurtTime > 0) combo = 0;
        VICTIMS.entrySet().removeIf(v -> {
            LivingEntity e = v.getKey();
            if (e.level() != mc.level || System.currentTimeMillis() - v.getValue() > 4000) return true;
            if (!e.isDeadOrDying()) return false;
            Shop.add(e instanceof Player ? Shop.Kind.PLAYERS : Shop.Kind.MOBS, 1);
            if (Mod.KILLFX.on && (e instanceof Player || Mod.KILLMOBS.on)) Fx3D.kill(mc, e.position());
            return true;
        });

        Visuals.tick(mc);
    }
}
