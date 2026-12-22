package dev.adamko10.secondcourse.client;

import dev.adamko10.secondcourse.SecondCourseConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;

/** One button per station. NeoForge makes such a screen from the config by itself, Forge does not. */
final class SettingsScreen extends Screen {
    private static final int WIDTH = 200;
    private static final int HEIGHT = 20;
    private static final int STEP = 24;
    private static final int TITLE_Y = 20;
    private static final int WHITE = 0xFFFFFF;
    private static final int GREY = 0xA0A0A0;

    private final Screen before;
    private int noteY;

    SettingsScreen(Screen before) {
        super(Component.translatable("second_course.configuration.title"));
        this.before = before;
    }

    @Override
    protected void init() {
        int x = (width - WIDTH) / 2;
        int y = height / 4;
        for (ForgeConfigSpec.BooleanValue station : SecondCourseConfig.switches()) {
            String key = SecondCourseConfig.textKey(station);
            CycleButton<Boolean> button = CycleButton.onOffBuilder(!SecondCourseConfig.isLoaded() || station.get())
                    .withTooltip(on -> Tooltip.create(Component.translatable(key + ".tooltip")))
                    .create(x, y, WIDTH, HEIGHT, Component.translatable(key), (pressed, on) -> SecondCourseConfig.set(station, on));
            button.active = canChange();
            addRenderableWidget(button);
            y += STEP;
        }
        noteY = y + STEP / 4;
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, pressed -> onClose()).bounds(x, y + STEP, WIDTH, HEIGHT).build());
    }

    /** The settings belong to the world: only whoever runs it alone may change them here. Others would only change their own copy. */
    private static boolean canChange() {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        return server != null && !server.isPublished() && SecondCourseConfig.isLoaded();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, TITLE_Y, WHITE);
        if (!canChange()) {
            graphics.drawCenteredString(font, Component.translatable("second_course.configuration.only_own_world"), width / 2, noteY, GREY);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(before);
    }
}
