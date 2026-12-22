package dev.adamko10.secondcourse.mixin;

import dev.adamko10.secondcourse.slice.DropCatcher;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The last moment before an entity joins the world, so an item another mod already took away is not caught as well. */
@Mixin(ServerLevel.class)
abstract class ItemDropMixin {
    @Inject(method = "addEntity", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/entity/PersistentEntitySectionManager;addNewEntity(Lnet/minecraft/world/level/entity/EntityAccess;)Z"))
    private void secondCourse$catchDrop(Entity entity, CallbackInfoReturnable<Boolean> added) {
        if (DropCatcher.takes((ServerLevel) (Object) this, entity)) {
            added.setReturnValue(false);
        }
    }
}
