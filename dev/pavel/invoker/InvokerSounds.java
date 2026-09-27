package dev.pavel.invoker;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class InvokerSounds {
   public static final DeferredRegister<SoundEvent> REGISTER = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, "invoker");
   private static final Map<String, RegistryObject<SoundEvent>> EVENTS = new HashMap<>();

   public static void play(ServerLevel l, Vec3 p, String id) {
      InvokerLogic.sound(l, p, (SoundEvent)EVENTS.get(id).get(), 1.25F, 1.0F);
   }

   static {
      for (String id : new String[]{
         "attack_windup",
         "attack_release",
         "hex",
         "refresher",
         "invoke",
         "deafening_blast",
         "chaos_meteor",
         "forge_spirit",
         "sun_strike",
         "alacrity",
         "tornado",
         "emp",
         "ice_wall",
         "ghost_walk",
         "cold_snap_tick",
         "cold_snap"
      }) {
         EVENTS.put(id, REGISTER.register(id, () -> SoundEvent.m_262824_(Invoker.id(id))));
      }
   }
}
