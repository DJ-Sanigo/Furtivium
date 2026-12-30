package furtivium.item.custom;

import furtivium.combat.LungeEffects;
import furtivium.combat.LungeTracker;
import furtivium.network.LungeInput;
import net.minecraft.client.item.TooltipContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterial;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.UseAction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Base class for chargeable multi-lunge weapons. All numbers come from the item's LungeStats, so
 * every weapon that extends this class gets the HUD, hover and input handling for free:
 *
 *  - Hold right-click to charge. Hold longer for more damage.
 *  - Release inside the "perfect window" for the biggest hit, plus a heal.
 *  - Move (WASD) while releasing to lunge that way. No input = a stationary stab.
 *  - Up to maxLunges lunges per chain; each needs a fresh press-and-hold. The cooldown starts
 *    after the last lunge, or when the chain window runs out.
 */
public class LungeWeaponItem extends SwordItem {

    // NBT keys on the stack (public so the HUD can read the chain state)
    public static final String KEY_LUNGES = "LungesUsed";
    public static final String KEY_CHAIN_END = "ChainEnd";
    public static final String KEY_READY_AT = "ReadyAt";

    private final LungeStats stats;

    /** Uses the default (original rapier) stats. */
    public LungeWeaponItem(ToolMaterial material, int attackDamage, float attackSpeed, Settings settings) {
        this(material, attackDamage, attackSpeed, settings, LungeStats.DEFAULT);
    }

    public LungeWeaponItem(ToolMaterial material, int attackDamage, float attackSpeed, Settings settings,
                           LungeStats stats) {
        super(material, attackDamage, attackSpeed, settings);
        this.stats = stats;
    }

    public LungeStats getStats() {
        return this.stats;
    }

    @Override
    public UseAction getUseAction(ItemStack stack) {
        return UseAction.SPEAR; // pulled-back stabbing pose
    }

    @Override
    public int getMaxUseTime(ItemStack stack) {
        return 72000; // effectively "hold as long as you like"
    }

    @Override
    public void appendTooltip(ItemStack stack, @Nullable World world, List<Text> tooltip, TooltipContext context) {
        super.appendTooltip(stack, world, tooltip, context);
        tooltip.add(Text.literal("Lunges: " + stats.maxLunges()).formatted(Formatting.GRAY));
        tooltip.add(Text.literal(String.format("Cooldown: %.1fs", stats.cooldownTicks() / 20.0)).formatted(Formatting.GRAY));
    }

    // ------------------------------------------------------------------
    // Start charging
    // ------------------------------------------------------------------
    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);

        if (!world.isClient) {
            NbtCompound nbt = stack.getOrCreateNbt();
            long now = world.getTime();

            int used = nbt.getInt(KEY_LUNGES);
            boolean inChain = used > 0 && used < stats.maxLunges() && now <= nbt.getLong(KEY_CHAIN_END);

            if (!inChain) {
                long readyAt = nbt.getLong(KEY_READY_AT);
                if (now < readyAt) {
                    // Show the remaining cooldown on the item, and refuse
                    user.getItemCooldownManager().set(this, (int) (readyAt - now));
                    return TypedActionResult.fail(stack);
                }
                nbt.putInt(KEY_LUNGES, 0); // fresh chain
            }
        }

        user.setCurrentHand(hand);
        return TypedActionResult.consume(stack);
    }

    // ------------------------------------------------------------------
    // While charging: signal the perfect window
    // ------------------------------------------------------------------
    @Override
    public void usageTick(World world, LivingEntity user, ItemStack stack, int remainingUseTicks) {
        if (world.isClient || !(user instanceof ServerPlayerEntity player)) {
            return;
        }

        int held = getMaxUseTime(stack) - remainingUseTicks;

        // Floating mid-air while charging shouldn't build up fall damage (only for the hover's duration)
        if (held <= stats.hoverMaxTicks() && !player.isOnGround()) {
            player.fallDistance = 0.0F;
        }

        if (held == stats.perfectStart()) {
            world.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 1.2F, 1.8F);
            ((ServerWorld) world).spawnParticles(ParticleTypes.ELECTRIC_SPARK,
                    player.getX(), player.getBodyY(0.6), player.getZ(), 12, 0.4, 0.4, 0.4, 0.2);
        }
    }

    // ------------------------------------------------------------------
    // Release: lunge
    // ------------------------------------------------------------------
    @Override
    public void onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient || !(user instanceof ServerPlayerEntity player)) {
            return;
        }

        int held = getMaxUseTime(stack) - remainingUseTicks;
        if (held < stats.minHold()) {
            return; // let go too early: cancelled, nothing spent
        }

        boolean perfect = held >= stats.perfectStart() && held <= stats.perfectEnd();
        float progress = Math.min(1.0F, (held - stats.minHold()) / (float) (stats.maxHold() - stats.minHold()));
        float damage = perfect
                ? stats.perfectDamage()
                : MathHelper.lerp(progress, stats.baseDamage(), stats.maxDamage());

        // Direction held on the keyboard: WASD relative to where you face (following your pitch when
        // freeAim is on), jump = up, sneak = down. No input at all means stand still and stab ahead.
        Vec3d direction = LungeInput.takeDirection(player, stats.freeAim());
        Vec3d reach;
        Vec3d dashVelocity = Vec3d.ZERO;
        int sustain = 0;

        if (direction.lengthSquared() > 1.0E-4) {
            reach = direction;
            dashVelocity = direction.multiply(stats.lungeSpeed());
            sustain = stats.sustainTicks();

            double vy = dashVelocity.y;
            if (sustain == 0 && player.isOnGround() && vy < 0.2) {
                vy = 0.2; // small hop so ground friction doesn't eat a one-burst dash
            }

            player.setVelocity(dashVelocity.x, vy, dashVelocity.z);
            player.velocityModified = true;
            player.fallDistance = 0.0F;
            player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
        } else {
            Vec3d look = player.getRotationVec(1.0F);
            reach = new Vec3d(look.x, 0.0, look.z).normalize();
        }

        LungeTracker.start(player, stats.lungeTicks(), damage, perfect, stats.perfectHeal(),
                reach, dashVelocity, sustain, stats.sonicTrail(), stats.enderTrail());
        LungeEffects.release((ServerWorld) world, player, reach, perfect, stats.startBurst());
        updateChain(stack, player, world.getTime());

        world.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ITEM_TRIDENT_RIPTIDE_2, SoundCategory.PLAYERS, 1.0F, perfect ? 1.5F : 1.1F);
        ((ServerWorld) world).spawnParticles(ParticleTypes.SWEEP_ATTACK,
                player.getX() + reach.x, player.getBodyY(0.5), player.getZ() + reach.z, 1, 0.0, 0.0, 0.0, 0.0);
    }

    /** Records the lunge and starts the cooldown if this was the last one in the chain. */
    private void updateChain(ItemStack stack, ServerPlayerEntity player, long now) {
        NbtCompound nbt = stack.getOrCreateNbt();
        int used = nbt.getInt(KEY_LUNGES) + 1;
        nbt.putInt(KEY_LUNGES, used);

        if (used >= stats.maxLunges()) {
            nbt.putLong(KEY_CHAIN_END, now);
            nbt.putLong(KEY_READY_AT, now + stats.cooldownTicks());
            player.getItemCooldownManager().set(this, stats.cooldownTicks());
        } else {
            long chainEnd = now + stats.chainWindowTicks();
            nbt.putLong(KEY_CHAIN_END, chainEnd);
            // If the player never uses the rest of the chain, the cooldown runs from when the window ends
            nbt.putLong(KEY_READY_AT, chainEnd + stats.cooldownTicks());
        }
    }
}