package dev.pavel.invoker;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "invoker")
public final class SpellEngine {
   private static final Map<ServerLevel, List<SpellEngine.Effect>> EFFECTS = new IdentityHashMap<>();
   private static final Map<ServerLevel, Map<BlockPos, Long>> METEOR_FIRE = new IdentityHashMap<>();

   public static boolean cast(ServerPlayer p, Spell spell) {
      return cast(p, spell, false);
   }

   public static boolean cast(ServerPlayer p, Spell spell, boolean alt) {
      ServerLevel level = p.m_284548_();
      InvokerState state = InvokerLogic.state(p);
      List<SpellEngine.Effect> effects = EFFECTS.computeIfAbsent(level, l -> new ArrayList<>());
      int needed = spell == Spell.CHAOS_METEOR && state.upgrade(1)
         ? 3
         : (spell == Spell.FORGE_SPIRIT ? Balance.spiritCount(state.upgrade(0)) : (spell == Spell.DEAFENING_BLAST ? Balance.blastCount(state.upgrade(2)) : 1));
      if (effects.stream().filter(a -> !a.closed && a.owner.equals(p.m_20148_())).count() + needed > 64L) {
         return false;
      }

      Vec3 d = InvokerLogic.forward(p);
      switch (spell) {
         case COLD_SNAP:
            LivingEntity t = InvokerLogic.aimed(p, 28.0, false);
            if (t == null) {
               return false;
            }

            t.getPersistentData().m_128356_("invoker_snap", level.m_46467_() + Progression.ticks(state.quas, 3.0, 5.8));
            t.getPersistentData().m_128405_("invoker_snap_rank", state.quas);
            InvokerLogic.damage(p, t, (float)Progression.rank(state.quas, 0.7, 2.0));
            break;
         case GHOST_WALK:
            state.ghost = 240;
            InvokerLogic.applyGhost(p);
            break;
         case ALACRITY:
            LivingEntity t = (LivingEntity)(p.m_6144_() ? InvokerLogic.aimed(p, 24.0, true) : p);
            if (t == null) {
               return false;
            }

            InvokerLogic.alacrity(t, Progression.rank(state.exort, 10.0, 94.0) * 6.5 / 94.0 * 0.65F, Progression.rank(state.wex, 10.0, 94.0) * 0.7 / 94.0);
            level.m_8767_(ParticleTypes.f_175830_, t.m_20185_(), t.m_20186_() + 1.0, t.m_20189_(), 30, 0.5, 0.7, 0.5, 0.08);
            SpellEngine.Effect aura = new SpellEngine.Effect(p, 7, t.m_20182_(), d);
            aura.attached = t;
            effects.add(aura);
            break;
         case TORNADO:
            effects.add(new SpellEngine.Effect(p, 0, p.m_20182_().m_82520_(0.0, 0.1, 0.0).m_82549_(d.m_82490_(1.2)), d));
            break;
         case CHAOS_METEOR:
            Vec3 point = InvokerLogic.point(p, 32.0);
            if (point == null) {
               return false;
            }

            effects.add(new SpellEngine.Effect(p, 1, point, d));
            if (state.upgrade(1)) {
               for (int sign : new int[]{-1, 1}) {
                  Vec3 side = new Vec3(d.f_82481_, 0.0, -d.f_82479_).m_82490_(sign * 3);
                  Vec3 landing = ground(level, point.m_82549_(side), p);
                  if (landing == null) {
                     landing = point.m_82549_(side);
                  }

                  if (level.m_46805_(BlockPos.m_274446_(landing))) {
                     effects.add(new SpellEngine.Effect(p, 1, landing, d.m_82524_((float)CombatRules.meteorSideAngle(sign))));
                  }
               }
            }
            break;
         case EMP:
            Vec3 point = InvokerLogic.point(p, 32.0);
            if (point == null) {
               return false;
            }

            effects.add(new SpellEngine.Effect(p, 2, point.m_82520_(0.0, 1.0, 0.0), d));
            break;
         case SUN_STRIKE:
            if (state.upgrade(3) && !alt) {
               List<Vec3> strikes = cataclysmPoints(p);
               if (strikes.isEmpty()) {
                  return false;
               }

               SpellEngine.Effect cat = new SpellEngine.Effect(p, 8, p.m_20182_(), d);
               cat.strikes = strikes;
               cat.createMarkers();
               effects.add(cat);
            } else {
               Vec3 point = InvokerLogic.point(p, 64.0);
               if (point == null) {
                  return false;
               }

               effects.add(new SpellEngine.Effect(p, 3, point, d));
            }
            break;
         case ICE_WALL:
            Vec3 point = ground(level, p.m_20182_().m_82549_(d.m_82490_(3.0)), p);
            if (point == null) {
               return false;
            }

            effects.add(new SpellEngine.Effect(p, 4, point, d));
            break;
         case DEAFENING_BLAST:
            int count = Balance.blastCount(state.upgrade(2));
            Set<UUID> sharedHits = new HashSet<>();

            for (int i = 0; i < count; i++) {
               Vec3 dir = d.m_82524_((float)CombatRules.blastAngle(i, count));
               SpellEngine.Effect wave = new SpellEngine.Effect(p, 5, p.m_20182_().m_82520_(0.0, 1.0, 0.0).m_82549_(dir.m_82490_(0.6)), dir);
               wave.hit = sharedHits;
               effects.add(wave);
            }
            break;
         case FORGE_SPIRIT:
            int count = Balance.spiritCount(state.upgrade(0));
            List<Blaze> pending = new ArrayList<>();

            for (int i = 0; i < count; i++) {
               Blaze spirit = (Blaze)EntityType.f_20551_.m_20615_(level);
               if (spirit == null) {
                  return false;
               }

               Vec3 side = new Vec3(d.f_82481_, 0.0, -d.f_82479_).m_82490_((i - (count - 1) / 2.0) * 1.8);
               Vec3 point = p.m_20182_().m_82549_(d.m_82490_(2.0)).m_82549_(side);
               spirit.m_146884_(point);
               if (!level.m_46805_(BlockPos.m_274446_(point)) || !level.m_45786_(spirit)) {
                  return false;
               }

               pending.add(spirit);
            }

            for (SpellEngine.Effect old : effects) {
               if (old.kind == 6 && old.owner.equals(p.m_20148_())) {
                  old.close();
               }
            }

            for (int i = 0; i < pending.size(); i++) {
               Blaze spirit = pending.get(i);
               spirit.m_21557_(true);
               spirit.m_21530_();
               spirit.m_6593_(Component.m_237113_("Forge Spirit"));
               spirit.getPersistentData().m_128362_("invoker_owner", p.m_20148_());
               spirit.getPersistentData().m_128356_("invoker_spirit_expiry", level.m_46467_() + Progression.ticks(state.quas, 24.0, 66.0));
               spirit.m_21051_(Attributes.f_22276_).m_22100_(Progression.rank(state.quas, 12.0, 40.0));
               spirit.m_21153_(spirit.m_21233_());
               spirit.m_21051_(Attributes.f_22284_).m_22100_(state.exort - 1);
               level.m_7967_(spirit);
               SpellEngine.Effect effect = new SpellEngine.Effect(p, 6, spirit.m_20182_(), d);
               effect.spirit = spirit;
               effect.slot = i - (count - 1) / 2.0;
               effects.add(effect);
            }
      }

      InvokerSounds.play(level, p.m_20182_(), spell.name().toLowerCase(Locale.ROOT));
      return true;
   }

   public static List<Vec3> cataclysmPoints(ServerPlayer p) {
      List<Vec3> points = new ArrayList<>();
      Vec3 right = new Vec3(InvokerLogic.forward(p).f_82481_, 0.0, -InvokerLogic.forward(p).f_82479_);

      for (LivingEntity target : InvokerLogic.targets(p, p.m_20182_(), 14.0)) {
         if (target instanceof Mob) {
            for (int sign : new int[]{-1, 1}) {
               Vec3 at = target.m_20182_().m_82549_(right.m_82490_(sign * 1.5));
               Vec3 floor = ground(p.m_284548_(), at, p);
               points.add(floor == null ? at : floor);
            }
         }
      }

      return points;
   }

   public static Vec3 ground(ServerLevel level, Vec3 at, Entity source) {
      Vec3 from = at.m_82520_(0.0, 2.0, 0.0);
      Vec3 to = at.m_82520_(0.0, -5.0, 0.0);
      if (!level.m_46805_(BlockPos.m_274446_(at))) {
         return null;
      }

      HitResult hit = level.m_45547_(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, source));
      return hit.m_6662_() == Type.MISS ? null : hit.m_82450_().m_82520_(0.0, 0.08, 0.0);
   }

   @SubscribeEvent
   public static void tick(LevelTickEvent e) {
      if (e.phase == Phase.END && e.level instanceof ServerLevel level) {
         Map<BlockPos, Long> fire = METEOR_FIRE.get(level);
         if (fire != null) {
            fire.entrySet().removeIf(entry -> {
               if (entry.getValue() <= level.m_46467_() && level.m_46805_(entry.getKey())) {
                  if (level.m_8055_(entry.getKey()).m_60734_() instanceof BaseFireBlock) {
                     level.m_7471_(entry.getKey(), false);
                  }

                  return true;
               } else {
                  return false;
               }
            });
            if (fire.isEmpty()) {
               METEOR_FIRE.remove(level);
            }
         }

         List<SpellEngine.Effect> list = EFFECTS.get(level);
         if (list != null) {
            Iterator<SpellEngine.Effect> it = list.iterator();

            while (it.hasNext()) {
               SpellEngine.Effect a = it.next();
               if (!a.tick()) {
                  a.close();
                  it.remove();
               }
            }

            if (list.isEmpty()) {
               EFFECTS.remove(level);
            }
         }
      }
   }

   public static void cancel(ServerPlayer p) {
      for (List<SpellEngine.Effect> list : EFFECTS.values()) {
         for (SpellEngine.Effect e : list) {
            if (e.owner.equals(p.m_20148_())) {
               e.close();
            }
         }
      }
   }

   public static void clear() {
      for (List<SpellEngine.Effect> list : EFFECTS.values()) {
         for (SpellEngine.Effect e : list) {
            e.close();
         }
      }

      EFFECTS.clear();
      METEOR_FIRE.forEach((level, fire) -> fire.keySet().forEach(at -> {
         if (level.m_46805_(at) && level.m_8055_(at).m_60734_() instanceof BaseFireBlock) {
            level.m_7471_(at, false);
         }
      }));
      METEOR_FIRE.clear();
   }

   public static int activeEffects() {
      return EFFECTS.values().stream().mapToInt(List::size).sum();
   }

   private static final class Effect {
      final ServerPlayer caster;
      final UUID owner;
      final ServerLevel level;
      final int kind;
      final Vec3 direction;
      final Vec3 origin;
      final int q;
      final int w;
      final int e;
      Vec3 pos;
      int age;
      boolean closed;
      ArcaneVisual visual;
      Blaze spirit;
      LivingEntity attached;
      Set<UUID> hit = new HashSet<>();
      double slot;
      List<Vec3> strikes = List.of();
      final List<ArcaneVisual> markers = new ArrayList<>();

      Effect(ServerPlayer p, int kind, Vec3 pos, Vec3 direction) {
         this.caster = p;
         this.owner = p.m_20148_();
         this.level = p.m_284548_();
         this.kind = kind;
         this.pos = pos;
         this.origin = pos;
         this.direction = direction;
         InvokerState s = InvokerLogic.state(p);
         this.q = s.quas;
         this.w = s.wex;
         this.e = s.exort;
         if (kind == 1) {
            this.pos = this.origin.m_82520_(0.0, CombatRules.meteorHeight(0), 0.0);
         }

         if (kind != 6 && kind != 8) {
            this.visual = this.makeVisual(kind, this.pos);
         }
      }

      ArcaneVisual makeVisual(int type, Vec3 at) {
         ArcaneVisual v = (ArcaneVisual)((EntityType)Invoker.VISUAL.get()).m_20615_(this.level);
         if (v != null) {
            v.kind(type);
            v.m_146884_(at);
            v.m_146922_((float)Math.toDegrees(Math.atan2(-this.direction.f_82479_, this.direction.f_82481_)));
            v.m_146867_();
            this.level.m_7967_(v);
         }

         return v;
      }

      void createMarkers() {
         for (int i = 0; i < Math.min(64, this.strikes.size()); i++) {
            ArcaneVisual v = this.makeVisual(3, this.strikes.get(i));
            if (v != null) {
               this.markers.add(v);
            }
         }
      }

      void close() {
         this.closed = true;
         if (this.visual != null) {
            this.visual.m_146870_();
         }

         if (this.spirit != null) {
            this.spirit.m_146870_();
         }

         for (ArcaneVisual v : this.markers) {
            v.m_146870_();
         }
      }

      boolean tick() {
         if (this.closed) {
            return false;
         }

         ServerPlayer p = this.level.m_7654_().m_6846_().m_11259_(this.owner);
         if (p == null && this.caster instanceof FakePlayer) {
            p = this.caster;
         }

         if (p != null && p.m_6084_() && p.m_9236_() == this.level && InvokerLogic.state(p).active && this.level.m_46805_(BlockPos.m_274446_(this.pos))) {
            this.age++;

            boolean alive = switch (this.kind) {
               case 0 -> this.tornado(p);
               case 1 -> this.meteor(p);
               case 2 -> this.emp(p);
               case 3 -> this.sun(p);
               case 4 -> this.wall(p);
               case 5 -> this.blast(p);
               case 6 -> this.spirit(p);
               case 7 -> this.aura();
               case 8 -> this.cataclysm(p);
               case 9 -> this.radialBlast(p);
               default -> false;
            };
            if (this.visual != null) {
               this.visual.m_146884_(this.pos);
            }

            return alive;
         } else {
            return false;
         }
      }

      boolean clearPath(ServerPlayer p, Vec3 from, Vec3 to) {
         return this.level.m_45547_(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, p)).m_6662_() == Type.MISS;
      }

      boolean aura() {
         if (this.attached != null && this.attached.m_6084_() && this.attached.m_9236_() == this.level) {
            this.pos = this.attached.m_20182_().m_82520_(0.0, this.attached.m_20206_() + 0.45, 0.0);
            return this.age < 160;
         } else {
            return false;
         }
      }

      boolean tornado(ServerPlayer p) {
         Vec3 next = this.pos.m_82549_(this.direction.m_82490_(0.65));
         if (!this.clearPath(p, this.pos.m_82520_(0.0, 0.7, 0.0), next.m_82520_(0.0, 0.7, 0.0))) {
            return false;
         }

         this.pos = next;

         for (LivingEntity t : InvokerLogic.spellTargets(p, this.pos.m_82520_(0.0, 1.0, 0.0), 2.4)) {
            if (this.hit.add(t.m_20148_())) {
               InvokerLogic.lift(p, t, Progression.ticks(this.q, 1.2, 2.6), (float)Progression.rank(this.w, 95.0, 410.0) * 5.0F / 410.0F);
            }
         }

         return this.age < Math.round(Progression.rank(this.w, 1500.0, 3600.0) * 72.0 / 3600.0);
      }

      boolean meteor(ServerPlayer p) {
         float damage = (float)Progression.rank(this.e, 55.0, 195.0) * 7.0F / 195.0F;
         if (this.age <= 26) {
            this.pos = this.origin.m_82520_(0.0, CombatRules.meteorHeight(this.age), 0.0);
            if (this.age == 26) {
               this.igniteGround();
               InvokerLogic.sound(this.level, this.pos, SoundEvents.f_11913_, 1.3F, 0.6F);
               this.level.m_8767_(ParticleTypes.f_123756_, this.pos.f_82479_, this.pos.f_82480_ - 1.0, this.pos.f_82481_, 16, 0.8, 0.1, 0.8, 0.0);

               for (LivingEntity t : InvokerLogic.spellTargets(p, this.pos, 2.8)) {
                  t.m_20254_(5);
                  InvokerLogic.damage(p, t, damage);
               }
            }

            return true;
         } else {
            Vec3 next = this.pos.m_82549_(this.direction.m_82490_(0.16666666666666666));
            Vec3 ground = SpellEngine.ground(this.level, next.m_82520_(0.0, -1.0, 0.0), p);
            if (ground == null) {
               return false;
            }

            next = new Vec3(next.f_82479_, ground.f_82480_ + 1.0, next.f_82481_);
            if (!(next.f_82480_ - this.pos.f_82480_ > 1.5) && this.clearPath(p, this.pos, next)) {
               this.pos = next;
               if ((this.age - 26) % 10 == 0) {
                  for (LivingEntity t : InvokerLogic.spellTargets(p, this.pos, 2.8)) {
                     t.m_20254_(5);
                     InvokerLogic.damage(p, t, damage);
                  }
               }

               if (this.age % 4 == 0) {
                  this.igniteGround();
               }

               if (this.age % 3 == 0) {
                  this.level.m_8767_(ParticleTypes.f_123744_, this.pos.f_82479_, this.pos.f_82480_ - 0.7, this.pos.f_82481_, 7, 0.7, 0.15, 0.7, 0.02);
               }

               return this.age < 26L + Math.round(Progression.rank(this.w, 465.0, 1575.0) * 130.0 / 1575.0);
            } else {
               return false;
            }
         }
      }

      void igniteGround() {
         BlockPos at = BlockPos.m_274561_(this.pos.f_82479_, this.pos.f_82480_ - 1.0, this.pos.f_82481_);

         for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
               BlockPos f = at.m_7918_(x, 0, z);
               if (this.level.m_46859_(f)
                  && BaseFireBlock.m_49255_(this.level, f, Direction.UP)
                  && this.level.m_46597_(f, BaseFireBlock.m_49245_(this.level, f))) {
                  SpellEngine.METEOR_FIRE.computeIfAbsent(this.level, l -> new HashMap<>()).put(f.m_7949_(), this.level.m_46467_() + 20L);
               }
            }
         }
      }

      boolean emp(ServerPlayer p) {
         if (this.age < 58) {
            return true;
         }

         for (LivingEntity t : InvokerLogic.spellTargets(p, this.pos, 9.0)) {
            InvokerLogic.damage(p, t, (float)Progression.rank(this.w, 100.0, 625.0) * 7.0F / 625.0F);
         }

         this.level.m_8767_(ParticleTypes.f_175830_, this.pos.f_82479_, this.pos.f_82480_, this.pos.f_82481_, 160, 4.5, 2.0, 4.5, 0.3);
         InvokerLogic.sound(this.level, this.pos, SoundEvents.f_12090_, 1.0F, 0.9F);
         return false;
      }

      boolean sun(ServerPlayer p) {
         if (this.age == 34) {
            for (LivingEntity t : InvokerLogic.spellTargets(p, this.pos, 2.6)) {
               InvokerLogic.damage(p, t, (float)Progression.rank(this.e, 175.0, 525.0) * 16.0F / 525.0F);
            }

            InvokerLogic.sound(this.level, this.pos, SoundEvents.f_11736_, 1.1F, 1.5F);

            for (int y = 0; y < 18; y++) {
               this.level.m_8767_(ParticleTypes.f_123810_, this.pos.f_82479_, this.pos.f_82480_ + y, this.pos.f_82481_, 3, 0.3, 0.3, 0.3, 0.01);
            }
         }

         return this.age < 60;
      }

      boolean cataclysm(ServerPlayer p) {
         if (this.age < 34 && this.strikes.size() > 64 && this.age % 4 == 0) {
            for (int j = 0; j < Math.min(32, this.strikes.size() - 64); j++) {
               Vec3 at = this.strikes.get(64 + (this.age / 4 * 32 + j) % (this.strikes.size() - 64));
               this.level.m_8767_(ParticleTypes.f_123744_, at.f_82479_, at.f_82480_ + 0.1, at.f_82481_, 3, 0.4, 0.0, 0.4, 0.0);
            }
         }

         if (this.age == 34) {
            for (Vec3 at : this.strikes) {
               if (this.level.m_46805_(BlockPos.m_274446_(at))) {
                  for (LivingEntity t : InvokerLogic.spellTargets(p, at, 2.6)) {
                     InvokerLogic.damage(p, t, (float)Progression.rank(this.e, 175.0, 525.0) * 16.0F / 525.0F);
                  }
               }
            }

            InvokerLogic.sound(this.level, p.m_20182_(), SoundEvents.f_11736_, 1.5F, 1.1F);
         }

         return this.age < 60;
      }

      boolean wall(ServerPlayer p) {
         if (this.age % 10 == 0) {
            Vec3 right = new Vec3(this.direction.f_82481_, 0.0, -this.direction.f_82479_);

            for (LivingEntity t : InvokerLogic.spellTargets(p, this.pos, 9.0)) {
               Vec3 delta = t.m_20182_().m_82546_(this.pos);
               double along = delta.m_82526_(right);
               double across = delta.m_82526_(this.direction);
               boolean dragon = t instanceof EnderDragon;
               if (Math.abs(along) < 8 + (dragon ? 4 : 0) && Math.abs(across) < (dragon ? 4 : 1) && Math.abs(delta.f_82480_) < (dragon ? 6 : 2)) {
                  t.m_7292_(new MobEffectInstance(MobEffects.f_19597_, 25, Math.min(5, (this.q + 1) / 2)));
                  InvokerLogic.damage(p, t, (float)Progression.rank(this.e, 30.0, 72.0) * 2.0F / 72.0F);
               }
            }
         }

         return this.age < Progression.ticks(this.q, 3.0, 10.0);
      }

      boolean blast(ServerPlayer p) {
         Vec3 next = this.pos.m_82549_(this.direction.m_82490_(0.55));
         if (!this.clearPath(p, this.pos, next)) {
            return false;
         }

         this.pos = next;
         double radius = 2.1 + Math.min(1.0, this.age * 0.025);

         for (LivingEntity t : InvokerLogic.spellTargets(p, this.pos, radius)) {
            if (this.hit.add(t.m_20148_())) {
               this.blastHit(p, t, this.direction);
            }
         }

         return this.age < 50;
      }

      void blastHit(ServerPlayer p, LivingEntity t, Vec3 dir) {
         InvokerLogic.damage(p, t, (float)Progression.rank(this.e, 40.0, 320.0) * 6.0F / 320.0F);
         t.getPersistentData().m_128356_("invoker_disarm", this.level.m_46467_() + 40L);
         t.m_7292_(new MobEffectInstance(MobEffects.f_19613_, 40, 10));
         if (!(t instanceof EnderDragon)) {
            t.getPersistentData().m_128356_("invoker_push", this.level.m_46467_() + Progression.ticks(this.q, 0.25, 1.5));
            t.getPersistentData().m_128347_("invoker_push_x", dir.f_82479_ / 6.0);
            t.getPersistentData().m_128347_("invoker_push_z", dir.f_82481_ / 6.0);
            t.f_19864_ = true;
         }
      }

      boolean radialBlast(ServerPlayer p) {
         double radius = this.age * 0.55;

         for (LivingEntity t : InvokerLogic.spellTargets(p, this.origin, radius + 1.6)) {
            if (!this.hit.contains(t.m_20148_())) {
               AABB box = t.m_20191_();
               boolean dragon = t instanceof EnderDragon;
               if (!(box.f_82289_ > this.origin.f_82480_ + (dragon ? 6.0 : 2.1)) && !(box.f_82292_ < this.origin.f_82480_ - 2.1)) {
                  Vec3 closest = new Vec3(
                     Math.max(box.f_82288_, Math.min(this.origin.f_82479_, box.f_82291_)),
                     this.origin.f_82480_,
                     Math.max(box.f_82290_, Math.min(this.origin.f_82481_, box.f_82293_))
                  );
                  double near = closest.m_82554_(this.origin);
                  if (!(near > radius + 1.6) && !(near < radius - 2.2)) {
                     Vec3 dir = t.m_20182_().m_82546_(this.origin).m_82542_(1.0, 0.0, 1.0).m_82541_();
                     if (dir.m_82556_() < 0.001) {
                        dir = this.direction;
                     }

                     if (this.clearPath(p, this.origin, new Vec3(t.m_20185_(), this.origin.f_82480_, t.m_20189_()))) {
                        this.hit.add(t.m_20148_());
                        this.blastHit(p, t, dir);
                     }
                  }
               }
            }
         }

         return this.age < 50;
      }

      boolean spirit(ServerPlayer p) {
         if (this.spirit != null && this.spirit.m_6084_()) {
            this.pos = this.spirit.m_20182_();
            if (InvokerLogic.controlled(this.spirit)) {
               return true;
            }

            Vec3 follow = p.m_20182_()
               .m_82549_(this.direction.m_82490_(-4.0))
               .m_82549_(new Vec3(this.direction.f_82481_, 0.0, -this.direction.f_82479_).m_82490_(this.slot * 2.0))
               .m_82520_(0.0, 1.0, 0.0);
            if (this.spirit.m_20280_(p) > 576.0) {
               if (this.level.m_45756_(this.spirit, this.spirit.m_20191_().m_82383_(follow.m_82546_(this.pos)))) {
                  this.spirit.m_6021_(follow.f_82479_, follow.f_82480_, follow.f_82481_);
               }
            } else if (this.pos.m_82557_(follow) > 36.0) {
               Vec3 move = follow.m_82546_(this.pos).m_82541_().m_82490_(0.18);
               this.spirit.m_20256_(move);
               this.spirit.m_6478_(MoverType.SELF, move);
            }

            this.spirit.m_20256_(Vec3.f_82478_);
            if (this.age % 22 == 0) {
               LivingEntity target = p.m_21214_();
               double range = Progression.rank(this.q, 305.0, 690.0) * 20.0 / 690.0;
               if (target == null || !InvokerLogic.valid(p, target) || target.m_20280_(this.spirit) > range * range || !this.spirit.m_142582_(target)) {
                  target = InvokerLogic.spellTargets(p, this.pos, range)
                     .stream()
                     .filter(t -> (t instanceof Enemy || t instanceof EnderDragon) && this.spirit.m_142582_(t))
                     .min(Comparator.comparingDouble(t -> t.m_20280_(this.spirit)))
                     .orElse(null);
               }

               if (target != null) {
                  this.spirit.m_21563_().m_24960_(target, 30.0F, 30.0F);
                  Vec3 start = this.pos.m_82520_(0.0, 1.0, 0.0);
                  Vec3 end = target.m_20191_().m_82399_();

                  for (int i = 0; i < 15; i++) {
                     Vec3 at = start.m_165921_(end, i / 14.0);
                     this.level.m_8767_(ParticleTypes.f_123744_, at.f_82479_, at.f_82480_, at.f_82481_, 1, 0.0, 0.0, 0.0, 0.0);
                  }

                  InvokerLogic.damage(p, target, (float)Progression.rank(this.e, 20.0, 90.0) * 4.0F / 90.0F * 0.6666667F);
                  InvokerLogic.armor(target);
                  InvokerLogic.sound(this.level, this.pos, SoundEvents.f_11705_, 0.4F, 1.4F);
               }
            }

            return this.age < Progression.ticks(this.q, 24.0, 66.0);
         } else {
            return false;
         }
      }
   }
}
