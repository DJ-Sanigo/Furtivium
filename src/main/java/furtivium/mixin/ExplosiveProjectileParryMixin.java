package furtivium.mixin;

import furtivium.combat.ParryLogic;
import net.minecraft.entity.projectile.DragonFireballEntity;
import net.minecraft.entity.projectile.FireballEntity;
import net.minecraft.entity.projectile.LlamaSpitEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.SmallFireballEntity;
import net.minecraft.entity.projectile.WitherSkullEntity;
import net.minecraft.entity.projectile.thrown.EggEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({
        SmallFireballEntity.class,   // blaze fireballs
        FireballEntity.class,        // ghast fireballs
        WitherSkullEntity.class,
        SnowballEntity.class,
        EggEntity.class,
        LlamaSpitEntity.class
})
public abstract class ExplosiveProjectileParryMixin {

    @Inject(method = "onCollision", at = @At("HEAD"), cancellable = true, require = 0)
    private void furtivium$parryOverride(HitResult hit, CallbackInfo ci) {
        if (!(hit instanceof EntityHitResult entityHit)) return;
        if (!(entityHit.getEntity() instanceof ServerPlayerEntity player)) return;
        if (!ParryLogic.tryConsumeParry(player)) return;

        ParryLogic.reflectProjectile(player, (ProjectileEntity) (Object) this);
        ci.cancel(); // skip the override's discard/explode, and the base hit
    }
}