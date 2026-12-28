package dev.adamko10.secondcourse.mat;

import com.chefmooon.ubesdelight.common.block.entity.fabric.BakingMatBlockEntityImpl;
import com.chefmooon.ubesdelight.common.crafting.fabric.BakingMatRecipeImpl;
import com.chefmooon.ubesdelight.common.registry.UbesDelightSounds;
import com.pockyl.diegesis.api.state.SlotRef;
import com.pockyl.diegesis.api.station.StationContext;
import com.pockyl.diegesis.api.station.StationLogic;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.NonNullList;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The mat's rules on the server. Everything that changes the mat goes through the mat's own methods; nothing of it is kept here, so
 * hoppers and players without the station can work on the same mat at the same time.
 */
public final class MatLogic implements StationLogic {
    /** Faster rolls than this are dropped: no hand is that quick. */
    static final int TICKS_BETWEEN_ROLLS = 5;
    /** How long a finished thing is seen over the mat before it goes to the player. */
    static final int TICKS_SHOWN = 14;
    /** How long a finished thing that found no room stays out of reach, counted anew all the time the cook is at the mat. */
    private static final int TICKS_LEFT_LYING = 40;

    /** More than this can't be written into an effect. */
    private static final int MOST_IN_ONE_STACK = 64;
    private static final double POP_HEIGHT = 0.25;
    private static final Vec3 POP_SPEED = new Vec3(0, 0.18, 0);

    private long nextRoll = Long.MIN_VALUE;
    private RecipeHolder<BakingMatRecipeImpl> lastRecipe;
    private final List<Serving> servings = new ArrayList<>();

    /** Something finished that is still shown. It is a normal item in the world all the time, so it can't get lost with the station. */
    private record Serving(ItemEntity item, Player cook, long due) {
    }

    public MatLogic(StationContext station) {
    }

    /** The library moves nothing by itself: every stack comes through {@link MatStation#ACTION_PUT}. */
    @Override
    public boolean mayPlace(StationContext station, Player player, SlotRef slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean mayTake(StationContext station, Player player, SlotRef slot) {
        return false;
    }

    @Override
    public void onCustomAction(StationContext station, Player player, String action, CompoundTag data) {
        BakingMatBlockEntityImpl mat = MatStation.matAt(station.level(), station.pos());
        if (mat == null) {
            return;
        }
        switch (action) {
            case MatStation.ACTION_PUT -> put(station, player, mat, data);
            case MatStation.ACTION_TAKE -> take(station, player, mat);
            case MatStation.ACTION_ROLL -> roll(station, player, mat);
            case MatStation.ACTION_FILL -> fill(station, player, mat, Identifier.tryParse(data.getStringOr(MatStation.RECIPE, "")));
            default -> {
            }
        }
    }

    private void put(StationContext station, Player player, BakingMatBlockEntityImpl mat, CompoundTag data) {
        NonNullList<ItemStack> inventory = player.getInventory().getNonEquipmentItems();
        boolean fromCursor = !data.contains(MatStation.FROM);
        int slot = data.getIntOr(MatStation.FROM, -1);
        if (!fromCursor && (slot < 0 || slot >= inventory.size())) {
            return;
        }
        ItemStack stack = fromCursor ? player.inventoryMenu.getCarried() : inventory.get(slot);
        if (stack.isEmpty()) {
            return;
        }
        if (!MatRecipes.isIngredient(station.level(), stack)) {
            refuse(station, player, "not_ingredient");
        } else if (MatRecipes.isRolling(mat)) {
            refuse(station, player, "finish_first");
        } else if (!lay(player, mat, stack)) {
            refuse(station, player, "full");
        } else {
            if (fromCursor && stack.isEmpty()) {
                player.inventoryMenu.setCarried(ItemStack.EMPTY);
            }
            sound(station, UbesDelightSounds.BLOCK_BAKING_MAT_ADD.get(), 1.0F, 0.8F);
        }
    }

    /** Moves one piece of {@code stack} to the mat. As at the block itself, a creative player keeps it. */
    private static boolean lay(Player player, BakingMatBlockEntityImpl mat, ItemStack stack) {
        boolean laid = mat.addItem(player.hasInfiniteMaterials() ? stack.copyWithCount(1) : stack);
        player.getInventory().setChanged();
        return laid;
    }

    private void take(StationContext station, Player player, BakingMatBlockEntityImpl mat) {
        if (MatRecipes.isBare(mat)) {
            return;
        }
        if (MatRecipes.isRolling(mat)) {
            // The dough is made of what was laid down: giving it back would make something out of nothing.
            refuse(station, player, "finish_first");
            return;
        }
        give(player, mat.removeItem().copy());
        sound(station, UbesDelightSounds.BLOCK_BAKING_MAT_REMOVE.get(), 0.5F, 0.8F);
    }

    /**
     * What does not fit is dropped at the player's feet. A creative player gets it too, although nothing was taken from them when
     * they laid it down: it may be another player's, and the mat doesn't know whose.
     */
    private static void give(Player player, ItemStack stack) {
        if (isSwallowed(player, stack) || !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** In creative mode the game takes what does not fit all the same, and it is gone. */
    private static boolean isSwallowed(Player player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        if (!player.hasInfiniteMaterials() || inventory.getFreeSlot() >= 0) {
            return false;
        }
        int room = Stream.concat(inventory.getNonEquipmentItems().stream(), Stream.of(player.getOffhandItem()))
                .filter(own -> ItemStack.isSameItemSameComponents(own, stack))
                .mapToInt(own -> own.getMaxStackSize() - own.getCount()).sum();
        return room < stack.getCount();
    }

    private void roll(StationContext station, Player player, BakingMatBlockEntityImpl mat) {
        long now = station.level().getGameTime();
        if (now < nextRoll || MatRecipes.isBare(mat)) {
            return;
        }
        Optional<MatRecipes.Work> found = MatRecipes.work(station.level(), mat, lastRecipe);
        if (found.isEmpty()) {
            refuse(station, player, "nothing");
            return;
        }
        MatRecipes.Work work = found.get();
        ItemStack pin = RollingPins.find(player, work.recipe().value().getTool());
        if (pin.isEmpty()) {
            refuse(station, player, "need_pin");
            return;
        }
        ItemStack used = pin.copy();
        List<ItemEntity> before = itemsAround(station);
        if (!mat.processItemUsingTool(pin, player)) {
            refuse(station, player, "nothing");
            return;
        }
        nextRoll = now + TICKS_BETWEEN_ROLLS;
        lastRecipe = work.recipe();
        effect(station, MatStation.EFFECT_ROLLED, player, used);
        player.getInventory().setChanged();

        List<ItemEntity> made = new ArrayList<>(itemsAround(station));
        made.removeAll(before);
        made.forEach(item -> show(station, player, item, now));
        if (work.left() == 1) {
            int count = made.stream().map(ItemEntity::getItem).filter(stack -> stack.is(work.result().getItem())).mapToInt(ItemStack::getCount).sum();
            effect(station, MatStation.EFFECT_DONE, player, work.result().copyWithCount(Math.clamp(count, 1, MOST_IN_ONE_STACK)));
        }
        if (pin.isEmpty()) {
            // Last, or the line about the finished dish would replace it at once.
            sound(station, SoundEvents.ITEM_BREAK.value(), 0.8F, 1.0F);
            refuse(station, player, "pin_broke");
        }
    }

    private static List<ItemEntity> itemsAround(StationContext station) {
        return station.level().getEntitiesOfClass(ItemEntity.class, new AABB(station.pos()).inflate(1));
    }

    /** The mat throws its results sideways, often off the table. Here they jump up over the mat and wait a moment. */
    private void show(StationContext station, Player cook, ItemEntity item, long now) {
        Vec3 middle = Vec3.atBottomCenterOf(station.pos());
        item.setPos(middle.x, middle.y + POP_HEIGHT, middle.z);
        item.setDeltaMovement(POP_SPEED);
        item.needsSync = true;
        // A little longer than it is shown, or the game's own pick-up could be faster than tick().
        item.setPickUpDelay(TICKS_SHOWN + 2);
        servings.add(new Serving(item, cook, now + TICKS_SHOWN));
    }

    /**
     * Lays a whole recipe on the mat, or nothing at all when a part of it is missing. What lay there is used first, straight from the
     * mat, so it needs no room in the inventory; the rest of it goes to the player.
     */
    private void fill(StationContext station, Player player, BakingMatBlockEntityImpl mat, Identifier id) {
        RecipeHolder<BakingMatRecipeImpl> recipe =
                MatRecipes.all(station.level()).stream().filter(one -> one.id().identifier().equals(id)).findFirst().orElse(null);
        if (recipe == null) {
            return;
        }
        if (MatRecipes.isRolling(mat)) {
            refuse(station, player, "finish_first");
            return;
        }
        List<ItemStack> lifted = new ArrayList<>();
        while (!MatRecipes.isBare(mat)) {
            lifted.add(mat.removeItem().copy());
        }
        List<ItemStack> pieces = gather(lifted, player.getInventory().getNonEquipmentItems(), recipe.value().getIngredients(), player.hasInfiniteMaterials());
        for (ItemStack stack : pieces) {
            // Stacks have no equals of their own, so this asks for the very same one.
            if (lifted.contains(stack)) {
                mat.addItem(stack);
            } else {
                lay(player, mat, stack);
            }
        }
        // A stack that was laid is used up by now.
        lifted.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> give(player, stack));
        if (pieces.isEmpty()) {
            refuse(station, player, "missing");
            return;
        }
        sound(station, UbesDelightSounds.BLOCK_BAKING_MAT_ADD.get(), 1.0F, 0.8F);
    }

    /**
     * For each ingredient the stack it comes from, one of {@code lifted} or else the player's, or an empty list when one is missing.
     * Only the player's own stacks can be {@code endless}.
     */
    private static List<ItemStack> gather(List<ItemStack> lifted, List<ItemStack> inventory, List<Ingredient> wanted, boolean endless) {
        List<ItemStack> stacks = new ArrayList<>(lifted);
        stacks.addAll(inventory);
        int[] promised = new int[stacks.size()];
        List<ItemStack> pieces = new ArrayList<>();
        for (Ingredient ingredient : wanted) {
            int found = -1;
            for (int slot = 0; slot < stacks.size() && found < 0; slot++) {
                ItemStack stack = stacks.get(slot);
                boolean enough = stack.getCount() > promised[slot] || endless && slot >= lifted.size();
                if (!stack.isEmpty() && ingredient.test(stack) && enough) {
                    found = slot;
                }
            }
            if (found < 0) {
                return List.of();
            }
            promised[found]++;
            pieces.add(stacks.get(found));
        }
        return pieces;
    }

    /**
     * Hands over what was shown long enough. The item's own pick-up does it, so a full inventory leaves it lying there. In creative
     * mode it waits over the mat for room instead, because there the pick-up would swallow it.
     */
    @Override
    public void tick(StationContext station) {
        long now = station.level().getGameTime();
        servings.removeIf(serving -> {
            if (now < serving.due()) {
                return false;
            }
            ItemEntity item = serving.item();
            if (!item.isAlive() || !station.users().contains(serving.cook())) {
                return true;
            }
            if (isSwallowed(serving.cook(), item.getItem())) {
                item.setPickUpDelay(TICKS_LEFT_LYING);
                return false;
            }
            item.setNoPickUpDelay();
            item.playerTouch(serving.cook());
            return true;
        });
    }

    private static void refuse(StationContext station, Player player, String why) {
        CompoundTag data = new CompoundTag();
        data.store(MatStation.PLAYER, UUIDUtil.CODEC, player.getUUID());
        data.putString(MatStation.WHY, why);
        station.effect(MatStation.EFFECT_REFUSED, null, data);
    }

    private static void effect(StationContext station, Identifier effect, Player player, ItemStack stack) {
        CompoundTag data = new CompoundTag();
        data.store(MatStation.PLAYER, UUIDUtil.CODEC, player.getUUID());
        data.store(MatStation.STACK, ItemStack.CODEC, station.level().registryAccess().createSerializationContext(NbtOps.INSTANCE), stack);
        station.effect(effect, null, data);
    }

    private static void sound(StationContext station, SoundEvent sound, float volume, float pitch) {
        station.level().playSound(null, station.pos(), sound, SoundSource.BLOCKS, volume, pitch);
    }
}
