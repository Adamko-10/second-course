package dev.adamko10.secondcourse.mixin;

import dev.adamko10.secondcourse.slice.CakeClicks;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vectorwing.farmersdelight.common.item.KnifeItem;

/** Farmer's Delight's cut of the vanilla cake steps back for a click that opens our station. Fabric's event can't skip one listener. */
@Mixin(KnifeItem.KnifeEvents.class)
abstract class CakeKnifeMixin {
    @Inject(method = "onCakeInteraction", at = @At("HEAD"), cancellable = true)
    private static void second_course$leaveToTheStation(Player player, Level level, InteractionHand hand, BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> result) {
        if (CakeClicks.opensStation(player, level, hand, hit)) {
            result.setReturnValue(InteractionResult.PASS);
        }
    }
}
