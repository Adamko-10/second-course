package dev.adamko10.secondcourse.mixin.test;

import dev.adamko10.secondcourse.gametest.TestPlayers;
import dev.adamko10.secondcourse.slice.CakeClicks;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every player of a test is one that Fabric calls fake; those that play a person must not count as a machine. */
@Mixin(value = CakeClicks.class, remap = false)
abstract class CakeClicksMixin {
    @Inject(method = "isMachine", at = @At("HEAD"), cancellable = true)
    private static void secondCourse$isPerson(Player player, CallbackInfoReturnable<Boolean> result) {
        if (TestPlayers.PEOPLE.contains(player.getUUID())) {
            result.setReturnValue(false);
        }
    }
}
