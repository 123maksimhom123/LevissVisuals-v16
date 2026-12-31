package leviss;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public enum Cat {
        ACTIVE("\u2605 Активні"), HUD("HUD"), COMBAT("Combat"), ACCESSORIES("Аксесуари"), WORLD("World"),
        SCREEN("Screen"), SHADERS("Shaders"), HELPERS("Helpers"), MISC("Misc");
        final String title;
        Cat(String t) { title = t; }
    }

    public enum Mod {
        WATERMARK(Cat.HUD, "Watermark", "Плашка з FPS, пінгом і часом", true),
        MODLIST(Cat.HUD, "Module List", "Список увімкнених модулів", true),
        COORDS(Cat.HUD, "Coordinates", "Координати і напрямок", true),
        BIOME(Cat.HUD, "Biome", "Поточний біом", false),
        SPEED(Cat.HUD, "Speed", "Швидкість у блоках за секунду", false),
        WORLDTIME(Cat.HUD, "World Time", "Ігровий час", false),
        COMPASS(Cat.HUD, "Compass", "Плавна стрічка компаса", false),
        POTIONS(Cat.HUD, "Potions", "Активні ефекти з таймерами", true),
        NOTIFY(Cat.HUD, "Notifications", "Сповіщення про вмикання", true),
        KILLFX(Cat.COMBAT, "Kill Effect 3D", "3D анімація вбивства. ПКМ: стиль і показ", true, "Random", "Lightning", "Crystals", "Vortex", "2027", "Phoenix", "Swords", "Portal"),
        KILLMOBS(Cat.COMBAT, "Kill FX on Mobs", "Ефект також на мобах", false),
        TARGETHUD(Cat.COMBAT, "Target HUD", "Картка цілі з анімованим HP", true),
        TARGETRING(Cat.COMBAT, "Target Mark 3D", "3D кільця й кристал над ціллю", true),
        HITFX(Cat.COMBAT, "Hit Particles", "Іскри в місці удару", true),
        HITMARK(Cat.COMBAT, "Hit Marker", "Маркер влучання на прицілі", false),
        HITCOLOR(Cat.COMBAT, "Hit Color", "Колір спалаху шкоди. ПКМ: колір", false, "Theme", "Green", "Blue", "Yellow", "White"),
        ARMOR(Cat.COMBAT, "Armor HUD", "Броня та її міцність", true),
        ITEMS(Cat.COMBAT, "Item Counter", "Тотеми, яблука, перли, стріли", false),
        COOLDOWN(Cat.COMBAT, "Attack Cooldown", "Смужка перезарядки удару", false),
        LOWHP(Cat.COMBAT, "Low HP", "Пульсація країв при малому HP", true),
        COMBO(Cat.COMBAT, "Combo Counter", "Серія ударів", false),
        REACH(Cat.COMBAT, "Reach Display", "Дистанція останнього удару", false),
        WINGS(Cat.ACCESSORIES, "3D Wings", "Крила (F5). ПКМ: стиль", true, "Theme", "Angel", "Ice", "Fire", "Galaxy", "Dragon", "Butterfly", "Blades"),
        PET(Cat.ACCESSORIES, "3D Pet", "Улюбленець поруч. ПКМ: вигляд", false, "Dragon", "Fox", "Ghost", "Snowman", "Phoenix", "Cat"),
        SWORDSKIN(Cat.ACCESSORIES, "3D Sword Skin", "Скін меча від 1-ї особи. ПКМ: вигляд", false, "Plasma", "Frost", "Inferno", "Galaxy", "Candy", "Thunder"),
        JUMPCIRCLE(Cat.WORLD, "Jump Wave 3D", "3D хвиля при стрибку та приземленні", true),
        TRAIL(Cat.WORLD, "Trail", "Кольоровий слід за гравцем", false),
        SNOW(Cat.WORLD, "Snow", "Сніг навколо тебе у світі", false),
        STARS(Cat.WORLD, "Stars", "Сяючі іскри в повітрі", false),
        FIREFLIES(Cat.WORLD, "Fireflies", "Світлячки біля землі", false),
        SAKURA(Cat.WORLD, "Sakura", "Пелюстки вишні у світі", false),
        SKY(Cat.WORLD, "Custom Sky", "Небо. ПКМ: стиль", false, "Purple", "Starry", "Aurora"),
        FOG(Cat.WORLD, "Custom Fog", "Туман під тему. ПКМ: густота", false, "Light", "Mid", "Thick"),
        TIME(Cat.WORLD, "Time Changer", "Час тільки для тебе. ПКМ: вибір", false, "Sunset", "Night", "Day"),
        WEATHER(Cat.WORLD, "Weather", "Погода тільки для тебе. ПКМ: вибір", false, "Clear", "Rain", "Snow"),
        OUTLINE(Cat.WORLD, "Block Outline", "Веселкова рамка на блоці", false),
        ITEMPHYS(Cat.WORLD, "Item Physics", "Предмети лежать на землі", false),
        CROSSHAIR(Cat.SCREEN, "Crosshair", "Власний плавний приціл", false),
        VIGNETTE(Cat.SCREEN, "Vignette", "М’яке затемнення країв", false),
        CINEMA(Cat.SCREEN, "Cinema Bars", "Кінематографічні смуги", false),
        HOTBAR(Cat.SCREEN, "Neon Hotbar", "Неонова лінія над хотбаром", false),
        RAINBOW(Cat.SCREEN, "Rainbow", "Веселковий акцент усього", false),
        ASPECT(Cat.SCREEN, "Aspect Ratio", "Розтяг картинки. ПКМ: формат", false, "4:3", "16:10", "5:4", "1:1", "21:9"),
        FULLBRIGHT(Cat.SCREEN, "Full Bright", "Світло в темряві (нічний зір лише в тебе)", false),
        VIEWMODEL(Cat.SCREEN, "View Model", "Рука й предмет. ПКМ: налаштувати", false),
        SWING(Cat.SCREEN, "Swing Anim", "Анімація удару. ПКМ: стиль", false, "Smooth", "Spin", "Push", "Slam"),
        SWORDTRAIL(Cat.SCREEN, "Sword Trail", "Кольорова дуга за мечем під час удару", false),
        LOWFIRE(Cat.SCREEN, "Low Fire", "Вогонь не закриває екран", false),
        TOTEMANIM(Cat.SCREEN, "Small Totem", "Менша анімація тотема. ПКМ: розмір", false, "Small", "Tiny"),
        MOTIONBLUR(Cat.SHADERS, "Motion Blur", "Розмиття в русі. ПКМ: сила", false, "Low", "Mid", "High"),
        SATURATION(Cat.SHADERS, "Saturation", "Соковиті кольори", false),
        NIGHTTINT(Cat.SHADERS, "Night Tint", "Синя нічна атмосфера", false),
        WARM(Cat.SHADERS, "Warm", "Теплі кольори заходу", false),
        COLD(Cat.SHADERS, "Cold", "Холодні крижані кольори", false),
        BLOOM(Cat.SHADERS, "Bloom", "М’яке сяйво яскравих місць", false),
        SHARPEN(Cat.SHADERS, "Sharpen", "Чіткіша картинка", false),
        DURA(Cat.HELPERS, "Durability Alert", "Попередить, коли річ майже зламана", true),
        TOTEM(Cat.HELPERS, "Totem Alert", "Тотем є, але не в лівій руці", true),
        FOOD(Cat.HELPERS, "Hunger Alert", "Нагадує поїсти", true),
        DEATH(Cat.HELPERS, "Death Point", "Де ти помер і скільки туди йти", true),
        WAYPOINT(Cat.HELPERS, "Waypoint", "Увімкни: запам’ятає це місце", false),
        NETHER(Cat.HELPERS, "Nether Coords", "Перерахунок координат Незер/світ", false),
        SLOTS(Cat.HELPERS, "Free Slots", "Вільні слоти інвентаря", false),
        BLOCK(Cat.HELPERS, "Block Info", "Назва блока в прицілі", false),
        NIGHT(Cat.HELPERS, "Night Alert", "Попередить, що скоро ніч", false),
        BADGE(Cat.MISC, "Leviss Badge", "Значок ✦ біля гравців з LevissVisuals", true),
        ZOOM(Cat.MISC, "Zoom", "Тримай C для наближення. ПКМ: сила", false, "x3", "x5", "x8"),
        FREELOOK(Cat.MISC, "Free Look", "Тримай Left Alt і крути камеру", true),
        SPRINT(Cat.MISC, "Toggle Sprint", "Постійний спринт", false),
        BOOST(Cat.MISC, "FPS Boost", "Полегшує графіку; вимкни, щоб повернути", false),
        KEYS(Cat.MISC, "Keystrokes", "WASD, миша, пробіл і CPS", false),
        NEAR(Cat.MISC, "Better Near", "Список видимих гравців поруч", false);

        final Cat cat;
        final String title, desc;
        final String[] levels;
        int level, key;
        boolean on, keyHeld;
        float anim, list;

        Mod(Cat cat, String title, String desc, boolean on, String... levels) {
            this.cat = cat; this.title = title; this.desc = desc; this.on = on; this.levels = levels;
        }
    }

    public static final String[] THEMES = {"Violet", "Ocean", "Crimson", "Mint", "Sunset", "Sakura", "2027", "Frost"};
    private static final int[][] COLORS = {
        {0xA855F7, 0x6366F1}, {0x38BDF8, 0x2563EB}, {0xF43F5E, 0xB91C1C},
        {0x34D399, 0x06B6D4}, {0xFB923C, 0xEC4899}, {0xF9A8D4, 0xC084FC},
        {0xFF4D5E, 0xFFD166}, {0xBAE6FD, 0x60A5FA}};

    static int theme = 0;
    static String boostBackup = "";
    static boolean sliceOwned;
    static int sliceStyle = 5;
    static float density = 1f, size = 1f, dim = 0.55f, wingSize = 1f, wingSpeed = 1f;
    /** View model: scale, x, y, z. */
    static final float[] VIEW = {1f, 0f, 0f, 0f};
    static final Map<String, int[]> POS = new HashMap<>();

    static int accent(float offset) {
        if (Mod.RAINBOW.on) {
            float hue = (System.currentTimeMillis() % 5000) / 5000f + offset * 0.3f;
            return 0xFF000000 | java.awt.Color.HSBtoRGB(hue % 1f, 0.65f, 1f);
        }
        float t = (float) (Math.sin(System.currentTimeMillis() / 700.0 + offset * 3) + 1) / 2;
        return 0xFF000000 | Ui.mix(COLORS[theme][0], COLORS[theme][1], t);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("levissvisuals.properties");
    }

    static void save() {
        Properties p = new Properties();
        for (Mod m : Mod.values()) {
            p.setProperty(m.name(), String.valueOf(m.on));
            if (m.levels.length > 0) p.setProperty("level." + m.name(), String.valueOf(m.level));
        }
        for (Mod m : Mod.values()) p.setProperty("key." + m.name(), String.valueOf(m.key));
        p.setProperty("boostBackup", boostBackup);
        p.setProperty("theme", String.valueOf(theme));
        p.setProperty("density", String.valueOf(density));
        p.setProperty("size", String.valueOf(size));
        p.setProperty("dim", String.valueOf(dim));
        p.setProperty("sliceStyle", String.valueOf(sliceStyle));
        p.setProperty("sliceOwned", String.valueOf(sliceOwned));
        p.setProperty("wingSize", String.valueOf(wingSize));
        p.setProperty("wingSpeed", String.valueOf(wingSpeed));
        for (int i = 0; i < 4; i++) p.setProperty("view." + i, String.valueOf(VIEW[i]));
        POS.forEach((k, v) -> p.setProperty("pos." + k, v[0] + "," + v[1]));
        Shop.save(p);
        try (Writer w = Files.newBufferedWriter(file())) { p.store(w, "LevissVisuals"); }
        catch (IOException e) { LevissVisuals.LOG.warn("Config save failed", e); }
    }

    static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
            for (Mod m : Mod.values()) {
                m.on = Boolean.parseBoolean(p.getProperty(m.name(), String.valueOf(m.on)));
                if (m.levels.length > 0)
                    m.level = Math.floorMod(Integer.parseInt(p.getProperty("level." + m.name(), "0")), m.levels.length);
            }
            for (Mod m : Mod.values()) m.key = Integer.parseInt(p.getProperty("key." + m.name(), "0"));
            // first start after updating from 3.x: show the new features
            if (p.getProperty("wingSize") == null) Mod.WINGS.on = Mod.KILLFX.on = Mod.TARGETRING.on = true;
            Shop.load(p);
            boostBackup = p.getProperty("boostBackup", "");
            theme = Math.floorMod(Integer.parseInt(p.getProperty("theme", "0")), THEMES.length);
            density = Float.parseFloat(p.getProperty("density", "1"));
            size = Float.parseFloat(p.getProperty("size", "1"));
            dim = Float.parseFloat(p.getProperty("dim", "0.55"));
            sliceStyle = Math.floorMod(Integer.parseInt(p.getProperty("sliceStyle", "5")), 6);
            sliceOwned = Boolean.parseBoolean(p.getProperty("sliceOwned"));
            wingSize = Float.parseFloat(p.getProperty("wingSize", "1"));
            wingSpeed = Float.parseFloat(p.getProperty("wingSpeed", "1"));
            for (int i = 0; i < 4; i++) VIEW[i] = Float.parseFloat(p.getProperty("view." + i, String.valueOf(VIEW[i])));
            for (String k : p.stringPropertyNames()) if (k.startsWith("pos.")) {
                String[] v = p.getProperty(k).split(",");
                POS.put(k.substring(4), new int[]{Integer.parseInt(v[0]), Integer.parseInt(v[1])});
            }
        } catch (Exception e) { LevissVisuals.LOG.warn("Config load failed", e); }
    }
}
