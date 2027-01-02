package furtivium.combat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.Item;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;

/**
 * Parry visuals and shared helpers. The per-weapon numbers (reflect multiplier, heal, stun length,
 * window, cooldown) live on the weapon classes and are looked up through ParryWeapons.
 */
public class ParryEffects {

    // Projectile reflection configuration (shared by every parry weapon)
    /** Reflected projectiles fly at least this fast... */
    public static final double PROJECTILE_MIN_SPEED = 1.0;
    /** ...and are multiplied by this, so parried shots come back a bit harder. */
    public static final double PROJECTILE_SPEED_MULTIPLIER = 2.0;

    // Identify the attacking entity
    public static LivingEntity getAttacker(DamageSource source) {
        Entity attacker = source.getAttacker();

        if (attacker instanceof LivingEntity living) {
            return living;
        }

        return null;
    }

    /** The damage sent back at the attacker, using the parrying weapon's own multiplier. */
    public static float calculateReflectedDamage(Item weapon, float incomingDamage) {
        return incomingDamage * ParryWeapons.reflectMultiplier(weapon);
    }

    public static void spawnParryParticles(LivingEntity player) {
        if (!(player.getWorld() instanceof ServerWorld world)) {
            return;
        }

        world.spawnParticles(
                ParticleTypes.FLASH, player.getX(), player.getY() + 1.0, player.getZ(),
                5, 0.5, 0.5, 0.5, 0.1
        );

        world.spawnParticles(
                ParticleTypes.SCULK_CHARGE_POP, player.getX(), player.getY() + 1.0, player.getZ(),
                30, 0.5, 0.5, 0.5, 0.1
        );
    }

    public static void playParrySound(LivingEntity player) {
        player.getWorld().playSound(
                null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BLOCK_AMETHYST_CLUSTER_BREAK, SoundCategory.PLAYERS, 5.0F, 2.5F
        );
    }
}