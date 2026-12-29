package furtivium.item.custom;

import net.minecraft.item.ToolMaterial;

/** The original rapier: a lunge weapon with the default stats (or your own). */
public class LungeRapierItem extends LungeWeaponItem {

    public LungeRapierItem(ToolMaterial material, int attackDamage, float attackSpeed, Settings settings) {
        super(material, attackDamage, attackSpeed, settings, LungeStats.DEFAULT);
    }

    public LungeRapierItem(ToolMaterial material, int attackDamage, float attackSpeed, Settings settings,
                           LungeStats stats) {
        super(material, attackDamage, attackSpeed, settings, stats);
    }
}