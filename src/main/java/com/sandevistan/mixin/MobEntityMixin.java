package com.sandevistan.mixin;

import com.sandevistan.SandevistanMod;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.MobEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEntity.class)
public abstract class MobEntityMixin {
    // Медленное время: ближний бой мобов срабатывает реже. Тик моба не отменяется.
    @Inject(method = "tryAttack", at = @At("HEAD"), cancellable = true, require = 0)
    private void sandevistan$slowMelee(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (SandevistanMod.shouldDropAction((Entity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
