package furtivium.item.custom;

/**
 * Every tunable number for a lunge weapon. Give each item its own LungeStats and the item, the HUD,
 * the hover and the damage tracker all follow it automatically.
 *
 * Build one with LungeStats.builder(); anything you don't set keeps the default (the original rapier).
 */
public record LungeStats(
        // --- Chain ---
        int maxLunges,          // lunges per chain
        int chainWindowTicks,   // time allowed to start the next lunge
        int cooldownTicks,      // cooldown after the chain ends
        // --- Hold timing, in ticks (20 = 1 second) ---
        int minHold,            // release earlier than this and the lunge cancels
        int perfectStart,       // perfect window opens
        int perfectEnd,         // perfect window closes (inclusive)
        int maxHold,            // damage stops growing here
        // --- Damage (half-hearts) ---
        float baseDamage,
        float maxDamage,
        float perfectDamage,
        float perfectHeal,      // health restored on a perfect hit
        // --- Movement ---
        double lungeSpeed,      // blocks per tick
        int lungeTicks,         // how long the lunge can hit things
        int sustainTicks,       // 0 = one burst that friction slows; >0 = hold full speed for this many ticks
        int hoverMaxTicks,      // how long you can float while charging mid-air
        boolean freeAim,        // true: forward follows where you look (up and down too); false: flat only
        boolean sonicTrail,     // leave a trail of Warden sonic boom particles along the dash
        boolean enderTrail,     // also leave a trail of ender (portal) particles
        boolean startBurst      // dense particle burst at the moment you release
) {

    /** The original rapier's numbers. */
    public static final LungeStats DEFAULT = builder().build();

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private int maxLunges = 3;
        private int chainWindowTicks = 100;
        private int cooldownTicks = 520;
        private int minHold = 6;
        private int perfectStart = 22;
        private int perfectEnd = 27;
        private int maxHold = 40;
        private float baseDamage = 5.0F;
        private float maxDamage = 8.0F;
        private float perfectDamage = 13.0F;
        private float perfectHeal = 4.0F;
        private double lungeSpeed = 1.6;
        private int lungeTicks = 6;
        private int sustainTicks = 0;
        private int hoverMaxTicks = 50;
        private boolean freeAim = true;
        private boolean sonicTrail = true;
        private boolean enderTrail = false;
        private boolean startBurst = true;

        public Builder maxLunges(int v) { this.maxLunges = v; return this; }
        public Builder chainWindowTicks(int v) { this.chainWindowTicks = v; return this; }
        public Builder cooldownTicks(int v) { this.cooldownTicks = v; return this; }
        public Builder minHold(int v) { this.minHold = v; return this; }
        public Builder perfectStart(int v) { this.perfectStart = v; return this; }
        public Builder perfectEnd(int v) { this.perfectEnd = v; return this; }
        public Builder maxHold(int v) { this.maxHold = v; return this; }
        public Builder baseDamage(float v) { this.baseDamage = v; return this; }
        public Builder maxDamage(float v) { this.maxDamage = v; return this; }
        public Builder perfectDamage(float v) { this.perfectDamage = v; return this; }
        public Builder perfectHeal(float v) { this.perfectHeal = v; return this; }
        public Builder lungeSpeed(double v) { this.lungeSpeed = v; return this; }
        public Builder lungeTicks(int v) { this.lungeTicks = v; return this; }
        public Builder sustainTicks(int v) { this.sustainTicks = v; return this; }
        public Builder hoverMaxTicks(int v) { this.hoverMaxTicks = v; return this; }
        public Builder freeAim(boolean v) { this.freeAim = v; return this; }
        public Builder sonicTrail(boolean v) { this.sonicTrail = v; return this; }
        public Builder enderTrail(boolean v) { this.enderTrail = v; return this; }
        public Builder startBurst(boolean v) { this.startBurst = v; return this; }

        public LungeStats build() {
            if (maxLunges < 1) {
                throw new IllegalArgumentException("maxLunges must be at least 1");
            }
            if (!(minHold <= perfectStart && perfectStart <= perfectEnd && perfectEnd < maxHold)) {
                throw new IllegalArgumentException(
                        "Hold timing must satisfy minHold <= perfectStart <= perfectEnd < maxHold");
            }
            if (sustainTicks < 0) {
                throw new IllegalArgumentException("sustainTicks can't be negative");
            }

            // Vanilla kicks players for "flying" after ~80 ticks of floating on servers with flight off
            int safeHover = Math.min(hoverMaxTicks, 70);

            // The lunge has to stay active at least as long as the dash is being sustained
            int activeTicks = Math.max(lungeTicks, sustainTicks);

            return new LungeStats(maxLunges, chainWindowTicks, cooldownTicks,
                    minHold, perfectStart, perfectEnd, maxHold,
                    baseDamage, maxDamage, perfectDamage, perfectHeal,
                    lungeSpeed, activeTicks, sustainTicks, safeHover, freeAim, sonicTrail,
                    enderTrail, startBurst);
        }
    }
}