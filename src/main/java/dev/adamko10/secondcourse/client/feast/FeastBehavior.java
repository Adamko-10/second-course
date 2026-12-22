package dev.adamko10.secondcourse.client.feast;

import com.pockyl.diegesis.api.client.NodeView;
import com.pockyl.diegesis.api.client.StationBehavior;
import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.event.SceneEvent;
import dev.adamko10.secondcourse.feast.Feast;
import dev.adamko10.secondcourse.feast.FeastServing;
import dev.adamko10.secondcourse.feast.FeastStation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** What the player sees and does at a feast. The dish is the block itself; we add the container in the hand and the portions left. */
public final class FeastBehavior implements StationBehavior {
    private static final String DISH = "dish";
    private static final float CAPTION_SECONDS = 3;

    private final PortionRow portions = new PortionRow();
    private final ServingHand hand = new ServingHand();
    private BlockState shown;
    /** What is on the table now; null once the dish is gone. */
    private Feast feast;

    public FeastBehavior(StationView view) {
    }

    @Override
    public void onSceneReady(StationView view) {
        shown = null;
        hand.reset(view);
        readBlock(view);
    }

    @Override
    public void onOpen(StationView view) {
        readBlock(view);
        view.setInventoryFilter(this::isUseful);
        LocalPlayer player = Minecraft.getInstance().player;
        if (feast == null || player == null) {
            return;
        }
        // Whoever comes with a bowl in the hand has it in the hand here too.
        Inventory inventory = player.getInventory();
        if (view.openedByUse() && carried().isEmpty() && feast.isContainer(inventory.getSelectedItem())) {
            view.takeFromInventory(inventory.getSelectedSlot());
        }
        showPortionsLeft(view);
    }

    @Override
    public void onClose(StationView view) {
        hand.reset(view);
    }

    @Override
    public void tick(StationView view) {
        readBlock(view);
        hand.offer(view.isFocused() ? findContainer() : ItemStack.EMPTY);
    }

    @Override
    public void frame(StationView view, float deltaSeconds) {
        boolean overDish = view.isFocused() && feast != null && feast.hasPortions()
                && view.node(DISH).filter(NodeView::isHovered).isPresent();
        ItemStack carried = carried();
        boolean carriesContainer = feast != null && feast.isContainer(carried);
        hand.frame(view, deltaSeconds, overDish, carriesContainer ? carried : ItemStack.EMPTY, carried.isEmpty());
    }

    /** The block tells everything, so another player's serving shows here as well. */
    private void readBlock(StationView view) {
        BlockState now = view.level().getBlockState(view.pos());
        if (now == shown) {
            return;
        }
        boolean changed = shown != null;
        shown = now;
        feast = Feast.read(now).orElse(null);
        portions.show(view, feast);
        if (feast == null) {
            return;
        }
        view.node(DISH).ifPresent(node -> node.setTooltip(hint()));
        if (changed && view.isFocused()) {
            showPortionsLeft(view);
        }
    }

    private Component hint() {
        if (!feast.hasPortions()) {
            return Component.translatable("second_course.feast.clear");
        }
        return feast.needsContainer()
                ? Component.translatable("second_course.feast.serve_with", feast.container().getHoverName())
                : Component.translatable("second_course.feast.take");
    }

    private void showPortionsLeft(StationView view) {
        if (!feast.hasPortions()) {
            view.showCaption(Component.translatable("second_course.feast.clear"), CAPTION_SECONDS);
        } else if (feast.needsContainer() && !feast.isContainer(carried()) && findContainer().isEmpty()) {
            showMissingContainer(view);
        } else {
            view.showCaption(Component.translatable("second_course.feast.left", feast.servings(), feast.most()), CAPTION_SECONDS);
        }
    }

    private void showMissingContainer(StationView view) {
        view.showCaption(Component.translatable("second_course.feast.need", feast.container().getHoverName()), CAPTION_SECONDS);
    }

    @Override
    public void onEvent(StationView view, SceneEvent event) {
        if (event instanceof SceneEvent.Click click && DISH.equals(click.node())) {
            useDish(view, FeastServing.ANYWHERE, view.isShiftDown());
        }
    }

    /** The container in the hand is dipped into the dish, by a click or by letting it go there. */
    @Override
    public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
        if (!DISH.equals(node) || feast == null) {
            return false;
        }
        if (!feast.needsContainer() || !feast.hasPortions() || ItemStack.isSameItem(stack, feast.portion())) {
            // The last bowl on the cursor becomes a full one there: the next click takes a bowl from the inventory again.
            useDish(view, FeastServing.ANYWHERE, shift);
        } else if (feast.isContainer(stack)) {
            useDish(view, FeastServing.CURSOR, shift);
        } else {
            showMissingContainer(view);
        }
        return true;
    }

    /** Shift + click on containers in the drawer fills as many as there are portions. */
    @Override
    public boolean onInventoryShiftClick(StationView view, int slot, ItemStack stack) {
        if (feast == null || !feast.hasPortions() || !feast.isContainer(stack)) {
            return false;
        }
        useDish(view, slot, true);
        return true;
    }

    private void useDish(StationView view, int from, boolean all) {
        if (feast == null) {
            return;
        }
        CompoundTag data = new CompoundTag();
        if (!feast.hasPortions()) {
            view.sendAction(FeastStation.ACTION_CLEAR, data);
            return;
        }
        data.putInt(FeastStation.FROM, from);
        data.putBoolean(FeastStation.ALL, all);
        view.sendAction(FeastStation.ACTION_SERVE, data);
        hand.dip();
    }

    @Override
    public void onEffect(StationView view, Identifier effect, String node, CompoundTag data) {
        if (effect.equals(FeastStation.EFFECT_OWN_WAY)) {
            // From the next click on, the block's own use is not held back here any more.
            Feast.leaveAlone(view.level().getBlockState(view.pos()).getBlock());
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (feast == null || player == null || data.getIntOr(FeastStation.PLAYER, -1) != player.getId()) {
            return;
        }
        if (effect.equals(FeastStation.EFFECT_SERVED)) {
            hand.filled();
        } else if (effect.equals(FeastStation.EFFECT_NO_CONTAINER) && feast.needsContainer()) {
            showMissingContainer(view);
        }
    }

    private boolean isUseful(ItemStack stack) {
        return feast != null && (feast.isContainer(stack) || ItemStack.isSameItem(stack, feast.portion()));
    }

    private ItemStack findContainer() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (feast == null || player == null) {
            return ItemStack.EMPTY;
        }
        if (feast.isContainer(player.getOffhandItem())) {
            return player.getOffhandItem();
        }
        return player.getInventory().getNonEquipmentItems().stream().filter(feast::isContainer).findFirst().orElse(ItemStack.EMPTY);
    }

    private static ItemStack carried() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player == null ? ItemStack.EMPTY : player.inventoryMenu.getCarried();
    }
}
