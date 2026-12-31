package leviss;

import java.util.*;
import leviss.Config.Mod;
import leviss.mixin.AvatarAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * LevissVisuals users find each other through the unused 8th bit of the vanilla "skin parts" byte.
 * Every server already relays that byte to nearby players, so no extra backend is needed.
 */
public final class Badge {
    public static final int BIT = 0x80;
    private static final Set<UUID> SEEN = new HashSet<>();
    private static boolean sent = true;

    public static boolean enabled() { return Mod.BADGE.on; }

    static boolean has(Player p) {
        return (p.getEntityData().get(AvatarAccessor.leviss$parts()) & BIT) != 0;
    }

    static void tick(Minecraft mc) {
        if (sent != Mod.BADGE.on) {
            sent = Mod.BADGE.on;
            mc.options.broadcastOptions();
        }
        if (mc.level == null) { SEEN.clear(); return; }
        for (Player p : mc.level.players()) {
            if (has(p)) SEEN.add(p.getUUID());
            else SEEN.remove(p.getUUID());
        }
    }

    private static Component mark(Component name) {
        return Component.empty()
            .append(Component.literal("\u2726 ").withStyle(ChatFormatting.LIGHT_PURPLE))
            .append(name);
    }

    public static Component nametag(Player p, Component name) {
        return Mod.BADGE.on && has(p) ? mark(name) : name;
    }

    public static Component tab(UUID id, Component name) {
        return Mod.BADGE.on && SEEN.contains(id) ? mark(name) : name;
    }
}
