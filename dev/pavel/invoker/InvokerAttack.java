package dev.pavel.invoker;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "invoker")
public final class InvokerAttack {
   private static final Map<ServerLevel, List<InvokerAttack.Bolt>> BOLTS = new IdentityHashMap<>();

   private static boolean canAttack(ServerPlayer p) {
      return p.m_6084_()
         && !p.m_5833_()
         && InvokerLogic.state(p).active
         && p.m_21205_().m_41619_()
         && !InvokerLogic.controlled(p)
         && !InvokerLogic.timed(p, "invoker_disarm");
   }

   public static boolean begin(ServerPlayer p) {
      InvokerState s = InvokerLogic.state(p);
      if (canAttack(p) && s.attackCooldown <= 0 && s.attackWindup <= 0) {
         s.attackWindup = 3;
         s.attackCadence += 4;
         s.attackCooldown = 8 + s.attackCadence / 7;
         s.attackCadence %= 7;
         s.castTicks = 10;
         s.ghost = 0;
         InvokerSounds.play(p.m_284548_(), p.m_20182_(), "attack_windup");
         p.m_21011_(InteractionHand.MAIN_HAND, true);
         InvokerLogic.sync(p);
         return true;
      } else {
         return false;
      }
   }

   public static void tick(ServerPlayer p, InvokerState s) {
      if (s.attackWindup != 0) {
         if (!canAttack(p)) {
            s.attackWindup = 0;
         } else if (--s.attackWindup == 0) {
            float damage = 1.3F * (float)p.m_21133_(Attributes.f_22281_);
            BOLTS.computeIfAbsent(p.m_284548_(), l -> new ArrayList<>()).add(new InvokerAttack.Bolt(p, damage));
            InvokerSounds.play(p.m_284548_(), p.m_20182_(), "attack_release");
         }
      }
   }

   @SubscribeEvent
   public static void levelTick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         List<InvokerAttack.Bolt> bolts = BOLTS.get(level);
         if (bolts != null) {
            bolts.removeIf(b -> {
               if (b.tick()) {
                  return false;
               }

               b.close();
               return true;
            });
            if (bolts.isEmpty()) {
               BOLTS.remove(level);
            }
         }
      }
   }

   public static void cancel(ServerPlayer p) {
      InvokerLogic.state(p).attackWindup = 0;

      for (List<InvokerAttack.Bolt> list : BOLTS.values()) {
         list.removeIf(b -> {
            if (!b.owner.m_20148_().equals(p.m_20148_())) {
               return false;
            }

            b.close();
            return true;
         });
      }
   }

   public static void clear() {
      for (List<InvokerAttack.Bolt> list : BOLTS.values()) {
         for (InvokerAttack.Bolt b : list) {
            b.close();
         }
      }

      BOLTS.clear();
   }

   private static final class Bolt {
      final ServerPlayer owner;
      final ServerLevel level;
      final Vec3 direction;
      final Vec3 muzzleOffset;
      final float damage;
      final ArcaneVisual visual;
      Vec3 pos;
      double travelled;

      Bolt(ServerPlayer p, float damage) {
         this.owner = p;
         this.level = p.m_284548_();
         this.direction = p.m_20154_().m_82541_();
         this.pos = p.m_146892_();
         this.damage = damage;
         double yaw = Math.toRadians(p.m_146908_());
         double side = p.m_5737_() == HumanoidArm.RIGHT ? 1.0 : -1.0;
         this.muzzleOffset = new Vec3(-Math.cos(yaw) * 0.48 * side, -0.32, -Math.sin(yaw) * 0.48 * side);
         this.visual = (ArcaneVisual)((EntityType)Invoker.VISUAL.get()).m_20615_(this.level);
         if (this.visual != null) {
            this.visual.kind(10);
            this.visual.m_146884_(this.pos.m_82549_(this.muzzleOffset));
            this.visual.m_146922_(p.m_146908_());
            this.visual.m_146926_(p.m_146909_());
            this.visual.m_146867_();
            this.level.m_7967_(this.visual);
         }
      }

      boolean tick() {
         if (!this.owner.m_213877_() && this.owner.m_6084_() && this.owner.m_9236_() == this.level && InvokerLogic.state(this.owner).active) {
            double step = Math.min(1.26, 10.0 - this.travelled);
            if (step <= 0.0) {
               return false;
            }

            Vec3 end = this.pos.m_82549_(this.direction.m_82490_(step));
            if (!this.level.m_46805_(BlockPos.m_274446_(end))) {
               return false;
            }

            HitResult wall = this.level.m_45547_(new ClipContext(this.pos, end, Block.COLLIDER, Fluid.NONE, this.owner));
            double best = this.pos.m_82557_(wall.m_82450_());
            LivingEntity target = null;
            AABB corridor = new AABB(this.pos, end).m_82400_(0.15);

            for (LivingEntity candidate : this.level.m_6443_(LivingEntity.class, corridor, t -> InvokerLogic.valid(this.owner, t))) {
               Optional<Vec3> hit = candidate.m_20191_().m_82400_(0.1).m_82371_(this.pos, end);
               if (hit.isPresent() && this.pos.m_82557_(hit.get()) <= best) {
                  best = this.pos.m_82557_(hit.get());
                  target = candidate;
               }
            }

            for (EnderDragon dragon : this.level.m_6443_(EnderDragon.class, corridor.m_82400_(16.0), t -> InvokerLogic.valid(this.owner, t))) {
               for (EnderDragonPart part : dragon.m_31156_()) {
                  Optional<Vec3> hit = part.m_20191_().m_82371_(this.pos, end);
                  if (hit.isPresent() && this.pos.m_82557_(hit.get()) <= best) {
                     best = this.pos.m_82557_(hit.get());
                     target = dragon;
                  }
               }
            }

            if (target != null) {
               DamageSource source = this.owner.m_269291_().m_269075_(this.owner);
               if (target instanceof EnderDragon dragon) {
                  dragon.m_31120_(dragon.f_31080_, source, this.damage);
               } else {
                  target.m_6469_(source, this.damage);
               }

               this.owner.m_21335_(target);
               this.level
                  .m_8767_(
                     ParticleTypes.f_175830_, target.m_20185_(), target.m_20186_() + target.m_20206_() * 0.5, target.m_20189_(), 8, 0.15, 0.15, 0.15, 0.04
                  );
               return false;
            } else {
               if (wall.m_6662_() != Type.MISS) {
                  return false;
               }

               this.travelled += step;
               this.pos = end;
               if (this.visual != null) {
                  this.visual.m_146884_(this.pos.m_82549_(this.muzzleOffset.m_82490_(Math.max(0.0, 1.0 - this.travelled / 10.0))));
               }

               return this.travelled < 10.0;
            }
         } else {
            return false;
         }
      }

      void close() {
         if (this.visual != null) {
            this.visual.m_146870_();
         }
      }
   }
}
