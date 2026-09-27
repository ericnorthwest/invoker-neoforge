package dev.pavel.invoker;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.ForgeConfigSpec.Builder;
import net.minecraftforge.common.ForgeConfigSpec.DoubleValue;

public final class InvokerConfig {
   public static final ForgeConfigSpec SPEC;
   public static final DoubleValue DAMAGE;
   public static final DoubleValue COOLDOWN;

   static {
      Builder b = new Builder();
      DAMAGE = b.comment("Spell damage multiplier. Minecraft damage points: 2 points = 1 heart.").defineInRange("damageMultiplier", 1.0, 0.1, 20.0);
      COOLDOWN = b.comment("Cooldown multiplier; practice mode ignores cooldowns.").defineInRange("cooldownMultiplier", 1.0, 0.1, 10.0);
      SPEC = b.build();
   }
}
