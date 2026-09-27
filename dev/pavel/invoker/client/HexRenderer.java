package dev.pavel.invoker.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.pavel.invoker.Invoker;
import dev.pavel.invoker.InvokerNetwork;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "invoker", value = Dist.CLIENT)
public final class HexRenderer {
   private static final Map<UUID, Long> ACTIVE = new HashMap<>();
   private static Pig pig;
   private static boolean drawing;

   public static void accept(InvokerNetwork.HexStatus status) {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (level != null) {
         if (status.ticks() <= 0) {
            ACTIVE.remove(status.entity());
         } else {
            ACTIVE.put(status.entity(), level.m_46467_() + Math.min(1200, status.ticks()));
         }
      }
   }

   public static boolean isHexed(LivingEntity target) {
      return target.m_21023_((MobEffect)Invoker.HEX.get()) || ACTIVE.getOrDefault(target.m_20148_(), 0L) > target.m_9236_().m_46467_();
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent event) {
      ClientLevel level = Minecraft.m_91087_().f_91073_;
      if (event.phase == Phase.END && level != null && level.m_46467_() % 40L == 0L) {
         ACTIVE.values().removeIf(until -> until <= level.m_46467_());
      }
   }

   @SubscribeEvent
   public static void living(Pre<?, ?> event) {
      if (render(event.getEntity(), event.getPartialTick(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight())) {
         event.setCanceled(true);
      }
   }

   public static boolean render(LivingEntity target, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      if (!drawing && isHexed(target)) {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91073_ == null) {
            return false;
         }

         if (pig == null || pig.m_9236_() != mc.f_91073_) {
            pig = (Pig)EntityType.f_20510_.m_20615_(mc.f_91073_);
         }

         if (pig == null) {
            return false;
         }

         pig.f_19797_ = target.f_19797_;
         pig.f_20883_ = target.f_20883_;
         pig.f_20884_ = target.f_20884_;
         pig.f_20885_ = target.f_20885_;
         pig.f_20886_ = target.f_20886_;
         pig.m_146926_(target.m_146909_());
         pig.f_19860_ = target.f_19860_;
         pig.f_20916_ = target.f_20916_;
         drawing = true;
         pose.m_85836_();

         try {
            pose.m_85841_(0.65F, 0.65F, 0.65F);
            mc.m_91290_().m_114382_(pig).m_7392_(pig, target.m_146908_(), partial, pose, buffers, light);
         } finally {
            pose.m_85849_();
            drawing = false;
         }

         return true;
      } else {
         return false;
      }
   }

   @SubscribeEvent
   public static void logout(LoggingOut event) {
      pig = null;
      ACTIVE.clear();
   }
}
