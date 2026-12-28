package dev.adamko10.secondcourse.client.mat;

import chefmooon.ubesdelight.common.block.entity.BakingMatBlockEntity;
import chefmooon.ubesdelight.common.crafting.BakingMatRecipe;
import com.pockyl.diegesis.api.client.DiegesisParticles;
import com.pockyl.diegesis.api.client.StationBehavior;
import com.pockyl.diegesis.api.client.StationView;
import com.pockyl.diegesis.api.client.book.Book;
import com.pockyl.diegesis.api.event.SceneEvent;
import com.pockyl.diegesis.api.scene.Visual;
import dev.adamko10.secondcourse.mat.MatRecipes;
import dev.adamko10.secondcourse.mat.MatStation;
import dev.adamko10.secondcourse.mat.RollingPins;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.joml.Vector3f;

/**
 * The mat on the client. Ube's Delight draws what lies on it; the scene adds the rolling pin, the result to come and how many rolls
 * it still takes. Drag to roll, click for one roll, right click takes an ingredient back.
 */
public final class MatBehavior implements StationBehavior {
    private static final String MAT = "mat";
    private static final String RESULT = "result";
    private static final String MARK = "mark_";
    /** As many marks as the scene has. A recipe has at most five stages and so six rolls. */
    private static final int MARKS = 6;
    private static final int FAINT = 0x90FFFFFF;
    private static final int FLOUR = 0xFFF4EBD8;

    private static final int LEFT = 0;
    private static final int RIGHT = 1;
    /** A press shorter than this, with the cursor nearly still, is a click. */
    private static final float CLICK_SECONDS = 0.3F;
    private static final float CLICK_WAY = 2;
    /** One roll by itself, away from the player and back. */
    private static final float SWEEP_SECONDS = 0.5F;
    /** The dough lies still for the next stroke sooner than the server would refuse it. */
    private static final float SECONDS_BETWEEN_ROLLS = 0.3F;
    private static final float MESSAGE_SECONDS = 2.5F;
    /** A soft sound each time the pin has gone this far. */
    private static final float SOUND_EVERY = 5;

    private final RollingPinView pin;
    private final RollGesture gesture = new RollGesture();
    /** The recipe book hears everything the station hears; what is meant for it goes no further. */
    private final StationBehavior book = new Book(new MatBook()).behavior();

    private List<ItemStack> lying = List.of();
    private boolean rolling;
    private List<RecipeHolder<BakingMatRecipe>> recipes = List.of();
    private MatRecipes.Work work;
    private RecipeHolder<BakingMatRecipe> lastRecipe;

    private float clock;
    private boolean pressed;
    private float pressedAt;
    private float nextRollAt;
    private float hoverUntil;
    /** Where the cursor is over the mat, kept on it. */
    private float cursorZ = RollingPinView.NEAR;
    /** Seconds into a roll that goes by itself, or negative for none. */
    private float sweep = -1;
    private boolean sweepCounts;
    private float soundWay;
    private float messageUntil;
    private boolean lineIsOld = true;
    private boolean wasFocused;

    public MatBehavior(StationView view) {
        pin = new RollingPinView(view);
    }

    @Override
    public void onSceneReady(StationView view) {
        book.onSceneReady(view);
        pin.forget();
        look(view);
        showWork(view);
    }

    @Override
    public void onOpen(StationView view) {
        book.onOpen(view);
        lineIsOld = true;
        messageUntil = 0;
        view.setInventoryFilter(stack -> RollingPins.isPin(stack) || MatRecipes.isIngredient(view.level(), stack));
        Player player = Minecraft.getInstance().player;
        if (player != null && view.openedByUse() && player.inventoryMenu.getCarried().isEmpty()
                && MatRecipes.isIngredient(view.level(), player.getMainHandItem())) {
            put(view, player.getInventory().getSelectedSlot());
        }
    }

    @Override
    public void onClose(StationView view) {
        book.onClose(view);
        pressed = false;
        sweep = -1;
    }

    @Override
    public void tick(StationView view) {
        boolean changed = look(view);
        if (changed || view.isFocused() != wasFocused) {
            wasFocused = view.isFocused();
            showWork(view);
            lineIsOld = true;
        }
        if (view.isFocused() && lineIsOld && clock >= messageUntil) {
            lineIsOld = false;
            view.showCaption(line(), 0);
        }
    }

    /** Reads what lies on the mat and what it makes. False when nothing changed since the last time. */
    private boolean look(StationView view) {
        BakingMatBlockEntity mat = MatStation.matAt(view.level(), view.pos());
        List<ItemStack> now = mat == null ? List.of() : MatRecipes.contents(mat);
        boolean nowRolling = mat != null && MatRecipes.isRolling(mat);
        List<RecipeHolder<BakingMatRecipe>> nowRecipes = MatRecipes.all(view.level());
        if (nowRolling == rolling && ItemStack.listMatches(now, lying) && MatRecipes.areSame(nowRecipes, recipes)) {
            return false;
        }
        recipes = nowRecipes;
        lying = now.stream().map(ItemStack::copy).toList();
        rolling = nowRolling;
        work = mat == null ? null : MatRecipes.work(view.level(), mat, lastRecipe).orElse(null);
        if (work != null) {
            lastRecipe = work.recipe();
        }
        return true;
    }

    private void showWork(StationView view) {
        boolean shown = work != null && view.isFocused();
        view.node(RESULT).ifPresent(node -> {
            node.setVisible(shown);
            if (shown) {
                node.setVisual(Visual.ofItem(work.result().getItem()).withAnchor(new Vector3f(8, 8, 8)));
                node.setTint(FAINT);
                node.setOnTop(true);
            }
        });
        for (int i = 0; i < MARKS; i++) {
            boolean on = shown && i < work.left();
            view.node(MARK + i).ifPresent(node -> {
                node.setVisible(on);
                node.setOnTop(true);
            });
        }
    }

    /** What to do next, in one line. */
    private Component line() {
        if (work != null) {
            return text("ready", work.result().getHoverName(), work.left());
        }
        if (lying.isEmpty()) {
            return text("empty");
        }
        return text(MatRecipes.isBeginning(Minecraft.getInstance().level, lying) ? "more" : "nothing");
    }

    private static Component text(String key, Object... with) {
        return Component.translatable("second_course.mat." + key, with);
    }

    /** Shows a line for a moment in place of the usual one. */
    private void say(StationView view, Component message) {
        view.showCaption(message, 0);
        messageUntil = clock + MESSAGE_SECONDS;
        lineIsOld = true;
    }

    @Override
    public void frame(StationView view, float seconds) {
        book.frame(view, seconds);
        clock += seconds;
        if (sweep >= 0) {
            sweepOn(view, seconds);
        } else if (pressed) {
            pin.press(cursorZ, seconds);
        } else if (work != null && clock < hoverUntil) {
            pin.hover(cursorZ, seconds);
        } else {
            pin.waitAtEdge(seconds);
        }
        if (view.isFocused()) {
            pin.show(myPin());
        } else if (sweep < 0) {
            pin.show(ItemStack.EMPTY);
        }
    }

    private void followCursor(StationView view) {
        view.cursorOn(RollingPinView.DOWN).ifPresent(point -> cursorZ = Math.clamp(point.z, RollingPinView.NEAR, RollingPinView.FAR));
    }

    /** A roll by itself: a click of this player, or the roll of another one. */
    private void sweepOn(StationView view, float seconds) {
        float before = sweep;
        sweep += seconds;
        float half = SWEEP_SECONDS / 2;
        float way = Mth.sin(Math.clamp(sweep / SWEEP_SECONDS, 0, 1) * Mth.PI);
        pin.press(Mth.lerp(way, RollingPinView.NEAR, RollingPinView.FAR), seconds);
        if (sweepCounts && before < half && sweep >= half) {
            sendRoll(view);
        }
        if (sweep >= SWEEP_SECONDS) {
            sweep = -1;
        }
    }

    private void startSweep(boolean counts) {
        sweep = 0;
        sweepCounts = counts;
    }

    /** A roll by itself that has nothing left to tell the server makes way for the player's hand; one that has goes on. */
    private boolean isPinFree() {
        if (!sweepCounts || sweep >= SWEEP_SECONDS / 2) {
            sweep = -1;
        }
        return sweep < 0;
    }

    private void sendRoll(StationView view) {
        nextRollAt = clock + SECONDS_BETWEEN_ROLLS;
        view.sendAction(MatStation.ACTION_ROLL, new CompoundTag());
    }

    /** The pin the work needs; before there is work, any pin. */
    private ItemStack myPin() {
        Player player = Minecraft.getInstance().player;
        if (player == null) {
            return ItemStack.EMPTY;
        }
        if (work != null) {
            return RollingPins.find(player, work.recipe().value().getTool());
        }
        return player.getInventory().getNonEquipmentItems().stream().filter(RollingPins::isPin).findFirst()
                .orElseGet(() -> RollingPins.isPin(player.getOffhandItem()) ? player.getOffhandItem() : ItemStack.EMPTY);
    }

    /** Whether a stroke can do anything; if not, says why. */
    private boolean canRoll(StationView view) {
        if (work == null) {
            say(view, line());
            return false;
        }
        if (myPin().isEmpty()) {
            say(view, text("need_pin"));
            return false;
        }
        return true;
    }

    @Override
    public void onEvent(StationView view, SceneEvent event) {
        book.onEvent(view, event);
        if (!(event instanceof SceneEvent.Stroke stroke) || !MAT.equals(stroke.node())) {
            return;
        }
        switch (stroke.phase()) {
            case HOVER -> {
                followCursor(view);
                hoverUntil = clock + 0.1F;
            }
            case START -> {
                if (stroke.button() == RIGHT) {
                    view.sendAction(MatStation.ACTION_TAKE, new CompoundTag());
                } else if (stroke.button() == LEFT && isPinFree() && canRoll(view)) {
                    followCursor(view);
                    pressed = true;
                    pressedAt = clock;
                    soundWay = 0;
                    gesture.begin(cursorZ);
                    view.playSound(SoundEvents.BAMBOO.hitSound().orElseThrow().value(), MAT, 0.35F, 0.8F);
                }
            }
            case MOVE -> {
                if (pressed) {
                    dragOn(view);
                }
            }
            case END -> {
                if (pressed) {
                    pressed = false;
                    if (clock - pressedAt < CLICK_SECONDS && gesture.travelled() < CLICK_WAY && work != null) {
                        startSweep(true);
                    }
                }
            }
        }
    }

    private void dragOn(StationView view) {
        followCursor(view);
        boolean stroke = gesture.moveTo(cursorZ);
        if (gesture.travelled() - soundWay > SOUND_EVERY) {
            soundWay = gesture.travelled();
            view.playSound(SoundEvents.WOOL.stepSound().orElseThrow().value(), MAT, 0.25F, 1.2F);
        }
        if (stroke && work != null && clock >= nextRollAt) {
            sendRoll(view);
        }
    }

    /** A stack let go over the mat lays one piece down; a rolling pin rolls. */
    @Override
    public boolean onItemClick(StationView view, String node, ItemStack stack, int button, boolean shift) {
        if (book.onItemClick(view, node, stack, button, shift)) {
            return true;
        }
        if (RollingPins.isPin(stack)) {
            if (button == RIGHT) {
                view.putAwayCarried();
            } else if (isPinFree() && canRoll(view)) {
                startSweep(true);
            }
        } else {
            view.sendAction(MatStation.ACTION_PUT, new CompoundTag());
        }
        return true;
    }

    /** The scene already shows the player's pin over the mat, so a click on it in the inventory leaves it where it is. */
    @Override
    public boolean onInventoryClick(StationView view, int slot, ItemStack stack, int button, boolean shift) {
        if (RollingPins.isPin(stack)) {
            say(view, text("pin_ready"));
            return true;
        }
        return StationBehavior.super.onInventoryClick(view, slot, stack, button, shift);
    }

    /** Shift and click in the inventory lays one piece down at once. */
    @Override
    public boolean onInventoryShiftClick(StationView view, int slot, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        put(view, slot);
        return true;
    }

    @Override
    public boolean onScroll(StationView view, String node, double amount) {
        return book.onScroll(view, node, amount);
    }

    @Override
    public boolean onKey(StationView view, int keyCode, int scanCode, int modifiers) {
        return book.onKey(view, keyCode, scanCode, modifiers);
    }

    @Override
    public boolean onChar(StationView view, char character, int modifiers) {
        return book.onChar(view, character, modifiers);
    }

    private static void put(StationView view, int slot) {
        CompoundTag from = new CompoundTag();
        from.putInt(MatStation.FROM, slot);
        view.sendAction(MatStation.ACTION_PUT, from);
    }

    @Override
    public void onEffect(StationView view, Identifier effect, String node, CompoundTag data) {
        UUID cook = data.read(MatStation.PLAYER, UUIDUtil.CODEC).orElse(null);
        if (cook == null) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        boolean mine = player != null && player.getUUID().equals(cook);
        ItemStack stack = data.read(MatStation.STACK, ItemStack.CODEC, view.level().registryAccess().createSerializationContext(NbtOps.INSTANCE))
                .orElse(ItemStack.EMPTY);
        if (MatStation.EFFECT_ROLLED.equals(effect)) {
            if (!mine && !pressed && sweep < 0) {
                pin.show(stack);
                startSweep(false);
            }
            view.spawnParticles(DiegesisParticles.DUST, new Vector3f(8, 1.8F, pin.z()), new Vector3f(0, 5, 0), 5, 10, FLOUR);
        } else if (MatStation.EFFECT_DONE.equals(effect)) {
            view.spawnParticles(DiegesisParticles.GLINT, new Vector3f(8, 4, 8), new Vector3f(0, 6, 0), 4, 8, FLOUR);
            view.playSound(SoundEvents.CHICKEN_EGG, MAT, 0.4F, 1.4F);
            if (mine) {
                say(view, text("made", stack.getHoverName(), stack.getCount()));
            }
        } else if (MatStation.EFFECT_REFUSED.equals(effect) && mine) {
            say(view, text(data.getStringOr(MatStation.WHY, "")));
        }
    }
}
