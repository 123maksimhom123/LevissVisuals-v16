package leviss;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Four sliders for the View Model module; the hand stays visible behind them. */
final class ViewScreen extends Screen {
    private static final String[] NAMES = {"Розмір", "Вліво / вправо", "Вниз / вгору", "Ближче / далі"};
    private static final float[] MIN = {0.3f, -0.5f, -0.5f, -0.6f}, MAX = {1.6f, 0.5f, 0.5f, 0.4f};

    ViewScreen() { super(Component.literal("View Model")); }

    @Override
    protected void init() {
        Config.Mod.VIEWMODEL.on = true;
        for (int i = 0; i < 4; i++) {
            int id = i;
            addRenderableWidget(new AbstractSliderButton(10, 10 + i * 24, 150, 20, Component.empty(),
                    (Config.VIEW[i] - MIN[i]) / (MAX[i] - MIN[i])) {
                { updateMessage(); }
                @Override
                protected void updateMessage() {
                    setMessage(Component.literal(NAMES[id] + ": " + String.format("%.2f", Config.VIEW[id])));
                }
                @Override
                protected void applyValue() { Config.VIEW[id] = MIN[id] + (float) value * (MAX[id] - MIN[id]); }
            });
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float delta) {}

    @Override
    public void onClose() {
        Config.save();
        super.onClose();
    }
}
