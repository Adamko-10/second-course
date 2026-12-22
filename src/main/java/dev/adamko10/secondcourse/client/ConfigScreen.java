package dev.adamko10.secondcourse.client;

import dev.adamko10.secondcourse.ConfigSync;
import dev.adamko10.secondcourse.SecondCourseConfig;
import dev.adamko10.secondcourse.SecondCourseConfig.Switches;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** The three switches. On somebody else's server they only show what counts there. */
final class ConfigScreen extends Screen {
    private static final String KEY = "second_course.configuration.";

    private final Screen parent;
    private final HeaderAndFooterLayout layout = new HeaderAndFooterLayout(this);
    private CycleButton<Boolean> mat;
    private CycleButton<Boolean> feast;
    private CycleButton<Boolean> slice;

    ConfigScreen(Screen parent) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        boolean ours = minecraft.level == null || minecraft.hasSingleplayerServer();
        Switches now = SecondCourseConfig.switches();
        layout.addTitleHeader(title, font);
        LinearLayout list = layout.addToContents(LinearLayout.vertical().spacing(8));
        list.defaultCellSetting().alignHorizontallyCenter();
        mat = list.addChild(button("mat", now.mat(), ours));
        feast = list.addChild(button("feast", now.feast(), ours));
        slice = list.addChild(button("slice", now.slice(), ours));
        if (!ours) {
            list.addChild(new StringWidget(Component.translatable(KEY + "server_decides"), font));
        }
        layout.addToFooter(Button.builder(CommonComponents.GUI_DONE, button -> onClose()).build());
        layout.visitWidgets(this::addRenderableWidget);
        repositionElements();
    }

    private CycleButton<Boolean> button(String station, boolean on, boolean ours) {
        CycleButton<Boolean> button = CycleButton.onOffBuilder(on)
                .withTooltip(value -> Tooltip.create(Component.translatable(KEY + station + ".tooltip")))
                .create(0, 0, Button.BIG_WIDTH, Button.DEFAULT_HEIGHT, Component.translatable(KEY + station), (changed, value) -> save());
        button.active = ours;
        return button;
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
    protected void repositionElements() {
        layout.arrangeElements();
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
