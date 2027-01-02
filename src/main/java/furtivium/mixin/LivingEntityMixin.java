package furtivium.mixin;

import furtivium.combat.ParryEffects;
import furtivium.combat.ParryLogic;
import furtivium.combat.ParryWeapons;
import furtivium.combat.StunTracker;
import furtivium.item.custom.FurtiviumGlaiveItem;
import furtivium.item.custom.VoidTouchedFurtiviumGlaiveItem;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.Item;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    /** Glaive damage reduction while blocking. Void-touched is checked first so it wins. */
    @ModifyVariable(
            method = "damage",
            at = @At("HEAD"),
            ordinal = 0,
            argsOnly = true
    )
    private float blockDamage(float amount, DamageSource source) {

        LivingEntity self = (LivingEntity) (Object) this;

        if (!(self instanceof PlayerEntity player) || !player.isUsingItem()) {
            return amount;
        }

        Item item = player.getActiveItem().getItem();

        if (item instanceof VoidTouchedFurtiviumGlaiveItem) {
            return amount * 0.05F;
        }

        if (item instanceof FurtiviumGlaiveItem) {
            return amount * 0.25F;
        }

        return amount;
    }

    /** Hit sounds while blocking with either glaive. */
    @Inject(method = "damage", at = @At("RETURN"))
    private void playBlockingSound(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {

        if (!((Object) this instanceof PlayerEntity player)) {
            return;
        }

        if (player.getWorld().isClient || !cir.getReturnValue() || !player.isUsingItem()) {
            return;
        }

        Item item = player.getActiveItem().getItem();

        if (item instanceof FurtiviumGlaiveItem || item instanceof VoidTouchedFurtiviumGlaiveItem) {

            player.getWorld().playSound(
                    null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_WARDEN_HURT, SoundCategory.PLAYERS, 2F, 1.0F
            );

            player.getWorld().playSound(
                    null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_BREAK, SoundCategory.PLAYERS, 3F, 3.0F
            );
        }
    }

    /** Spadone parry against melee and other non-projectile damage. */
    @Inject(method = "damage", at = @At("HEAD"), cancellable = true)
    private void tryParry(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {

        if (!((Object) this instanceof PlayerEntity player)) {
            return;
        }

        // Fall damage, void, etc. shouldn't eat a parry
        if (source.isIn(DamageTypeTags.BYPASSES_SHIELD)) {
            return;
        }

        // Remember which weapon is parrying: a successful parry ends the block and clears the active item
        Item parryWeapon = player.getActiveItem().getItem();

        // Validates the window, ends the block, refunds cooldown, heals, plays effects
        if (!ParryLogic.tryConsumeParry(player)) {
            return;
        }

        // Reflect melee damage. Projectiles are returned by the projectile mixins instead.
        LivingEntity attacker = ParryEffects.getAttacker(source);
        if (attacker != null && !(source.getSource() instanceof ProjectileEntity)) {
            float wouldHaveTaken = ParryLogic.wouldHaveTaken(player, source, amount);
            ParryLogic.reflectDamage(player, attacker, ParryEffects.calculateReflectedDamage(parryWeapon, wouldHaveTaken));

            // Melee parry: stun whoever swung, if they survived the reflected hit
            if (attacker.isAlive()) {
                StunTracker.stun(attacker, ParryWeapons.stunTicks(parryWeapon));
            }
        }

        // Completely cancel the incoming damage
        cir.setReturnValue(true);
    }
}