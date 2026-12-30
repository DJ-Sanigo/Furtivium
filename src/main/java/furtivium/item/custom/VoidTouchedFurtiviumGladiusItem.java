package furtivium.item.custom;

import net.minecraft.item.ToolMaterial;

/** Lunge weapon: 5 lunges, 10 s cooldown, wider perfect window. All behaviour lives in LungeWeaponItem. */
public class VoidTouchedFurtiviumGladiusItem extends LungeWeaponItem {

    private static final LungeStats STATS = LungeStats.builder()
            // Chain
            .maxLunges(5)
            .chainWindowTicks(100)      // 5 s to start the next lunge
            .cooldownTicks(200)         // 10 s
            // Hold timing
            .minHold(5)
            .perfectStart(11)
            .perfectEnd(13)
            .maxHold(50)
            // Damage (half-hearts)
            .baseDamage(5.0F)
            .maxDamage(10.0F)
            .perfectDamage(15.0F)
            .perfectHeal(6.0f)
            // Movement
            .hoverMaxTicks(75)
            .lungeSpeed(1.75)
            .lungeTicks(15)
            .sustainTicks(10)
            .freeAim(true)
            // Cosmetic
            .enderTrail(true)
            .startBurst(true)
            .sonicTrail(true)
            .build();

    public VoidTouchedFurtiviumGladiusItem(ToolMaterial material, int attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings, STATS);
    }
}