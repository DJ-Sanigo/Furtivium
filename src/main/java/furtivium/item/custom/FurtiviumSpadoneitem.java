package furtivium.item.custom;

import furtivium.item.ModToolMaterial;
import furtivium.item.TwoHandedItem;
import net.fabricmc.fabric.api.item.v1.FabricItemSettings;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.world.World;

public class FurtiviumSpadoneitem extends SwordItem implements TwoHandedItem {

    // Timing configuration (20 ticks = 1 second)
    /** How long the block lasts, and therefore how long the parry window is. */
    public static final int PARRY_WINDOW = 15;
    /** Cooldown applied when the block starts. A successful parry refunds it. */
    public static final int PARRY_COOLDOWN = 30;

    // Parry rewards
    /** Melee damage sent back at the attacker, as a multiple of the damage you would have taken (2.0 = double). */
    public static final float REFLECT_DAMAGE_MULTIPLIER = 1.5F;
    /** Health restored on ANY successful parry, melee or projectile (half-hearts: 4 = 2 hearts). */
    public static final float PARRY_HEAL = 4.0F;
    /** How long a melee parry stuns the attacker (20 ticks = 1 second). */
    public static final int STUN_TICKS = 40;

    public FurtiviumSpadoneitem(ModToolMaterial material, int attackDamage, float attackSpeed, FabricItemSettings settings) {
        super(material, attackDamage, attackSpeed, settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        if (user.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }

        // Server only, so the player doesn't hear it twice
        if (!world.isClient) {
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ENTITY_WARDEN_TENDRIL_CLICKS, SoundCategory.PLAYERS, 1.0F, 2.5F);
        }

        user.getItemCooldownManager().set(this, PARRY_COOLDOWN);
        user.setCurrentHand(hand);

        return TypedActionResult.consume(stack);
    }

    /** Block length == parry window, so the use timer is the parry timer (no NBT needed). */
    @Override
    public int getMaxUseTime(ItemStack stack) {
        return PARRY_WINDOW;
    }

}