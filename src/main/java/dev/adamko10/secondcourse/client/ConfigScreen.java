package dev.adamko10.secondcourse.client;

import dev.adamko10.secondcourse.ConfigSync;
import dev.adamko10.secondcourse.SecondCourseConfig;
import dev.adamko10.secondcourse.SecondCourseConfig.Switches;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** The three switches. On somebody else's server they only show what counts there. */
final class ConfigScreen extends Screen {
    private static final String KEY = "second_course.configuration.";
    private static final int WIDTH = 200;
    private static final int HEIGHT = 20;
    private static final int STEP = 24;
    private static final int TITLE_Y = 20;
    private static final int WHITE = 0xFFFFFF;
    private static final int GREY = 0xA0A0A0;

    private final Screen parent;
    private CycleButton<Boolean> mat;
    private CycleButton<Boolean> feast;
    private CycleButton<Boolean> slice;
    private int noteY;

    ConfigScreen(Screen parent) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Switches now = SecondCourseConfig.switches();
        int y = height / 4;
        mat = addRenderableWidget(button("mat", now.mat(), y));
        feast = addRenderableWidget(button("feast", now.feast(), y + STEP));
        slice = addRenderableWidget(button("slice", now.slice(), y + 2 * STEP));
        noteY = y + 3 * STEP + STEP / 4;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds((width - WIDTH) / 2, y + 4 * STEP, WIDTH, HEIGHT).build());
    }

    private CycleButton<Boolean> button(String station, boolean on, int y) {
        CycleButton<Boolean> button = CycleButton.onOffBuilder(on)
                .withTooltip(value -> Tooltip.create(Component.translatable(KEY + station + ".tooltip")))
                .create((width - WIDTH) / 2, y, WIDTH, HEIGHT, Component.translatable(KEY + station), (changed, value) -> save());
        button.active = isOurs();
        return button;
    }

    private boolean isOurs() {
        return minecraft.level == null || minecraft.hasSingleplayerServer();
    }

    private void save() {
        SecondCourseConfig.save(new Switches(mat.getValue(), feast.getValue(), slice.getValue()));
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (server != null) {
            // Guests in a world opened to LAN.
            server.execute(() -> ConfigSync.tellEverybody(server));
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, TITLE_Y, WHITE);
        if (!isOurs()) {
            graphics.drawCenteredString(font, Component.translatable(KEY + "server_decides"), width / 2, noteY, GREY);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
