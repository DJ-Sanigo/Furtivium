package furtivium.block.custom;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.AreaEffectCloudEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.WardenEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

import java.util.List;

/**
 * A mushroom that bursts into a spore cloud when something walks into it, or when it is broken
 * without Silk Touch. Silk Touch lets you pick it up safely (see the loot table).
 */
public class SculkSporeShroomCluster extends PlantBlock {

    // --- Tuning ---
    public static final double RADIUS = 3.0;              // knockback / damage radius
    public static final double KNOCKBACK = 0.0;
    public static final float BURST_DAMAGE = 0.0F;        // set to 0 for no direct damage
    public static final float CLOUD_RADIUS = 2.5F;
    public static final int CLOUD_DURATION = 60;         // ticks the lingering spores last
    public static final boolean SNEAKING_AVOIDS_TOUCH = false;

    private static final VoxelShape SHAPE = Block.createCuboidShape(4, 0, 4, 12, 9, 12);

    public SculkSporeShroomCluster(Settings settings) {
        super(settings);
    }

    @Override
    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    /** Can be planted on sculk, or on any block with a solid top. */
    @Override
    protected boolean canPlantOnTop(BlockState floor, BlockView world, BlockPos pos) {
        return floor.isOf(Blocks.SCULK) || floor.isSideSolidFullSquare(world, pos, Direction.UP);
    }

    // ------------------------------------------------------------------
    // Trigger 1: touched
    // ------------------------------------------------------------------
    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (!(world instanceof ServerWorld serverWorld)) {
            return;
        }
        if (!(entity instanceof LivingEntity living) || isImmune(living)) {
            return;
        }
        if (SNEAKING_AVOIDS_TOUCH && living.isSneaking()) {
            return;
        }

        burst(serverWorld, pos);
        serverWorld.breakBlock(pos, false, entity); // consumed, no drop
    }

    // ------------------------------------------------------------------
    // Trigger 2: broken by a player without Silk Touch
    // ------------------------------------------------------------------
    @Override
    public void onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (world instanceof ServerWorld serverWorld
                && !player.isCreative()
                && EnchantmentHelper.getLevel(Enchantments.SILK_TOUCH, player.getMainHandStack()) <= 0) {
            burst(serverWorld, pos);
        }
        super.onBreak(world, pos, state, player);
    }

    // ------------------------------------------------------------------
    // The burst itself
    // ------------------------------------------------------------------
    public static void burst(ServerWorld world, BlockPos pos) {
        Vec3d center = Vec3d.ofCenter(pos);

        // 1. Shove everything nearby away from the mushroom
        Box area = new Box(pos).expand(RADIUS);
        List<LivingEntity> targets = world.getEntitiesByClass(LivingEntity.class, area,
                e -> e.isAlive() && !isImmune(e) && e.squaredDistanceTo(center) <= RADIUS * RADIUS);

        for (LivingEntity target : targets) {
            Vec3d away = target.getPos().subtract(center).multiply(1.0, 0.0, 1.0);
            if (away.lengthSquared() < 1.0E-4) {
                // Standing right on top of it: pick a random direction
                away = new Vec3d(world.random.nextDouble() - 0.5, 0.0, world.random.nextDouble() - 0.5);
            }
            away = away.normalize().multiply(KNOCKBACK);

            target.addVelocity(away.x, 0.35, away.z);
            target.velocityModified = true;
            if (target instanceof ServerPlayerEntity player) {
                player.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(player));
            }

            if (BURST_DAMAGE > 0.0F) {target.damage(world.getDamageSources().magic(), BURST_DAMAGE);
            }
        }

        // 2. Leave a lingering spore cloud. Anything standing in it gets the effects.
        AreaEffectCloudEntity cloud = new AreaEffectCloudEntity(world, center.x, center.y, center.z);
        cloud.setParticleType(ParticleTypes.SPORE_BLOSSOM_AIR);
        cloud.setRadius(CLOUD_RADIUS);
        cloud.setRadiusGrowth(-CLOUD_RADIUS / CLOUD_DURATION); // shrinks away over its lifetime
        cloud.setDuration(CLOUD_DURATION);
        cloud.setWaitTime(0);
        cloud.addEffect(new StatusEffectInstance(StatusEffects.DARKNESS, 100, 0));
        world.spawnEntity(cloud);

        // 3. Visuals and sound
        world.spawnParticles(ParticleTypes.SPORE_BLOSSOM_AIR, center.x, center.y + 0.3, center.z, 80, 1.2, 0.6, 1.2, 0.05);
        world.spawnParticles(ParticleTypes.SCULK_CHARGE_POP, center.x, center.y + 0.3, center.z, 25, 0.5, 0.3, 0.5, 0.1);

        world.playSound(null, center.x, center.y, center.z, SoundEvents.BLOCK_SCULK_CATALYST_BLOOM, SoundCategory.BLOCKS, 1.5F, 1.2F);

    }

    /** Sculk creatures and players who can't be hurt aren't affected. */
    private static boolean isImmune(LivingEntity entity) {
        if (entity instanceof WardenEntity) {
            return true;
        }
        return entity instanceof PlayerEntity player && (player.isCreative() || player.isSpectator());
    }
}