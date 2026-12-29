package furtivium.mixin;

import furtivium.combat.ParryLogic;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Parries Arrows And Tridents
 */
@Mixin(ProjectileEntity.class)
public abstract class ProjectileEntityMixin {

    @Inject(method = "onCollision", at = @At("HEAD"), cancellable = true)
    private void furtivium$parryProjectile(HitResult hit, CallbackInfo ci) {
        if (!(hit instanceof EntityHitResult entityHit)) return;
        if (!(entityHit.getEntity() instanceof ServerPlayerEntity player)) return;
        if (!ParryLogic.tryConsumeParry(player)) return;

        ParryLogic.reflectProjectile(player, (ProjectileEntity) (Object) this);
        ci.cancel(); // no damage, no bounce, no discard
    }
}