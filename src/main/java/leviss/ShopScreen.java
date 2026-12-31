package leviss;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ShopScreen extends Screen {
    private static final int W = 320, H = 240, ROW = 22;
    private static Shop.Tab tab = Shop.Tab.WINGS;

    public ShopScreen() { super(Component.literal("Leviss Market")); }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private java.util.List<Shop.Item> items() {
        return Shop.ITEMS.stream().filter(i -> i.tab() == tab).toList();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {}

    @Override
    public void render(GuiGraphics g, int mx, int my, float delta) {
        int x = (width - W) / 2, y = (height - H) / 2;
        Ui.rect(g, 0, 0, width, height, 0x90000000);
        Ui.glow(g, x, y, W, H, 10, Config.accent(0));
        Ui.round(g, x, y, W, H, 10, 0xF50E0E15);
        g.drawString(font, "Leviss Market", x + 12, y + 10, Config.accent(0), true);
        String money = "\u25c6 " + Shop.crystals;
        g.drawString(font, money, x + W - 12 - font.width(money), y + 10, 0xFF7DE3FF, true);
        for (Shop.Tab t : Shop.Tab.values()) {
            int tx = x + 8 + t.ordinal() * 51;
            Ui.round(g, tx, y + 24, 49, 16, 5, t == tab ? Ui.a(Config.accent(0), 0.45f) : 0xFF1C1C28);
            g.drawCenteredString(font, t.title, tx + 24, y + 28, 0xFFFFFFFF);
        }
        int row = y + 46;
        if (tab == Shop.Tab.QUESTS) {
            Shop.roll();
            java.util.List<Shop.Quest> all = new java.util.ArrayList<>(Shop.DAILY);
            all.addAll(Shop.WEEKLY);
            for (Shop.Quest q : all) {
                boolean done = q.progress >= q.goal, weekly = Shop.WEEKLY.contains(q);
                Ui.round(g, x + 8, row, W - 16, 18, 4, done ? 0xFF15301F : weekly ? 0xFF241C33 : 0xFF191924);
                g.drawString(font, q.title, x + 14, row + 3, weekly ? 0xFFFFD166 : 0xFFFFFFFF, false);
                Ui.rect(g, x + 14, row + 14, 170, 2, 0xFF2A2A38);
                Ui.rect(g, x + 14, row + 14, (int) (170L * q.progress / q.goal), 2, Config.accent(0));
                g.drawString(font, done ? "\u2714" : q.progress + "/" + q.goal, x + 192, row + 5, done ? 0xFF34D399 : 0xFF9090A8, false);
                g.drawString(font, "+" + q.reward + " \u25c6", x + W - 52, row + 5, 0xFF7DE3FF, false);
                row += 19;
            }
            g.drawString(font, Shop.resetText(), x + 14, row + 2, 0xFF77778C, false);
        } else {
            for (Shop.Item i : items()) {
                Ui.round(g, x + 8, row, W - 16, ROW - 2, 5, 0xFF191924);
                g.drawString(font, i.title(), x + 14, row + 6, 0xFFFFFFFF, false);
                boolean owned = Shop.owns(i);
                boolean active = owned && i.mod().on && (i.level() < 0 || i.mod().level == i.level());
                String label = active ? "Увімкнено" : owned ? "Вибрати" : "\u25c6 " + i.price();
                int color = active ? 0xFF2F8F5B : owned ? 0xFF33334A : Shop.crystals >= i.price() ? Ui.a(Config.accent(0), 0.6f) : 0xFF3A2430;
                Ui.round(g, x + W - 82, row + 2, 70, 16, 5, color);
                g.drawCenteredString(font, label, x + W - 47, row + 6, 0xFFFFFFFF);
                if (tab == Shop.Tab.KILL) {
                    Ui.round(g, x + W - 134, row + 2, 46, 16, 5, 0xFF23232F);
                    g.drawCenteredString(font, "Показ", x + W - 111, row + 6, 0xFFD6D6E6);
                }
                row += ROW;
            }
        }
        g.drawString(font, "Esc: назад", x + 12, y + H - 12, 0xFF666680, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
        int x = (width - W) / 2, y = (height - H) / 2;
        for (Shop.Tab t : Shop.Tab.values())
            if (in(e.x(), e.y(), x + 8 + t.ordinal() * 51, y + 24, 49, 16)) { tab = t; return true; }
        int row = y + 46;
        for (Shop.Item i : items()) {
            if (in(e.x(), e.y(), x + W - 82, row + 2, 70, 16)) {
                if (Shop.owns(i)) {
                    if (i.mod().on && (i.level() < 0 || i.mod().level == i.level())) i.mod().on = false;
                    else Shop.equip(i);
                } else if (Shop.buy(i)) Hud.message("Куплено: " + i.title());
                Config.save();
                return true;
            }
            if (tab == Shop.Tab.KILL && in(e.x(), e.y(), x + W - 134, row + 2, 46, 16)) {
                minecraft.setScreen(null);
                Fx3D.preview(minecraft, i.level() - 1);
                return true;
            }
            row += ROW;
        }
        return true;
    }

    @Override
    public void onClose() { minecraft.setScreen(new Menu()); }

    @Override
    public boolean isPauseScreen() { return false; }
}
