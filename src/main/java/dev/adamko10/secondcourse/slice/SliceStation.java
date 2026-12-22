package dev.adamko10.secondcourse.slice;

import com.pockyl.diegesis.api.Diegesis;
import com.pockyl.diegesis.api.station.StationType;
import dev.adamko10.secondcourse.SecondCourse;
import dev.adamko10.secondcourse.SecondCourseConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;

/** A pie or cake: its slices are cut by hand. */
public final class SliceStation {
    public static final ResourceLocation ID = SecondCourse.id("slice");

    /** Cut the slice {@link #GONE} names. */
    public static final String ACTION_CUT = "cut";
    /** Eat the slice {@link #GONE} names straight from the dish. */
    public static final String ACTION_EAT = "eat";
    /** How many slices were gone when the player acted: the server refuses when somebody else was faster. */
    public static final String GONE = "gone";

    /** A slice was cut ({@link #GONE} tells which), or eaten. */
    public static final ResourceLocation EFFECT_CUT = SecondCourse.id("slice_cut");
    public static final ResourceLocation EFFECT_EATEN = SecondCourse.id("slice_eaten");

    /** The scene's node that takes the mouse and stands for the whole pie or cake. */
    public static final String NODE_DISH = "dish";

    public static final StationType TYPE = Diegesis.station(ID)
            .blocks(Pastry::blocks)
            .tag(Pastry.SLICEABLE)
            .when(state -> Pastry.of(state).isPresent())
            .openWhen(SliceStation::opens)
            .logic(station -> new SliceLogic())
            .orientation(StationType.Orientation.PLAYER)
            .build();

    private SliceStation() {
    }

    public static void register() {
        Diegesis.register(TYPE);
    }

    /**
     * After every mod is made: listeners of the same priority are called in the order they came, Forge makes the mods side by side,
     * and {@link CakeClicks#giveBack} must come after Farmer's Delight's own.
     */
    public static void listen() {
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, DropCatcher::onEntityJoin);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, CakeClicks::hide);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.NORMAL, true, PlayerInteractEvent.RightClickBlock.class, CakeClicks::giveBack);
    }

    /**
     * With a knife in the hand, or an empty hand and a knife somewhere in the inventory. Sneaking, any other item, or the station
     * switched off leaves the block its own use, so a slice can always be eaten the normal way.
     */
    public static boolean opens(Player player, BlockPos pos, BlockState state) {
        if (!SecondCourseConfig.slice() || player.isSecondaryUseActive()) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        return Knives.isKnife(held) || held.isEmpty() && !Knives.find(player).isEmpty();
    }
}
