package dev.adamko10.secondcourse.client.slice;

import chefmooon.ubesdelight.common.block.entity.BakingMatBlockEntity;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.logging.LogUtils;
import com.pockyl.diegesis.impl.client.focus.FocusScreen;
import com.pockyl.diegesis.impl.client.focus.Projector;
import dev.adamko10.secondcourse.SecondCourseConfig;
import dev.adamko10.secondcourse.mat.MatRecipes;
import dev.adamko10.secondcourse.slice.Pastry;
import java.io.File;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.slf4j.Logger;

/**
 * Plays every station once in a flat world and saves pictures, so that somebody can look at them. A development tool: it uses the
 * two switches Diegesis keeps for its own test driver, and it lives in this package to ask {@link CutPlan} where the cuts are.
 */
public final class PictureScript implements ClientModInitializer {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TABLE_Y = -60;
    private static final int LONGEST_RUN_SECONDS = 300;
    private static final int DRAG_STEPS = 12;
    private static boolean started;

    private final Minecraft minecraft = Minecraft.getInstance();
    private int shots;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> onTitle(screen));
    }

    private static void onTitle(Screen screen) {
        if (started || !(screen instanceof TitleScreen)) {
            return;
        }
        started = true;
        Thread guard = new Thread(() -> {
            pause(LONGEST_RUN_SECONDS * 1000);
            LOGGER.error("PICTURES took too long");
            Runtime.getRuntime().halt(1);
        }, "picture guard");
        guard.setDaemon(true);
        guard.start();
        new Thread(() -> new PictureScript().play(), "pictures").start();
    }

    private void play() {
        try {
            pause(3000);
            makeWorld();
            feast();
            rolls();
            pie();
            cake();
            mat();
            otherDishes();
            switchedOff();
            LOGGER.info("PICTURES done: {}", shots);
        } catch (Throwable t) {
            LOGGER.error("PICTURES failed", t);
        } finally {
            minecraft.execute(minecraft::stop);
        }
    }

    // The stations

    private void feast() {
        BlockPos pos = place(0, "farmersdelight:roast_chicken_block", new ItemStack(Items.BOWL, 6));
        shot("feast_0_closed");
        open(pos);
        point(pos, 8, 6, 8);
        pause(700);
        shot("feast_1_open");
        leftDown();
        pause(80);
        leftUp();
        pause(130);
        shot("feast_2_serving");
        pause(1600);
        shot("feast_3_one_gone");
        for (int i = 0; i < 3; i++) {
            click();
            pause(1200);
        }
        shot("feast_4_empty");
        report("feast", pos);
        close();
    }

    /** Bowls in the inventory and nothing in the hand: a bowl comes by itself. */
    private void otherDishes() {
        String[] dishes = {"stuffed_pumpkin_block", "honey_glazed_ham_block", "shepherds_pie_block"};
        for (int i = 0; i < dishes.length; i++) {
            BlockPos pos = place(-3 - 3 * i, "farmersdelight:" + dishes[i], ItemStack.EMPTY);
            give(ItemStack.EMPTY, new ItemStack(Items.BOWL, 6));
            open(pos);
            point(pos, 8, 6, 8);
            pause(500);
            shot("other_" + i + "_open");
            click();
            pause(1200);
            shot("other_" + i + "_served");
            report("other", pos);
            close();
        }
    }

    /** With the station off, a click with a bowl must serve as the block itself does. */
    private void switchedOff() {
        SecondCourseConfig.use(new SecondCourseConfig.Switches(true, false, true));
        BlockPos pos = place(0, "farmersdelight:roast_chicken_block", new ItemStack(Items.BOWL, 6));
        open(pos);
        report("switched off", pos);
        SecondCourseConfig.use(SecondCourseConfig.Switches.ALL_ON);
    }

    private void rolls() {
        BlockPos pos = place(3, "farmersdelight:rice_roll_medley_block", ItemStack.EMPTY);
        open(pos);
        point(pos, 8, 4, 8);
        click();
        pause(1500);
        shot("feast_5_rice_rolls");
        close();
    }

    private void pie() {
        BlockPos pos = place(6, "farmersdelight:apple_pie", stack("farmersdelight:iron_knife", 1));
        open(pos);
        aim(pos, 0, 1, 0.5F);
        pause(700);
        shot("pie_1_open");
        drag(pos, 0, "pie_2_dragging");
        shot("pie_3_first_side");
        drag(pos, 1, "pie_4_second_side");
        shot("pie_5_slice_out");
        pause(1500);
        shot("pie_6_after");
        click();
        pause(170);
        shot("pie_7_click_cut");
        pause(2500);
        click();
        pause(2800);
        shot("pie_8_last_slice");
        report("pie", pos);
        click();
        pause(1800);
        shot("pie_9_gone");
        report("pie", pos);
        close();
    }

    private void cake() {
        BlockPos pos = place(9, "minecraft:cake", stack("farmersdelight:iron_knife", 1));
        open(pos);
        aim(pos, 0, 1, 0.5F);
        pause(700);
        report("cake opened", pos);
        shot("cake_1_open");
        drag(pos, 0, "cake_2_dragging");
        pause(200);
        shot("cake_3_slice_out");
        pause(1500);
        shot("cake_4_after");
        report("cake", pos);
        close();
    }

    private void mat() {
        BlockPos pos = place(12, "ubesdelight:baking_mat_bamboo", ItemStack.EMPTY);
        open(pos);
        point(pos, 8, 1, 8);
        pause(700);
        shot("mat_1_no_pin");
        close();
        give(ItemStack.EMPTY, stack("ubesdelight:rolling_pin_wood", 1), new ItemStack(Items.WHEAT, 12));
        open(pos);
        point(pos, 8, 1, 14);
        pause(500);
        shot("mat_2_empty");
        lay(pos, "minecraft:bread");
        shot("mat_3_wheat");
        roll(pos, "mat_4_bread");
        pause(150);
        shot("mat_5_bread_done");
        pause(1500);
        lay(pos, "ubesdelight:pandesal");
        shot("mat_6_dough");
        onClient(() -> FocusScreen.forcedMouse = new double[]{71, 121});
        pause(200);
        click();
        pause(1500);
        shot("mat_6b_book");
        onClient(() -> FocusScreen.forcedMouse = new double[]{300, 30});
        pause(100);
        click();
        pause(1200);
        roll(pos, "mat_7_dough");
        roll(pos, null);
        shot("mat_8_dough_flat");
        report("mat", pos);
        close();
    }

    // Hands

    private void drag(BlockPos pos, int side, String name) {
        Vec3[] ends = ends(pos, side);
        point(ends[0]);
        pause(250);
        leftDown();
        for (int i = 1; i <= DRAG_STEPS; i++) {
            point(ends[0].lerp(ends[1], i / (double) DRAG_STEPS));
            pause(60);
            if (i == DRAG_STEPS / 2) {
                shot(name);
            }
        }
        pause(250);
        leftUp();
    }

    private void aim(BlockPos pos, int side, int ignored, float share) {
        Vec3[] ends = ends(pos, side);
        point(ends[0].lerp(ends[1], share));
    }

    /** The ends of a cut in the world, asked from the plan the player sees. */
    private Vec3[] ends(BlockPos pos, int side) {
        return minecraft.submit(() -> {
            Pastry pastry = Pastry.of(minecraft.level.getBlockState(pos)).orElseThrow();
            SceneFrame frame = new SceneFrame(pos, (x, y, z) -> Vec3.atLowerCornerOf(pos).add(x / 16, y / 16, z / 16));
            CutPlan.Mark mark = CutPlan.of(minecraft.level, pos, frame, pastry).marks().get(side);
            return new Vec3[]{inWorld(pos, mark.from()), inWorld(pos, mark.to())};
        }).join();
    }

    private static Vec3 inWorld(BlockPos pos, Vector3f pixels) {
        return Vec3.atLowerCornerOf(pos).add(pixels.x / 16, pixels.y / 16, pixels.z / 16);
    }

    private void roll(BlockPos pos, String name) {
        point(pos, 8, 2, 3);
        pause(200);
        leftDown();
        for (int i = 1; i <= DRAG_STEPS; i++) {
            point(pos, 8, 2, 3 + 9F * i / DRAG_STEPS);
            pause(45);
            if (i == DRAG_STEPS / 3 && name != null) {
                shot(name);
            }
        }
        leftUp();
        pause(400);
    }

    private void click() {
        leftDown();
        pause(80);
        leftUp();
    }

    private void leftDown() {
        onClient(() -> minecraft.gui.screen().mouseClicked(leftButton(), false));
    }

    private void leftUp() {
        onClient(() -> {
            if (minecraft.gui.screen() != null) {
                minecraft.gui.screen().mouseReleased(leftButton());
            }
        });
    }

    private static MouseButtonEvent leftButton() {
        return new MouseButtonEvent(FocusScreen.forcedMouse[0], FocusScreen.forcedMouse[1], new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0));
    }

    private void point(BlockPos pos, float x, float y, float z) {
        point(inWorld(pos, new Vector3f(x, y, z)));
    }

    private void point(Vec3 world) {
        onClient(() -> {
            Vector2f at = Projector.toScreen(world);
            FocusScreen.forcedMouse = new double[]{at.x, at.y};
        });
        pause(60);
    }

    // The world

    private void makeWorld() {
        onClient(() -> {
            LevelSettings settings = new LevelSettings("pictures", GameType.SURVIVAL,
                    new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
            minecraft.createWorldOpenFlows().createFreshLevel("pictures_" + System.currentTimeMillis(), settings, new WorldOptions(1, false, false),
                    registries -> registries.lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).value()
                            .createWorldDimensions(), new TitleScreen());
        });
        while (minecraft.player == null || minecraft.gui.screen() != null) {
            pause(200);
        }
        onServer(player -> {
            MinecraftServer server = player.level().getServer();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "time set 4000");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), "gamerule advance_time false");
            for (int x = -11; x <= 15; x++) {
                player.level().setBlockAndUpdate(new BlockPos(x, TABLE_Y, 0), Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        });
        pause(4000);
    }

    /** Puts a block on the table, stands the player before it and fills the hand. */
    private BlockPos place(int x, String block, ItemStack held) {
        BlockPos pos = new BlockPos(x, TABLE_Y + 1, 0);
        Block found = BuiltInRegistries.BLOCK.getValue(Identifier.parse(block));
        onServer(player -> {
            player.level().setBlockAndUpdate(pos, found.defaultBlockState());
            player.teleportTo(player.level(), x + 0.5, TABLE_Y, -1.2, Set.of(), 0, 25, true);
        });
        give(held);
        onClient(() -> FocusScreen.forcedMouse = new double[]{5, 5});
        pause(1200);
        return pos;
    }

    private void give(ItemStack... stacks) {
        onServer(player -> {
            player.getInventory().clearContent();
            player.getInventory().setSelectedSlot(0);
            for (int i = 0; i < stacks.length; i++) {
                player.getInventory().setItem(i, stacks[i]);
            }
        });
        pause(300);
    }

    private static ItemStack stack(String id, int count) {
        Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        if (item == Items.AIR) {
            LOGGER.error("PICTURES no item {}", id);
        }
        return new ItemStack(item, count);
    }

    /** Lays the ingredients of the first mat recipe that makes {@code result}, as a hopper would. */
    private void lay(BlockPos pos, String result) {
        onServer(player -> {
            var level = player.level();
            var mat = (BakingMatBlockEntity) level.getBlockEntity(pos);
            var recipe = MatRecipes.all(level).stream()
                    .filter(one -> BuiltInRegistries.ITEM.getKey(one.value().getResultList().getFirst().create().getItem()).getPath()
                            .contains(Identifier.parse(result).getPath())).findFirst();
            if (recipe.isEmpty()) {
                LOGGER.error("PICTURES no mat recipe for {}: {}", result, MatRecipes.all(level).stream().map(one -> one.id().identifier().toString()).toList());
                return;
            }
            recipe.get().value().getIngredients().stream().filter(one -> !one.isEmpty())
                    .forEach(one -> mat.addItem(new ItemStack(one.items().findFirst().orElseThrow())));
        });
        pause(500);
    }

    private void open(BlockPos pos) {
        onClient(() -> minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        pause(1800);
        LOGGER.info("PICTURES opened {} screen {}", pos, minecraft.gui.screen());
    }

    private void close() {
        onClient(() -> {
            if (minecraft.gui.screen() != null) {
                minecraft.gui.screen().onClose();
            }
        });
        pause(1200);
        LOGGER.info("PICTURES closed, screen {}", minecraft.gui.screen());
    }

    private void report(String what, BlockPos pos) {
        onServer(player -> LOGGER.info("PICTURES {}: {} | {}", what, player.level().getBlockState(pos),
                List.copyOf(player.getInventory().getNonEquipmentItems()).stream().filter(one -> !one.isEmpty()).toList()));
    }

    private void shot(String name) {
        shots++;
        onClient(() -> minecraft.gui.toastManager().clear());
        pause(40);
        onClient(() -> Screenshot.grab(new File("."), name + ".png", minecraft.gameRenderer.mainRenderTarget(), 1, message -> {
        }));
    }

    private void onClient(Runnable work) {
        minecraft.submit(work).join();
    }

    private void onServer(Consumer<ServerPlayer> work) {
        MinecraftServer server = minecraft.getSingleplayerServer();
        server.submit(() -> work.accept(server.getPlayerList().getPlayers().getFirst())).join();
    }

    private static void pause(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
