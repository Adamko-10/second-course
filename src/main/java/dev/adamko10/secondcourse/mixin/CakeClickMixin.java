package dev.adamko10.secondcourse.mixin;

import dev.adamko10.secondcourse.slice.CakeClicks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import vectorwing.farmersdelight.common.item.KnifeItem;

/** Farmer's Delight's listener that cuts the vanilla cake lets the clicks pass that open our station. */
@Mixin(value = KnifeItem.KnifeEvents.class, remap = false)
abstract class CakeClickMixin {
    @Inject(method = "onCakeInteraction", at = @At("HEAD"), cancellable = true)
    private static void secondCourse$leaveToStation(Player player, Level level, InteractionHand hand, BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> result) {
        if (CakeClicks.opensStation(player, level, hand, hit)) {
            result.setReturnValue(InteractionResult.PASS);
        }
    }

    /** Not required: a version of Farmer's Delight that looks at the clicked block needs no help. */
    @Redirect(method = "onCakeInteraction", require = 0, at = @At(value = "INVOKE", remap = true,
            target = "Lnet/minecraft/world/entity/player/Player;blockPosition()Lnet/minecraft/core/BlockPos;"))
    private static BlockPos secondCourse$whereTheCakeIs(Player self, Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        return CakeClicks.cakeOf(level, hit, self.blockPosition());
    }
}
