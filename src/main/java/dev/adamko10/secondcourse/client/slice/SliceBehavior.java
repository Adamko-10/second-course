package dev.adamko10.secondcourse.client.slice;

import com.pockyl.diegesis.api.client.DiegesisParticles;
import com.pockyl.diegesis.api.client.StationBehavior;
import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.event.SceneEvent;
import dev.adamko10.secondcourse.StagedDish;
import dev.adamko10.secondcourse.slice.Knives;
import dev.adamko10.secondcourse.slice.Pastry;
import dev.adamko10.secondcourse.slice.SliceStation;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import vectorwing.farmersdelight.common.block.PieBlock;
import vectorwing.farmersdelight.common.registry.ModItems;

/**
 * A pie or cake on the client: the player draws the knife along the dashed lines, by hand or with one click, and when all of them
 * are cut the server is asked for the slice. Everything here is only the look; the server cuts.
 */
public final class SliceBehavior implements StationBehavior {
    private static final int LEFT = 0;
    private static final int RIGHT = 1;
    /** A press shorter than this that moves less than this is a click: the knife does the whole cut by itself. */
    private static final float CLICK_SECONDS = 0.25F;
    private static final float CLICK_PIXELS = 1.5F;
    /** After this long without an answer the slice may be cut again: the server refused. */
    private static final float ANSWER_SECONDS = 1.5F;
    private static final float HINT_SECONDS = 5;
    private static final float NOTE_SECONDS = 2;
    /** A sound and a few crumbs each time the knife has gone this far, pixels. */
    private static final float RASP_EVERY = 2;
    private static final float GUIDE_ALPHA = 0.75F;
    private static final float GUIDE_PULSE = 0.2F;
    private static final float GUIDE_PACE = 4;
    private static final int CRUMB_COLOR = 0xFFD9A860;
    private static final int CRUMBS = 2;
    private static final int LAST_CRUMBS = 10;
    private static final float CRUMB_SPREAD = 4;
    private static final Vector3f CRUMB_SPEED = new Vector3f(0, 7, 0);

    private final Knife knife = new Knife();
    private final LooseSlices loose = new LooseSlices();
    private Pastry shown;
    private CutPlan plan;
    private CutProgress progress;
    private boolean pressed;
    private float pressSeconds;
    private float pressPixels;
    private Vector3f lastCursor;
    /** The mark the knife works on, or -1. */
    private int mark = -1;
    /** The click's own cut: how far along {@link #mark} the knife is, and from which end it came. */
    private boolean byItself;
    private float ownWay;
    private boolean ownWayBack;
    private float rasp;
    private float waiting;
    /** Whether the lines are drawn now: only for the player who works here. */
    private boolean linesForMe;

    public SliceBehavior(StationView view) {
    }

    @Override
    public void onSceneReady(StationView view) {
        shown = null;
        knife.forget();
        refresh(view);
    }

    @Override
    public void onOpen(StationView view) {
        view.setInventoryFilter(this::isSlice);
        boolean lastSlice = plan != null && plan.marks().isEmpty();
        String hint = shown != null && shown.isWheel() ? "second_course.slice.hint_wheel" : "second_course.slice.hint";
        view.showCaption(Component.translatable(lastSlice ? "second_course.slice.last" : hint), HINT_SECONDS);
        stop();
    }

    @Override
    public void onClose(StationView view) {
        stop();
    }

    /** The drawer shows only the slices, as they arrive. Not the knife: the station finds it, and on the cursor it can't be dragged. */
    private boolean isSlice(ItemStack stack) {
        if (shown == null) {
            return false;
        }
        Block block = shown.state().getBlock();
        return stack.is(block instanceof PieBlock pie ? pie.getPieSliceItem().getItem()
                : StagedDish.pie(block).map(dish -> dish.portion(0)).orElseGet(ModItems.CAKE_SLICE));
    }

    private void stop() {
        pressed = false;
        byItself = false;
        mark = -1;
        lastCursor = null;
    }

    /** Reads the block again when it changed: by our cut, by another player's, or by a bite. */
    private void refresh(StationView view) {
        BlockState now = view.level().getBlockState(view.pos());
        if (shown != null && shown.state() == now) {
            return;
        }
        Optional<Pastry> pastry = Pastry.of(now);
        if (pastry.isEmpty()) {
            // Gone after its last slice. The plan stays: the last slice still has to slide out.
            progress = null;
            drawLines(view);
            return;
        }
        shown = pastry.get();
        plan = CutPlan.of(view, shown);
        progress = new CutProgress(plan.marks());
        waiting = 0;
        // A button still held goes on with the next slice only after it is let go, or one long drag would cut the whole pie.
        stop();
        drawLines(view);
        if (plan.marks().isEmpty() && view.isFocused()) {
            view.showCaption(Component.translatable("second_course.slice.last"), HINT_SECONDS);
        }
    }

    private void drawLines(StationView view) {
        linesForMe = view.isFocused();
        boolean seen = progress != null && linesForMe;
        view.node("guide_edge").ifPresent(node -> {
            node.setShape(seen ? CutLines.guideEdge(plan, progress) : null, CutLines.GROOVE_TEXTURE);
            node.setVisible(seen);
        });
        view.node("guide").ifPresent(node -> {
            node.setShape(seen ? CutLines.guide(plan, progress) : null, CutLines.GUIDE_TEXTURE);
            node.setVisible(seen);
        });
        view.node("groove").ifPresent(node -> {
            node.setShape(seen ? CutLines.groove(plan, progress) : null, CutLines.GROOVE_TEXTURE);
            node.setVisible(seen);
        });
    }

    @Override
    public void frame(StationView view, float seconds) {
        refresh(view);
        if (linesForMe != view.isFocused()) {
            drawLines(view);
        }
        loose.frame(seconds);
        view.node("guide").ifPresent(node -> node.setTint(guideTint(view.age())));
        if (waiting > 0) {
            waiting -= seconds;
            if (waiting <= 0 && progress != null) {
                // Refused, or somebody else's turn came first: the lines come back for another try.
                progress = new CutProgress(plan.marks());
                drawLines(view);
            }
        }
        LocalPlayer player = Minecraft.getInstance().player;
        ItemStack tool = player != null && view.isFocused() && progress != null && isHandFree(player) ? Knives.find(player) : ItemStack.EMPTY;
        Vector3f cursor = tool.isEmpty() ? null : view.cursorOn(plan.top()).orElse(null);
        if (cursor == null || !byItself && !pressed && !isOverDish(view)) {
            knife.hide(view);
            view.setCarriedHidden(false);
            return;
        }
        view.setCarriedHidden(true);
        knife.show(view, tool);
        if (pressed) {
            pressSeconds += seconds;
            pressPixels += lastCursor == null ? 0 : lastCursor.distance(cursor);
        }
        lastCursor = cursor;
        if (byItself) {
            cutByItself(view, seconds);
        } else if (pressed && mark >= 0 && waiting <= 0) {
            cutByHand(view, cursor, seconds);
        } else {
            knife.hover(view, plan, nextMark(cursor), cursor, seconds);
        }
    }

    /** Something else on the cursor stays seen there, or it would look lost; the knife waits until it is put away. */
    private static boolean isHandFree(LocalPlayer player) {
        ItemStack carried = player.inventoryMenu.getCarried();
        return carried.isEmpty() || Knives.isKnife(carried);
    }

    /** The dashed line breathes a little, to catch the eye. */
    private static int guideTint(float age) {
        float alpha = GUIDE_ALPHA + GUIDE_PULSE * Mth.sin(age * GUIDE_PACE);
        return FastColor.ARGB32.color(Math.round(alpha * 255), 255, 255, 255);
    }

    private static boolean isOverDish(StationView view) {
        return view.node(SliceStation.NODE_DISH).map(node -> node.isHovered()).orElse(false);
    }

    private CutPlan.Mark nextMark(Vector3f point) {
        int nearest = progress.nearest(point);
        return nearest < 0 ? null : plan.marks().get(nearest);
    }

    /** The knife is in the pastry and follows the mouse along the mark; only where the knife itself has been, there is a cut. */
    private void cutByHand(StationView view, Vector3f cursor, float seconds) {
        CutPlan.Mark line = plan.marks().get(mark);
        boolean wasIn = knife.isIn();
        float moved = knife.cut(view, plan, line, line.along(cursor), progress.share(mark), seconds);
        if (!knife.isIn()) {
            return;
        }
        rasp(view, moved);
        if (!wasIn) {
            progress.comeDown(mark, line.along(knife.position()));
        }
        if (progress.reach(mark, line.along(knife.position()))) {
            // The drag goes on into the next mark, so both sides of a pie's first slice are one stroke round the corner.
            finishMark(view, progress.nearest(knife.position()));
        } else if (moved > 0) {
            drawLines(view);
        }
    }

    private void cutByItself(StationView view, float seconds) {
        CutPlan.Mark line = plan.marks().get(mark);
        ownWay = Math.min(line.length(), ownWay + Knife.OWN_SPEED * seconds);
        float along = ownWayBack ? line.length() - ownWay : ownWay;
        rasp(view, knife.cut(view, plan, line, along, progress.share(mark), seconds));
        progress.reach(mark, along);
        if (ownWay < line.length()) {
            drawLines(view);
            return;
        }
        progress.finish(mark);
        startMark(progress.nearest(line.at(along)), line.at(along));
        finishMark(view, mark);
    }

    /** Starts the click's cut of a mark at its end nearest to where the knife is, or outside at the rim for the first one. */
    private void startMark(int index, Vector3f knifeAt) {
        mark = index;
        ownWay = 0;
        if (index >= 0) {
            CutPlan.Mark line = plan.marks().get(index);
            ownWayBack = knifeAt == null ? line.toRim() && !line.fromRim() : line.along(knifeAt) > line.length() / 2;
        }
    }

    private void finishMark(StationView view, int nextIndex) {
        mark = nextIndex;
        drawLines(view);
        if (nextIndex < 0) {
            send(view, SliceStation.ACTION_CUT);
        }
    }

    /** The soft sound of the pastry itself, and crumbs, for every bit of way the knife makes in it. */
    private void rasp(StationView view, float moved) {
        rasp += moved;
        if (rasp < RASP_EVERY) {
            return;
        }
        rasp = 0;
        float pitch = 1.3F + view.level().random.nextFloat() * 0.3F;
        view.playSound(shown.state().getSoundType(view.level(), view.pos(), null).getHitSound(), SliceStation.NODE_DISH, 0.35F, pitch);
        view.spawnParticles(DiegesisParticles.DUST, knife.position(), CRUMB_SPEED, CRUMB_SPREAD, CRUMBS, CRUMB_COLOR);
    }

    private void send(StationView view, String action) {
        stop();
        waiting = ANSWER_SECONDS;
        CompoundTag which = new CompoundTag();
        which.putInt(SliceStation.GONE, shown.gone());
        view.sendAction(action, which);
    }

    @Override
    public void onEvent(StationView view, SceneEvent event) {
        if (!(event instanceof SceneEvent.Stroke stroke) || progress == null) {
            return;
        }
        switch (stroke.phase()) {
            case START -> press(view, stroke.button());
            case END -> release();
            default -> {
            }
        }
    }

    private void press(StationView view, int button) {
        if (byItself || waiting > 0) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (button == RIGHT) {
            if (shown.isWheel()) {
                view.showCaption(Component.translatable("second_course.slice.cut_first"), NOTE_SECONDS);
            } else if (player != null && !player.canEat(false)) {
                view.showCaption(Component.translatable("second_course.slice.not_hungry"), NOTE_SECONDS);
            } else {
                send(view, SliceStation.ACTION_EAT);
            }
        } else if (button == LEFT) {
            if (player == null || Knives.find(player).isEmpty()) {
                view.showCaption(Component.translatable("second_course.slice.no_knife"), NOTE_SECONDS);
            } else if (plan.marks().isEmpty()) {
                // The last slice hangs on nothing any more: it is only lifted out.
                send(view, SliceStation.ACTION_CUT);
            } else {
                pressed = true;
                pressSeconds = 0;
                pressPixels = 0;
                lastCursor = view.cursorOn(plan.top()).orElse(null);
                mark = lastCursor == null ? -1 : progress.nearest(lastCursor);
            }
        }
    }

    private void release() {
        boolean click = pressed && pressSeconds < CLICK_SECONDS && pressPixels < CLICK_PIXELS;
        pressed = false;
        mark = -1;
        if (click) {
            cutOnClick();
        }
    }

    private void cutOnClick() {
        int first = 0;
        while (first < plan.marks().size() && progress.isDone(first)) {
            first++;
        }
        if (first < plan.marks().size()) {
            startMark(first, null);
            byItself = true;
        }
    }

    /** A click with the knife itself on the cursor cuts too; anything else on the cursor does nothing here. */
    @Override
    public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
        if (button == RIGHT || progress == null) {
            return false;
        }
        if (Knives.isKnife(stack) && !byItself && waiting <= 0) {
            if (plan.marks().isEmpty()) {
                send(view, SliceStation.ACTION_CUT);
            } else {
                cutOnClick();
            }
        }
        return true;
    }

    @Override
    public void onEffect(StationView view, ResourceLocation effect, String node, CompoundTag data) {
        boolean eaten = SliceStation.EFFECT_EATEN.equals(effect);
        if (shown == null || !eaten && !SliceStation.EFFECT_CUT.equals(effect)) {
            return;
        }
        // The block may have changed before this arrived or not: the slice is worked out from the state it was cut from.
        CutPlan cut = CutPlan.of(view, shown.with(data.getInt(SliceStation.GONE)));
        Vector3f above = new Vector3f(cut.middle()).add(0, cut.top() - cut.middle().y, 0);
        view.spawnParticles(DiegesisParticles.DUST, above, CRUMB_SPEED, CRUMB_SPREAD, LAST_CRUMBS, CRUMB_COLOR);
        if (!eaten) {
            // A wheel has no model of a single slice: only the item is seen, on its way to the inventory.
            if (!cut.pastry().isWheel()) {
                loose.add(view, cut);
            }
        } else if (shown.state().getBlock() instanceof CakeBlock) {
            // Pies make their own eating sound; vanilla leaves that to the hand, and here no hand moves.
            view.playSound(SoundEvents.GENERIC_EAT, SliceStation.NODE_DISH, 0.6F, 1);
        }
    }
}
