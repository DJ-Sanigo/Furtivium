package furtivium.combat;

import furtivium.network.ParryNetworking;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.DamageUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ExplosiveProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.util.math.Vec3d;

/** Shared parry logic used by both the melee mixin and the projectile mixins. */
public final class ParryLogic {

    /** Guards against infinite reflect ping-pong between two parrying players. */
    private static final ThreadLocal<Boolean> REFLECTING = ThreadLocal.withInitial(() -> false);

    private ParryLogic() {}

    /**
     * Returns true if the player is inside a valid parry window, and consumes it:
     * ends the block, refunds the cooldown, heals the player and plays the effects.
     * Server side only.
     */
    public static boolean tryConsumeParry(PlayerEntity player) {
        if (player.getWorld().isClient || !player.isUsingItem()) {
            return false;
        }

        ItemStack stack = player.getActiveItem();
        if (!ParryWeapons.is(stack.getItem())) {
            return false;
        }

        int elapsed = stack.getMaxUseTime() - player.getItemUseTimeLeft();
        if (elapsed < 0 || elapsed > ParryWeapons.window(stack.getItem())) {
            return false;
        }

        // One parry per block: ending the block also stops any further damage reduction
        player.stopUsingItem();
        player.getItemCooldownManager().remove(stack.getItem());

        ParryEffects.spawnParryParticles(player);
        ParryEffects.playParrySound(player);

        // Heal on ANY successful parry (melee or projectile), and report it to the HUD
        float healthBefore = player.getHealth();
        player.heal(ParryWeapons.heal(stack.getItem()));
        ParryNetworking.sendSuccess(player, player.getHealth() - healthBefore);

        return true;
    }

    /** Damage the player would have taken after armor, enchantments and Resistance. */
    public static float wouldHaveTaken(PlayerEntity player, DamageSource source, float amount) {
        float dmg = amount;

        if (!source.isIn(DamageTypeTags.BYPASSES_ARMOR)) {
            dmg = DamageUtil.getDamageLeft(dmg, player.getArmor(),
                    (float) player.getAttributeValue(EntityAttributes.GENERIC_ARMOR_TOUGHNESS));
        }

        if (!source.isIn(DamageTypeTags.BYPASSES_ENCHANTMENTS)) {
            int protection = EnchantmentHelper.getProtectionAmount(player.getArmorItems(), source);
            if (protection > 0) {
                dmg = DamageUtil.getInflictedDamage(dmg, protection);
            }
        }

        if (!source.isIn(DamageTypeTags.BYPASSES_RESISTANCE) && player.hasStatusEffect(StatusEffects.RESISTANCE)) {
            int k = (player.getStatusEffect(StatusEffects.RESISTANCE).getAmplifier() + 1) * 5;
            dmg = Math.max(dmg * (25 - k) / 25.0F, 0.0F);
        }

        return dmg;
    }

    public static void reflectDamage(PlayerEntity player, LivingEntity attacker, float damage) {
        if (REFLECTING.get()) {
            return;
        }

        REFLECTING.set(true);
        try {
            attacker.damage(player.getDamageSources().playerAttack(player), damage);
        } finally {
            REFLECTING.set(false);
        }
    }

    /** Sends a parried projectile back along the player's look direction. */
    public static void reflectProjectile(PlayerEntity player, ProjectileEntity projectile) {
        Vec3d look = player.getRotationVec(1.0F);
        double speed = Math.max(projectile.getVelocity().length(), ParryEffects.PROJECTILE_MIN_SPEED)
                * ParryEffects.PROJECTILE_SPEED_MULTIPLIER;

        projectile.setOwner(player); // kill credit, and it can't hurt the parrier
        projectile.setPosition(player.getEyePos().add(look));
        projectile.setVelocity(look.x, look.y, look.z, (float) speed, 0.0F);
        projectile.velocityModified = true; // sync to clients

        // Fireballs and wither skulls keep accelerating along their own power vector,
        // so it has to be redirected too or they curve back toward the player.
        if (projectile instanceof ExplosiveProjectileEntity explosive) {
            explosive.powerX = look.x * 0.1;
            explosive.powerY = look.y * 0.1;
            explosive.powerZ = look.z * 0.1;
        }
    }
}