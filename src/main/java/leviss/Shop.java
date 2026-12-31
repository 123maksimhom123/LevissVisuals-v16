package leviss;

import java.util.*;
import leviss.Config.Mod;
import net.minecraft.client.Minecraft;

/** Client-side market: crystals come from quests and are spent on cosmetics. */
final class Shop {
    enum Tab {
        WINGS("Крила"), PETS("Пети"), SWORDS("Мечі"), KILL("Ефекти"), MODS("Моди"), QUESTS("Квести");
        final String title;
        Tab(String t) { title = t; }
    }

    /** level is the style index of the module, or -1 when the whole module is sold. */
    record Item(Tab tab, Mod mod, int level, int price) {
        String id() { return mod.name() + ":" + level; }
        String title() { return level < 0 ? mod.title : mod.levels[level]; }
    }

    enum Kind { PLAYERS, MOBS, MINE, ORES, WOOD, WALK, HITS, CRITS, JUMPS, PLAY }

    static final class Quest {
        final Kind kind;
        final String title;
        final int goal, reward;
        int progress;
        Quest(Kind k, String t, int g, int r) { kind = k; title = t; goal = g; reward = r; }
        Quest copy() { return new Quest(kind, title, goal, reward); }
    }

    private static Quest q(Kind k, String t, int g, int r) { return new Quest(k, t, g, r); }

    private static final List<Quest> DAILY_POOL = List.of(
        q(Kind.PLAYERS, "Вбий 3 гравців", 3, 70), q(Kind.PLAYERS, "Вбий 7 гравців", 7, 140),
        q(Kind.MOBS, "Вбий 10 мобів", 10, 40), q(Kind.MOBS, "Вбий 30 мобів", 30, 90),
        q(Kind.MINE, "Добудь 64 блоки", 64, 30), q(Kind.MINE, "Добудь 256 блоків", 256, 80),
        q(Kind.ORES, "Добудь 8 руд", 8, 50), q(Kind.ORES, "Добудь 24 руди", 24, 110),
        q(Kind.WOOD, "Зрубай 32 колоди", 32, 40), q(Kind.WALK, "Пройди 1000 блоків", 1000, 30),
        q(Kind.WALK, "Пройди 3000 блоків", 3000, 70), q(Kind.HITS, "Зроби 100 ударів", 100, 40),
        q(Kind.CRITS, "Зроби 25 критів", 25, 50), q(Kind.JUMPS, "Стрибни 200 разів", 200, 25),
        q(Kind.PLAY, "Пограй 15 хвилин", 900, 40), q(Kind.PLAY, "Пограй 45 хвилин", 2700, 100));
    private static final List<Quest> WEEKLY_POOL = List.of(
        q(Kind.PLAYERS, "Тиждень: 50 гравців", 50, 600), q(Kind.MOBS, "Тиждень: 300 мобів", 300, 450),
        q(Kind.MINE, "Тиждень: 3000 блоків", 3000, 450), q(Kind.ORES, "Тиждень: 200 руд", 200, 550),
        q(Kind.WALK, "Тиждень: 25000 блоків", 25000, 350), q(Kind.HITS, "Тиждень: 1500 ударів", 1500, 400),
        q(Kind.PLAY, "Тиждень: 6 годин гри", 21600, 500));

    static final List<Quest> DAILY = new ArrayList<>(), WEEKLY = new ArrayList<>();
    private static long day = -1, week = -1;

    /** New quests every day at midnight, weekly ones every Monday. */
    static void roll() {
        long today = java.time.LocalDate.now().toEpochDay(), thisWeek = Math.floorDiv(today + 3, 7);
        if (today != day) { day = today; pick(DAILY, DAILY_POOL, 6, today); }
        if (thisWeek != week) { week = thisWeek; pick(WEEKLY, WEEKLY_POOL, 3, thisWeek * 31); }
    }

    private static void pick(List<Quest> into, List<Quest> pool, int count, long seed) {
        List<Quest> mixed = new ArrayList<>(pool);
        Collections.shuffle(mixed, new Random(seed * 0x9E3779B97F4A7C15L));
        into.clear();
        Set<Kind> used = new HashSet<>();
        for (Quest q : mixed)
            if (into.size() < count && used.add(q.kind)) into.add(q.copy());
    }

    static String resetText() {
        var now = java.time.LocalDateTime.now();
        long min = java.time.Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).toMinutes();
        return "Нові денні через " + min / 60 + " г " + min % 60 + " хв, тижневі через " + (8 - now.getDayOfWeek().getValue()) + " д";
    }

    static final List<Item> ITEMS = new ArrayList<>();
    private static final Set<String> OWNED = new HashSet<>();
    static int crystals = 150;

    private static void styles(Tab tab, Mod mod, int first, int... prices) {
        for (int i = 0; i < prices.length; i++) ITEMS.add(new Item(tab, mod, first + i, prices[i]));
    }

    static {
        // wings: Theme is free; kill effects: Random and Lightning are free
        styles(Tab.WINGS, Mod.WINGS, 1, 150, 150, 200, 250, 350, 300, 400);
        styles(Tab.PETS, Mod.PET, 0, 200, 300, 350, 500, 700, 450);
        styles(Tab.SWORDS, Mod.SWORDSKIN, 0, 250, 300, 400, 500, 450, 600);
        styles(Tab.KILL, Mod.KILLFX, 2, 200, 200, 300, 400, 400, 500);
        for (Mod m : new Mod[]{Mod.TRAIL, Mod.SAKURA, Mod.FIREFLIES}) ITEMS.add(new Item(Tab.MODS, m, -1, 80));
        for (Mod m : new Mod[]{Mod.SKY, Mod.SWORDTRAIL, Mod.HITCOLOR}) ITEMS.add(new Item(Tab.MODS, m, -1, 150));
    }

    private static Item find(Mod m, int level) {
        for (Item i : ITEMS) if (i.mod == m && i.level == level) return i;
        return null;
    }

    static boolean owns(Item i) { return OWNED.contains(i.id()); }

    /** True when this style (or -1 for the module itself) can be used. */
    static boolean unlocked(Mod m, int level) {
        Item i = find(m, level);
        return i == null || owns(i);
    }

    static boolean locked(Mod m) {
        if (!unlocked(m, -1)) return true;
        if (m.levels.length == 0) return false;
        for (int i = 0; i < m.levels.length; i++) if (unlocked(m, i)) return false;
        return true;
    }

    static void nextLevel(Mod m) {
        for (int i = 1; i <= m.levels.length; i++) {
            int next = (m.level + i) % m.levels.length;
            if (unlocked(m, next)) { m.level = next; return; }
        }
    }

    /** Switches off anything that is not owned (old configs, hotkeys). */
    static void enforce() {
        for (Mod m : Mod.values()) {
            if (locked(m)) m.on = false;
            else if (m.levels.length > 0 && !unlocked(m, m.level)) nextLevel(m);
        }
    }

    static boolean buy(Item i) {
        if (owns(i) || crystals < i.price) return false;
        crystals -= i.price;
        OWNED.add(i.id());
        equip(i);
        return true;
    }

    static void equip(Item i) {
        if (i.level >= 0) i.mod.level = i.level;
        i.mod.on = true;
        Config.save();
    }

    static void add(Kind kind, int amount) {
        roll();
        for (List<Quest> list : List.of(DAILY, WEEKLY))
            for (Quest q : list) {
                if (q.kind != kind || q.progress >= q.goal) continue;
                q.progress = Math.min(q.goal, q.progress + amount);
                if (q.progress < q.goal) continue;
                crystals += q.reward;
                Hud.message("Квест виконано: " + q.title + "  +" + q.reward + " \u25c6");
                Config.save();
            }
    }

    private static double lastX, lastZ, walked;
    private static boolean wasGround;
    private static int ticks;

    static void tick(Minecraft mc) {
        enforce();
        var p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) return;
        double step = Math.hypot(p.getX() - lastX, p.getZ() - lastZ);
        lastX = p.getX(); lastZ = p.getZ();
        if (step < 2 && p.onGround()) walked += step;
        if (walked >= 1) { add(Kind.WALK, (int) walked); walked %= 1; }
        if (wasGround && !p.onGround() && p.getDeltaMovement().y > 0.2) add(Kind.JUMPS, 1);
        wasGround = p.onGround();
        if (++ticks % 20 == 0) add(Kind.PLAY, 1);
        if (ticks % 600 == 0) Config.save();
    }

    static void save(Properties p) {
        p.setProperty("shop.crystals", String.valueOf(crystals));
        p.setProperty("shop.owned", String.join(",", OWNED));
        roll();
        p.setProperty("quest.day", String.valueOf(day));
        p.setProperty("quest.week", String.valueOf(week));
        for (int k = 0; k < DAILY.size(); k++) p.setProperty("quest.d" + k, String.valueOf(DAILY.get(k).progress));
        for (int k = 0; k < WEEKLY.size(); k++) p.setProperty("quest.w" + k, String.valueOf(WEEKLY.get(k).progress));
    }

    static void load(Properties p) {
        crystals = Integer.parseInt(p.getProperty("shop.crystals", "150"));
        OWNED.clear();
        for (String s : p.getProperty("shop.owned", "").split(",")) if (!s.isEmpty()) OWNED.add(s);
        day = week = -1;
        roll();
        if (p.getProperty("quest.day", "").equals(String.valueOf(day)))
            for (int k = 0; k < DAILY.size(); k++) DAILY.get(k).progress = Integer.parseInt(p.getProperty("quest.d" + k, "0"));
        if (p.getProperty("quest.week", "").equals(String.valueOf(week)))
            for (int k = 0; k < WEEKLY.size(); k++) WEEKLY.get(k).progress = Integer.parseInt(p.getProperty("quest.w" + k, "0"));
    }
}
