package leviss;

import leviss.Config.Mod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Helpers and Full Bright. */
final class Extra {
    private static BlockPos death, way;
    private static Object deathDim, wayDim;
    private static int row;

    static void tick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) return;
        var night = p.getEffect(MobEffects.NIGHT_VISION);
        if (Mod.FULLBRIGHT.on) {
            if (night == null) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
        } else if (night != null && night.isInfiniteDuration() && !night.showIcon()) p.removeEffect(MobEffects.NIGHT_VISION);

        if (p.isDeadOrDying()) { death = p.blockPosition(); deathDim = mc.level.dimension(); }
        if (!Mod.WAYPOINT.on) way = null;
        else if (way == null) { way = p.blockPosition(); wayDim = mc.level.dimension(); }

    }

    private static void chip(GuiGraphics g, Minecraft mc, String id, String text) {
        Hud.chip(g, mc, id, text, g.guiWidth() / 2 - 60, g.guiHeight() / 2 + 66 - row);
        row -= 19;
    }

    private static String route(Minecraft mc, BlockPos to) {
        var p = mc.player;
        double dx = to.getX() + 0.5 - p.getX(), dz = to.getZ() + 0.5 - p.getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)) - p.getYRot();
        int dir = Math.floorMod(Math.round(yaw / 45), 8);
        return "\u2191\u2197\u2192\u2198\u2193\u2199\u2190\u2196".charAt(dir) + " " + (int) Math.sqrt(dx * dx + dz * dz)
            + "m (" + to.getX() + " " + to.getY() + " " + to.getZ() + ")";
    }

    static void render(GuiGraphics g, Minecraft mc, int w, int h) {
        var p = mc.player;
        row = 0;
        if (Mod.DURA.on)
            for (var slot : net.minecraft.world.entity.EquipmentSlot.values()) {
                ItemStack s = p.getItemBySlot(slot);
                int left = s.getMaxDamage() - s.getDamageValue();
                if (s.isDamageableItem() && left < s.getMaxDamage() / 10)
                    chip(g, mc, "dura" + slot.name(), "\u26a0 " + s.getHoverName().getString() + ": " + left);
            }
        if (Mod.TOTEM.on && !p.getOffhandItem().is(Items.TOTEM_OF_UNDYING)
                && p.getInventory().contains(new ItemStack(Items.TOTEM_OF_UNDYING)))
            chip(g, mc, "totem", "\u26a0 Візьми тотем!");
        if (Mod.FOOD.on && p.getFoodData().getFoodLevel() <= 6) chip(g, mc, "food", "\u26a0 Поїж!");
        long day = mc.level.getLevelData().getDayTime() % 24000;
        if (Mod.NIGHT.on && day > 11500 && day < 13000) chip(g, mc, "night", "Скоро ніч");
        if (Mod.DEATH.on && death != null && deathDim == mc.level.dimension()) chip(g, mc, "death", "Смерть " + route(mc, death));
        if (way != null && wayDim == mc.level.dimension()) chip(g, mc, "way", "Мітка " + route(mc, way));
        if (Mod.NETHER.on) {
            boolean nether = mc.level.dimension() == Level.NETHER;
            double k = nether ? 8 : 0.125;
            chip(g, mc, "nether", (nether ? "Світ: " : "Незер: ") + (int) Math.floor(p.getX() * k) + " " + (int) Math.floor(p.getZ() * k));
        }
        if (Mod.SLOTS.on) {
            int free = 0;
            for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) free++;
            chip(g, mc, "slots", "Вільно слотів: " + free);
        }
        if (Mod.BLOCK.on && mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK)
            chip(g, mc, "block", mc.level.getBlockState(hit.getBlockPos()).getBlock().getName().getString());
    }
}
