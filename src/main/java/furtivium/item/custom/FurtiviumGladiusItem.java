package furtivium.item.custom;

import net.minecraft.item.ToolMaterial;

/** Lunge weapon: 3 lunges, 20 s cooldown. All behaviour lives in LungeWeaponItem. */
public class FurtiviumGladiusItem extends LungeWeaponItem {

    private static final LungeStats STATS = LungeStats.builder()
            // Chain
            .maxLunges(2)
            .chainWindowTicks(50)       // 2.5 s to start the next lunge
            .cooldownTicks(400)         // 20 s
            // Hold timing
            .minHold(6)
            .perfectStart(22)
            .perfectEnd(27)
            .maxHold(40)
            // Damage (half-hearts)
            .baseDamage(5.0F)
            .maxDamage(8.0F)
            .perfectDamage(13.0F)
            .perfectHeal(0.0f)
            // Movement
            .hoverMaxTicks(30)
            .lungeSpeed(1.5)
            .lungeTicks(10)
            .freeAim(true)
            .sustainTicks(5)
            // Cosmetic
            .sonicTrail(true)
            .startBurst(true)
            .enderTrail(false)
            .build();

    public FurtiviumGladiusItem(ToolMaterial material, int attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings, STATS);
    }
}