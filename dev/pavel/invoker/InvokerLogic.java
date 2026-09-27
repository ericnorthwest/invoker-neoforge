package dev.pavel.invoker;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Start;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.Clone;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerXpEvent.XpChange;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = "invoker")
public final class InvokerLogic {
   private static final Map<UUID, InvokerState> STATES = new HashMap<>();
   public static final String DATA = "invoker_state";
   public static final UUID ATTACK = UUID.fromString("a2feabc8-2afd-4eed-a9a7-d977533b9a01");
   public static final UUID SPEED = UUID.fromString("a2feabc8-2afd-4eed-a9a7-d977533b9a02");
   public static final UUID ARMOR = UUID.fromString("a2feabc8-2afd-4eed-a9a7-d977533b9a03");
   public static final UUID CONTROL = UUID.fromString("a2feabc8-2afd-4eed-a9a7-d977533b9a04");
   private static final UUID ORB_DAMAGE = UUID.fromString("a2feabc8-2afd-4eed-a9a7-d977533b9a10");
   private static final UUID ORB_SPEED = UUID.fromString("a2feabc8-2afd-4eed-a9a7-d977533b9a11");
   private static final UUID ORB_ATTACK = UUID.fromString("a2feabc8-2afd-4eed-a9a7-d977533b9a12");
   private static final UUID ORB_HEALTH = UUID.fromString("a2feabc8-2afd-4eed-a9a7-d977533b9a13");
   private static final UUID ORB_ARMOR = UUID.fromString("a2feabc8-2afd-4eed-a9a7-d977533b9a14");
   private static final UUID GHOST_SPEED = UUID.fromString("a2feabc8-2afd-4eed-a9a7-d977533b9a15");

   public static InvokerState state(ServerPlayer p) {
      return STATES.computeIfAbsent(p.m_20148_(), id -> {
         CompoundTag saved = p.getPersistentData().m_128469_("invoker_state");
         InvokerState s = InvokerState.load(saved);
         if (saved.m_128456_() || !s.walletInitialized) {
            s.xp = vanillaXp(p);
            s.walletInitialized = true;
            p.getPersistentData().m_128365_("invoker_state", s.save());
         }

         return s;
      });
   }

   public static void persist(ServerPlayer p) {
      p.getPersistentData().m_128365_("invoker_state", state(p).save());
   }

   public static void sync(ServerPlayer p) {
      if (!(p instanceof FakePlayer)) {
         InvokerNetwork.sync(p);
      }
   }

   public static void message(ServerPlayer p, String text) {
   }

   public static void toggle(ServerPlayer p) {
      if (p.m_6084_() && !p.m_5833_() && !controlled(p)) {
         InvokerState s = state(p);
         if (!s.active && p.getPersistentData().m_128471_("PrimalBeastActive")) {
            message(p, "Leave Primal Beast form first");
         } else {
            s.active = !s.active;
            s.ghost = 0;
            if (!s.active) {
               SpellEngine.cancel(p);
               InvokerAttack.cancel(p);
            }

            p.getPersistentData().m_128365_("invoker_state", s.save());
            sync(p);
            sound(p.m_284548_(), p.m_20182_(), SoundEvents.f_11887_, 1.0F, s.active ? 0.7F : 1.4F);
            message(p, s.active ? "Invoker" : "Invoker off");
         }
      }
   }

   public static void request(ServerPlayer p, int action) {
      request(p, action, false);
   }

   public static void request(ServerPlayer p, int action, boolean alt) {
      if (p.m_6084_() && !p.m_5833_() && !controlled(p)) {
         InvokerState s = state(p);
         long tick = p.m_9236_().m_46467_();
         if (s.requestTick != tick) {
            s.requestTick = tick;
            s.requests = 0;
         }

         if (++s.requests <= 12) {
            if (action == 7) {
               InvokerAttack.begin(p);
            } else if (action == 6) {
               toggle(p);
            } else if (action >= 10 && action <= 12) {
               learnOrb(p, action - 10);
            } else if (action >= 20 && action <= 25) {
               purchase(p, action);
            } else if (s.active) {
               if (action >= 0 && action <= 2) {
                  s.addOrb(action);
                  sound(p.m_284548_(), p.m_20182_(), SoundEvents.f_144243_, 0.25F, 0.8F + action * 0.3F);
               } else if (action == 3) {
                  s.invoke();
                  InvokerSounds.play(p.m_284548_(), p.m_20182_(), "invoke");
               } else if (action == 4 || action == 5) {
                  cast(p, Spell.byId(action == 4 ? s.first : s.second), alt);
               }

               sync(p);
            }
         }
      }
   }

   public static boolean cast(ServerPlayer p, Spell spell) {
      return cast(p, spell, false);
   }

   public static boolean cast(ServerPlayer p, Spell spell, boolean alt) {
      InvokerState s = state(p);
      if (!s.active || !p.m_6084_() || p.m_5833_()) {
         return false;
      }

      if (spell == null) {
         message(p, "Not invoked");
         return false;
      }

      if (controlled(p)) {
         message(p, "Disabled");
         return false;
      }

      if (s.cooldowns[spell.ordinal()] > 0 && !s.practice) {
         message(p, "Cooldown");
         return false;
      }

      if (!SpellEngine.cast(p, spell, alt)) {
         message(p, "No target");
         return false;
      }

      if (spell != Spell.GHOST_WALK) {
         s.ghost = 0;
      }

      s.cooldowns[spell.ordinal()] = s.practice ? 0 : Math.max(1, (int)(spell.cooldown * 1.5 * (Double)InvokerConfig.COOLDOWN.get()));
      s.castTicks = 10;
      p.m_21011_(InteractionHand.MAIN_HAND, true);
      sync(p);
      return true;
   }

   public static boolean valid(ServerPlayer p, LivingEntity target) {
      if (target != p && target.m_6084_() && !target.m_5833_() && !p.m_7307_(target)) {
         if (target instanceof Player other && (other.m_7500_() || !p.f_8924_.m_129799_() || !p.m_7099_(other))) {
            return false;
         } else if (target instanceof TamableAnimal tame && p.m_20148_().equals(tame.m_21805_())) {
            return false;
         } else {
            CompoundTag n = target.getPersistentData();
            return !n.m_128403_("invoker_owner") || !p.m_20148_().equals(n.m_128342_("invoker_owner"));
         }
      } else {
         return false;
      }
   }

   public static List<LivingEntity> targets(ServerPlayer p, Vec3 center, double radius) {
      return p.m_284548_()
         .m_6443_(
            LivingEntity.class, new AABB(center, center).m_82400_(radius), t -> valid(p, t) && distanceToBoxSquared(center, t.m_20191_()) <= radius * radius
         );
   }

   public static List<LivingEntity> spellTargets(ServerPlayer p, Vec3 center, double radius) {
      List<LivingEntity> found = new ArrayList<>(targets(p, center, radius));
      AABB volume = new AABB(center, center).m_82400_(radius).m_82363_(0.0, 4.0, 0.0);

      for (EnderDragon dragon : p.m_284548_().m_6443_(EnderDragon.class, volume.m_82400_(16.0), d -> valid(p, d))) {
         if (!found.contains(dragon)) {
            for (EnderDragonPart part : dragon.m_31156_()) {
               if (part.m_20191_().m_82381_(volume)) {
                  found.add(dragon);
                  break;
               }
            }
         }
      }

      return found;
   }

   public static double distanceToBoxSquared(Vec3 point, AABB box) {
      double dx = Math.max(box.f_82288_ - point.f_82479_, Math.max(0.0, point.f_82479_ - box.f_82291_));
      double dy = Math.max(box.f_82289_ - point.f_82480_, Math.max(0.0, point.f_82480_ - box.f_82292_));
      double dz = Math.max(box.f_82290_ - point.f_82481_, Math.max(0.0, point.f_82481_ - box.f_82293_));
      return dx * dx + dy * dy + dz * dz;
   }

   public static LivingEntity aimed(ServerPlayer p, double reach, boolean ally) {
      Vec3 from = p.m_146892_();
      Vec3 end = from.m_82549_(p.m_20154_().m_82490_(reach));
      HitResult wall = p.m_9236_().m_45547_(new ClipContext(from, end, Block.COLLIDER, Fluid.NONE, p));
      double max = from.m_82557_(wall.m_82450_());
      LivingEntity best = null;

      for (LivingEntity t : p.m_284548_()
         .m_6443_(
            LivingEntity.class, p.m_20191_().m_82369_(p.m_20154_().m_82490_(reach)).m_82400_(1.0), tx -> tx != p && tx.m_6084_() && (ally || valid(p, tx))
         )) {
         Optional<Vec3> hit = t.m_20191_().m_82400_(0.25).m_82371_(from, end);
         if (hit.isPresent() && from.m_82557_(hit.get()) < max) {
            max = from.m_82557_(hit.get());
            best = t;
         }
      }

      for (EnderDragon dragon : p.m_284548_().m_6443_(EnderDragon.class, new AABB(from, end).m_82400_(16.0), t -> valid(p, t))) {
         for (EnderDragonPart part : dragon.m_31156_()) {
            Optional<Vec3> hit = part.m_20191_().m_82400_(0.25).m_82371_(from, end);
            if (hit.isPresent() && from.m_82557_(hit.get()) < max) {
               max = from.m_82557_(hit.get());
               best = dragon;
            }
         }
      }

      return best;
   }

   public static Vec3 point(ServerPlayer p, double reach) {
      HitResult hit = p.m_9236_().m_45547_(new ClipContext(p.m_146892_(), p.m_146892_().m_82549_(p.m_20154_().m_82490_(reach)), Block.COLLIDER, Fluid.NONE, p));
      if (hit.m_6662_() == Type.MISS) {
         return null;
      }

      Vec3 at = hit.m_82450_().m_82520_(0.0, 0.1, 0.0);
      return p.m_284548_().m_46805_(BlockPos.m_274446_(at)) ? at : null;
   }

   public static Vec3 forward(ServerPlayer p) {
      Vec3 d = p.m_20154_().m_82542_(1.0, 0.0, 1.0);
      return d.m_82556_() < 0.001 ? new Vec3(0.0, 0.0, 1.0) : d.m_82541_();
   }

   public static void sound(ServerLevel level, Vec3 pos, SoundEvent event, float volume, float pitch) {
      level.m_6263_(null, pos.f_82479_, pos.f_82480_, pos.f_82481_, event, SoundSource.PLAYERS, volume, pitch);
   }

   public static void damage(ServerPlayer p, LivingEntity t, float amount) {
      if (valid(p, t)) {
         DamageSource source = new DamageSource(
            p.m_9236_().m_9598_().m_175515_(Registries.f_268580_).m_246971_(ResourceKey.m_135785_(Registries.f_268580_, Invoker.id("arcane"))), p, p
         );
         float scaled = Balance.spellDamage(amount, (Double)InvokerConfig.DAMAGE.get());
         if (t instanceof EnderDragon dragon) {
            dragon.m_31120_(dragon.f_31080_, source, scaled);
         } else {
            t.m_6469_(source, scaled);
         }
      }
   }

   public static boolean timed(LivingEntity t, String key) {
      return t.getPersistentData().m_128454_(key) > t.m_9236_().m_46467_();
   }

   public static boolean controlled(LivingEntity t) {
      return timed(t, "invoker_lift") || timed(t, "invoker_stun") || t.m_21023_((MobEffect)Invoker.HEX.get());
   }

   public static void modifier(LivingEntity t, Attribute attribute, UUID id, String name, double amount, Operation op) {
      AttributeInstance a = t.m_21051_(attribute);
      if (a != null) {
         AttributeModifier old = a.m_22111_(id);
         if (old != null && old.m_22218_() == amount && old.m_22217_() == op) {
            return;
         }

         a.m_22120_(id);
         if (amount != 0.0) {
            a.m_22118_(new AttributeModifier(id, name, amount, op));
         }
      }
   }

   private static void passives(ServerPlayer p, InvokerState s) {
      int q = 0;
      int w = 0;
      int e = 0;
      if (s.active && p.m_6084_()) {
         for (int orb : s.orbs) {
            if (orb == 0) {
               q++;
            } else if (orb == 1) {
               w++;
            } else if (orb == 2) {
               e++;
            }
         }
      }

      boolean enabled = s.active && p.m_6084_();
      modifier(p, Attributes.f_22281_, ORB_DAMAGE, "Exort", e * s.exort * 0.1, Operation.ADDITION);
      modifier(p, Attributes.f_22279_, ORB_SPEED, "Wex movement", w * s.wex * 0.006, Operation.MULTIPLY_TOTAL);
      modifier(p, Attributes.f_22283_, ORB_ATTACK, "Wex attack", w * s.wex * 0.01, Operation.MULTIPLY_TOTAL);
      modifier(p, Attributes.f_22276_, ORB_HEALTH, "Quas strength", enabled ? s.quas * 0.25 : 0.0, Operation.ADDITION);
      modifier(p, Attributes.f_22284_, ORB_ARMOR, "Wex agility", enabled ? s.wex * 0.15 : 0.0, Operation.ADDITION);
      if (p.m_21223_() > p.m_21233_()) {
         p.m_21153_(p.m_21233_());
      }

      if (enabled && p.f_19797_ % 20 == 0) {
         p.m_5634_(q * s.quas * 0.04F + (s.ghost > 0 ? s.quas * 0.08F : 0.0F));
      }

      if (!enabled || s.ghost == 0) {
         modifier(p, Attributes.f_22279_, GHOST_SPEED, "Ghost Walk", 0.0, Operation.MULTIPLY_TOTAL);
      }
   }

   public static int vanillaXp(ServerPlayer p) {
      return Progression.xpAtLevel(p.f_36078_) + Math.round(p.f_36080_ * p.m_36323_());
   }

   public static int spendableXp(ServerPlayer p) {
      return state(p).xp;
   }

   public static boolean learnOrb(ServerPlayer p, int orb) {
      InvokerState s = state(p);
      if (p.m_6084_() && !p.m_5833_() && !controlled(p) && orb >= 0 && orb <= 2) {
         int rank = orb == 0 ? s.quas : (orb == 1 ? s.wex : s.exort);
         if (rank >= 8) {
            return false;
         } else {
            int cost = Progression.orbCost(s.quas, s.wex, s.exort);
            if (s.xp >= cost && s.learn(orb)) {
               s.xp -= cost;
               persist(p);
               sync(p);
               return true;
            } else {
               return false;
            }
         }
      } else {
         return false;
      }
   }

   public static boolean purchase(ServerPlayer p, int action) {
      if (p.m_6084_() && !p.m_5833_() && !controlled(p) && action >= 20 && action <= 25) {
         InvokerState s = state(p);
         boolean item = action < 22;
         int cost = item ? Progression.itemCost(action) : 55;
         if (s.xp >= cost && (item || !s.upgrade(action - 22)) && (!item || p.m_150109_().m_36062_() >= 0)) {
            if (item) {
               ItemStack stack = new ItemStack(action == 20 ? (ItemLike)Invoker.SCYTHE.get() : (ItemLike)Invoker.REFRESHER.get());
               if (!p.m_150109_().m_36054_(stack)) {
                  return false;
               }
            } else {
               s.upgrades |= 1 << action - 22;
            }

            s.xp -= cost;
            p.f_36096_.m_38946_();
            persist(p);
            sync(p);
            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   @SubscribeEvent(priority = EventPriority.LOWEST)
   public static void experience(XpChange e) {
      if (e.getAmount() > 0 && e.getEntity() instanceof ServerPlayer p) {
         InvokerState s = state(p);
         s.xp = Progression.addXp(s.xp, e.getAmount());
         persist(p);
         sync(p);
      }
   }

   private static void restoreItemCooldowns(ServerPlayer p) {
      InvokerState s = state(p);
      if (s.hexCooldown > 0) {
         p.m_36335_().m_41524_((Item)Invoker.SCYTHE.get(), s.hexCooldown);
      }

      if (s.refresherCooldown > 0) {
         p.m_36335_().m_41524_((Item)Invoker.REFRESHER.get(), s.refresherCooldown);
      }
   }

   @SubscribeEvent
   public static void respawn(PlayerRespawnEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         restoreItemCooldowns(p);
         sync(p);
      }
   }

   @SubscribeEvent
   public static void interact(PlayerInteractEvent e) {
      if (e.isCancelable()) {
         if (e.getEntity().m_21023_((MobEffect)Invoker.HEX.get())) {
            e.setCanceled(true);
         } else {
            if ((e instanceof EntityInteract a ? a.getTarget() : (e instanceof EntityInteractSpecific b ? b.getTarget() : null)) instanceof LivingEntity living
               && e.getItemStack().m_150930_((Item)Invoker.SCYTHE.get())) {
               if (e.getEntity() instanceof ServerPlayer p) {
                  InvokerItems.hex(p, living);
               }

               e.setCanceled(true);
               e.setCancellationResult(InteractionResult.SUCCESS);
            }
         }
      }
   }

   @SubscribeEvent
   public static void useItem(Start e) {
      if (e.getEntity().m_21023_((MobEffect)Invoker.HEX.get())) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void breakBlock(BreakEvent e) {
      if (e.getPlayer().m_21023_((MobEffect)Invoker.HEX.get())) {
         e.setCanceled(true);
      }
   }

   public static void alacrity(LivingEntity t) {
      alacrity(t, 6.5, 0.7);
   }

   public static void alacrity(LivingEntity t, double damage, double speed) {
      modifier(t, Attributes.f_22281_, ATTACK, "Invoker Alacrity damage", damage, Operation.ADDITION);
      modifier(t, Attributes.f_22283_, SPEED, "Invoker Alacrity speed", speed, Operation.MULTIPLY_TOTAL);
      t.getPersistentData().m_128356_("invoker_alacrity", t.m_9236_().m_46467_() + 160L);
   }

   public static void armor(LivingEntity t) {
      modifier(t, Attributes.f_22284_, ARMOR, "Invoker spirit armor", -4.0, Operation.ADDITION);
      t.getPersistentData().m_128356_("invoker_armor", t.m_9236_().m_46467_() + 100L);
   }

   public static void lift(ServerPlayer p, LivingEntity t) {
      InvokerState s = state(p);
      lift(p, t, Progression.ticks(s.quas, 1.2, 2.6), (float)Progression.rank(s.wex, 1.2, 5.0));
   }

   public static void lift(ServerPlayer p, LivingEntity t, int duration, float damage) {
      if (t instanceof EnderDragon) {
         damage(p, t, damage);
      } else if (!(t.m_20206_() > 6.0F) && !timed(t, "invoker_lift")) {
         CompoundTag n = t.getPersistentData();
         long now = t.m_9236_().m_46467_();
         n.m_128356_("invoker_lift", now + duration);
         n.m_128405_("invoker_lift_duration", duration);
         n.m_128350_("invoker_lift_damage", damage);
         n.m_128347_("invoker_baseY", t.m_20186_());
         n.m_128347_("invoker_x", t.m_20185_());
         n.m_128347_("invoker_z", t.m_20189_());
         n.m_128362_("invoker_lifter", p.m_20148_());
      }
   }

   public static void applyGhost(ServerPlayer p) {
      p.m_7292_(new MobEffectInstance(MobEffects.f_19609_, 10, 0, false, false));

      for (Mob mob : p.m_284548_().m_6443_(Mob.class, p.m_20191_().m_82400_(32.0), m -> m.m_5448_() == p)) {
         mob.m_6710_(null);
      }

      InvokerState s = state(p);
      modifier(p, Attributes.f_22279_, GHOST_SPEED, "Ghost Walk", Progression.rank(s.wex, -0.2, 0.15), Operation.MULTIPLY_TOTAL);

      for (LivingEntity t : targets(p, p.m_20182_(), 4.0)) {
         t.m_7292_(new MobEffectInstance(MobEffects.f_19597_, 15, Math.min(3, (s.quas - 1) / 2), false, true));
      }
   }

   @SubscribeEvent
   public static void playerTick(PlayerTickEvent e) {
      if (e.phase == Phase.END && e.player instanceof ServerPlayer p) {
         InvokerState s = state(p);
         s.tick();
         InvokerAttack.tick(p, s);
         passives(p, s);
         if (s.active && p.getPersistentData().m_128471_("PrimalBeastActive")) {
            s.active = false;
            s.ghost = 0;
            SpellEngine.cancel(p);
            sync(p);
         }

         if (p.m_6084_() && !p.m_5833_()) {
            if (s.active && s.ghost > 0 && p.f_19797_ % 5 == 0) {
               applyGhost(p);
            }

            if (s.active && p.f_19797_ % 10 == 0) {
               sync(p);
            }

            if (p.f_19797_ % 40 == 0) {
               p.getPersistentData().m_128365_("invoker_state", s.save());
            }
         } else {
            if (s.active) {
               s.active = false;
               s.ghost = 0;
               SpellEngine.cancel(p);
               sync(p);
            }
         }
      }
   }

   @SubscribeEvent
   public static void livingTick(LivingTickEvent e) {
      LivingEntity t = e.getEntity();
      if (!t.m_9236_().f_46443_) {
         CompoundTag n = t.getPersistentData();
         long now = t.m_9236_().m_46467_();
         boolean hex = t.m_21023_((MobEffect)Invoker.HEX.get());
         if (!n.m_128456_() || hex) {
            if (hex != n.m_128471_("invoker_hex_visible")) {
               if (hex) {
                  n.m_128379_("invoker_hex_visible", true);
               } else {
                  n.m_128473_("invoker_hex_visible");
               }

               InvokerNetwork.hex(t, hex ? t.m_21124_((MobEffect)Invoker.HEX.get()).m_19557_() : 0);
            }

            if (timed(t, "invoker_lift")) {
               int left = (int)(n.m_128454_("invoker_lift") - now);
               double rise = Math.min(4.2, (n.m_128451_("invoker_lift_duration") - left) * 0.33);
               Vec3 desired = new Vec3(n.m_128459_("invoker_x"), n.m_128459_("invoker_baseY") + rise, n.m_128459_("invoker_z"));
               if (t.m_9236_().m_45756_(t, t.m_20191_().m_82383_(desired.m_82546_(t.m_20182_())))) {
                  t.m_6021_(desired.f_82479_, desired.f_82480_, desired.f_82481_);
               }

               t.m_20256_(Vec3.f_82478_);
               t.f_19864_ = true;
               t.f_19789_ = 0.0F;
            } else if (n.m_128441_("invoker_lifter")) {
               UUID owner = n.m_128342_("invoker_lifter");
               n.m_128473_("invoker_lifter");
               n.m_128473_("invoker_lift");
               t.f_19789_ = 0.0F;
               n.m_128356_("invoker_fall_protect", now + 50L);
               ServerPlayer p = ((ServerLevel)t.m_9236_()).m_7654_().m_6846_().m_11259_(owner);
               if (p != null && p.m_9236_() == t.m_9236_()) {
                  damage(p, t, n.m_128457_("invoker_lift_damage"));
               }

               for (String key : new String[]{"invoker_lift_damage", "invoker_lift_duration", "invoker_baseY", "invoker_x", "invoker_z"}) {
                  n.m_128473_(key);
               }
            }

            if (timed(t, "invoker_push") && !timed(t, "invoker_lift")) {
               t.m_6478_(MoverType.SELF, new Vec3(n.m_128459_("invoker_push_x"), 0.0, n.m_128459_("invoker_push_z")));
               t.m_20334_(0.0, t.m_20184_().f_82480_, 0.0);
               t.f_19864_ = true;
            }

            if (!timed(t, "invoker_lift") && !timed(t, "invoker_stun") && !timed(t, "invoker_push")) {
               AttributeInstance movement = t.m_21051_(Attributes.f_22279_);
               if (movement != null) {
                  movement.m_22120_(CONTROL);
               }
            } else {
               modifier(t, Attributes.f_22279_, CONTROL, "Invoker control", -1.0, Operation.MULTIPLY_TOTAL);
            }

            if (timed(t, "invoker_stun")) {
               t.m_20334_(0.0, Math.min(0.0, t.m_20184_().f_82480_), 0.0);
               t.f_19864_ = true;
            }

            if (t instanceof Mob mob) {
               if (t.m_21023_((MobEffect)Invoker.HEX.get())) {
                  if (!n.m_128441_("invoker_hex_ai")) {
                     n.m_128379_("invoker_hex_ai", mob.m_21525_());
                  }

                  mob.m_21557_(true);
                  mob.m_6710_(null);
                  mob.m_21573_().m_26573_();
               } else if (n.m_128441_("invoker_hex_ai")) {
                  mob.m_21557_(n.m_128471_("invoker_hex_ai"));
                  n.m_128473_("invoker_hex_ai");
               }
            }

            cleanupModifier(t, n, "invoker_alacrity", now, Attributes.f_22281_, ATTACK);
            if (!timed(t, "invoker_alacrity")) {
               AttributeInstance a = t.m_21051_(Attributes.f_22283_);
               if (a != null) {
                  a.m_22120_(SPEED);
               }
            }

            cleanupModifier(t, n, "invoker_armor", now, Attributes.f_22284_, ARMOR);
            if (now % 20L == 0L) {
               for (String key : new String[]{"invoker_stun", "invoker_push", "invoker_disarm", "invoker_snap", "invoker_snap_next", "invoker_fall_protect"}) {
                  if (n.m_128441_(key) && n.m_128454_(key) <= now) {
                     n.m_128473_(key);
                  }
               }

               if (!n.m_128441_("invoker_push")) {
                  n.m_128473_("invoker_push_x");
                  n.m_128473_("invoker_push_z");
               }

               if (!n.m_128441_("invoker_snap")) {
                  n.m_128473_("invoker_snap_rank");
               }
            }

            if (n.m_128441_("invoker_spirit_expiry") && n.m_128454_("invoker_spirit_expiry") <= now) {
               t.m_146870_();
            }
         }
      }
   }

   private static void cleanupModifier(LivingEntity t, CompoundTag n, String key, long now, Attribute attr, UUID id) {
      if (n.m_128441_(key) && n.m_128454_(key) <= now) {
         AttributeInstance a = t.m_21051_(attr);
         if (a != null) {
            a.m_22120_(id);
         }

         n.m_128473_(key);
      }
   }

   @SubscribeEvent
   public static void incoming(LivingAttackEvent e) {
      LivingEntity t = e.getEntity();
      if (!t.m_9236_().f_46443_) {
         if (e.getSource().m_7639_() instanceof Mob mob && timed(mob, "invoker_disarm")) {
            e.setCanceled(true);
         } else if (e.getSource().m_7639_() instanceof LivingEntity attacker && attacker.m_21023_((MobEffect)Invoker.HEX.get())) {
            e.setCanceled(true);
         } else if (timed(t, "invoker_lift")) {
            e.setCanceled(true);
         } else {
            if (!e.getSource().m_276093_(ResourceKey.m_135785_(Registries.f_268580_, Invoker.id("arcane")))
               && e.getSource().m_7639_() instanceof LivingEntity attacker
               && (controlled(attacker) || timed(attacker, "invoker_disarm"))) {
               e.setCanceled(true);
            }
         }
      }
   }

   @SubscribeEvent
   public static void attack(AttackEntityEvent e) {
      if (!controlled(e.getEntity()) && !timed(e.getEntity(), "invoker_disarm")) {
         if (e.getEntity() instanceof ServerPlayer p && state(p).active && p.m_21205_().m_41619_()) {
            e.setCanceled(true);
            InvokerAttack.begin(p);
         } else {
            if (e.getEntity() instanceof ServerPlayer p && state(p).ghost > 0) {
               state(p).ghost = 0;
               sync(p);
            }
         }
      } else {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void spiritDrops(LivingDropsEvent e) {
      if (e.getEntity() instanceof Blaze && e.getEntity().getPersistentData().m_128403_("invoker_owner")) {
         e.getDrops().removeIf(drop -> drop.m_32055_().m_150930_(Items.f_42585_));
      }
   }

   @SubscribeEvent
   public static void fall(LivingFallEvent e) {
      if (timed(e.getEntity(), "invoker_fall_protect") || timed(e.getEntity(), "invoker_lift")) {
         e.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void target(LivingChangeTargetEvent e) {
      if (e.getNewTarget() instanceof ServerPlayer p && state(p).ghost > 0) {
         e.setNewTarget(null);
      }
   }

   @SubscribeEvent
   public static void hurt(LivingDamageEvent e) {
      LivingEntity t = e.getEntity();
      if (!t.m_9236_().f_46443_ && !(e.getAmount() <= 0.0F)) {
         if (timed(t, "invoker_snap") && !timed(t, "invoker_snap_next")) {
            CompoundTag n = t.getPersistentData();
            int q = Math.max(1, n.m_128451_("invoker_snap_rank"));
            n.m_128356_("invoker_snap_next", t.m_9236_().m_46467_() + Progression.ticks(q, 0.8, 0.59));
            n.m_128356_("invoker_stun", t.m_9236_().m_46467_() + 8L);
            ((ServerLevel)t.m_9236_()).m_8767_(ParticleTypes.f_175821_, t.m_20185_(), t.m_20186_() + 1.0, t.m_20189_(), 12, 0.3, 0.5, 0.3, 0.02);
            InvokerSounds.play((ServerLevel)t.m_9236_(), t.m_20182_(), "cold_snap_tick");
            e.setAmount(e.getAmount() + (float)Progression.rank(q, 0.65, 1.95) * 0.65F);
         }

         if (e.getSource().m_7639_() instanceof ServerPlayer p && state(p).ghost > 0) {
            state(p).ghost = 0;
            sync(p);
         }
      }
   }

   @SubscribeEvent
   public static void login(PlayerLoggedInEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         restoreItemCooldowns(p);
         sync(p);
      }
   }

   @SubscribeEvent
   public static void tracking(StartTracking e) {
      if (e.getEntity() instanceof ServerPlayer observer) {
         if (e.getTarget() instanceof ServerPlayer p) {
            InvokerNetwork.syncTo(observer, p);
         }

         if (e.getTarget() instanceof LivingEntity t) {
            InvokerNetwork.hexTo(observer, t);
         }
      }
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         InvokerState s = state(p);
         s.ghost = 0;
         p.getPersistentData().m_128365_("invoker_state", s.save());
         SpellEngine.cancel(p);
         InvokerAttack.cancel(p);
         STATES.remove(p.m_20148_());
      }
   }

   @SubscribeEvent
   public static void clonePlayer(Clone e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         InvokerState s = STATES.remove(p.m_20148_());
         if (s == null) {
            s = InvokerState.load(e.getOriginal().getPersistentData().m_128469_("invoker_state"));
         }

         s.active = false;
         s.ghost = 0;
         p.getPersistentData().m_128365_("invoker_state", s.save());
      }
   }

   @SubscribeEvent
   public static void dimension(PlayerChangedDimensionEvent e) {
      if (e.getEntity() instanceof ServerPlayer p) {
         state(p).ghost = 0;
         SpellEngine.cancel(p);
         InvokerAttack.cancel(p);
         sync(p);
      }
   }

   @SubscribeEvent
   public static void stopped(ServerStoppedEvent e) {
      InvokerAttack.clear();
      STATES.clear();
      SpellEngine.clear();
   }

   public static void resetCooldowns(ServerPlayer p) {
      InvokerState s = state(p);
      Arrays.fill(s.cooldowns, 0);
      s.invokeCooldown = s.hexCooldown = s.refresherCooldown = s.attackCooldown = s.attackWindup = 0;
      p.m_36335_().m_41527_((Item)Invoker.SCYTHE.get());
      p.m_36335_().m_41527_((Item)Invoker.REFRESHER.get());
      persist(p);
      sync(p);
   }

   @SubscribeEvent
   public static void commands(RegisterCommandsEvent e) {
      e.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_("invoker")
                        .then(
                           Commands.m_82127_("help")
                              .executes(
                                 c -> {
                                    ((CommandSourceStack)c.getSource())
                                       .m_288197_(
                                          () -> Component.m_237113_("/give @s invoker:essence | /invoker practice on|off | /invoker resetcooldowns"), false
                                       );
                                    return 1;
                                 }
                              )
                        ))
                     .then(((LiteralArgumentBuilder)Commands.m_82127_("resetcooldowns").requires(s -> s.m_6761_(2))).executes(c -> {
                        resetCooldowns(((CommandSourceStack)c.getSource()).m_81375_());
                        ((CommandSourceStack)c.getSource()).m_288197_(() -> Component.m_237113_("Cooldowns reset"), false);
                        return 1;
                     })))
                  .then(
                     ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.m_82127_("practice").requires(s -> s.m_6761_(2)))
                           .then(Commands.m_82127_("on").executes(c -> {
                              ServerPlayer p = ((CommandSourceStack)c.getSource()).m_81375_();
                              InvokerState s = state(p);
                              s.practice = true;
                              Arrays.fill(s.cooldowns, 0);
                              sync(p);
                              return 1;
                           })))
                        .then(Commands.m_82127_("off").executes(c -> {
                           ServerPlayer p = ((CommandSourceStack)c.getSource()).m_81375_();
                           state(p).practice = false;
                           sync(p);
                           return 1;
                        }))
                  ))
               .then(((LiteralArgumentBuilder)Commands.m_82127_("transform").requires(s -> s.m_6761_(2))).executes(c -> {
                  toggle(((CommandSourceStack)c.getSource()).m_81375_());
                  return 1;
               }))
         );
   }
}
