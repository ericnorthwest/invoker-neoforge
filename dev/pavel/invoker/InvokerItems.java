package dev.pavel.invoker;

import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;

public final class InvokerItems extends Item {
   public static final int HEX_TICKS = 56;
   public static final int HEX_COOLDOWN = 400;
   public static final int REFRESHER_COOLDOWN = 2400;
   private final boolean refresher;

   public InvokerItems(boolean refresher) {
      super(new Properties().m_41487_(1).m_41497_(Rarity.EPIC));
      this.refresher = refresher;
   }

   public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
      ItemStack stack = player.m_21120_(hand);
      if (level.f_46443_) {
         return InteractionResultHolder.m_19090_(stack);
      }

      if (player instanceof ServerPlayer p && p.m_6084_() && !p.m_5833_() && !InvokerLogic.controlled(p)) {
         InvokerState s = InvokerLogic.state(p);
         if (this.refresher) {
            if (s.refresherCooldown > 0) {
               return InteractionResultHolder.m_19100_(stack);
            }

            refresh(s);
            p.m_36335_().m_41524_(this, 2400);
            InvokerSounds.play(p.m_284548_(), p.m_20182_(), "refresher");
         } else if (!hex(p, InvokerLogic.aimed(p, 20.0, false))) {
            return InteractionResultHolder.m_19100_(stack);
         }

         s.ghost = 0;
         InvokerLogic.persist(p);
         InvokerLogic.sync(p);
         return InteractionResultHolder.m_19090_(stack);
      } else {
         return InteractionResultHolder.m_19100_(stack);
      }
   }

   public static boolean hex(ServerPlayer p, LivingEntity target) {
      InvokerState s = InvokerLogic.state(p);
      if (!p.m_6084_()
         || p.m_5833_()
         || InvokerLogic.controlled(p)
         || s.hexCooldown > 0
         || target == null
         || target.m_9236_() != p.m_9236_()
         || !InvokerLogic.valid(p, target)
         || target instanceof EnderDragon
         || target instanceof WitherBoss
         || InvokerLogic.distanceToBoxSquared(p.m_146892_(), target.m_20191_()) > 400.0
         || !p.m_142582_(target)) {
         return false;
      }

      if (!target.m_7292_(new MobEffectInstance((MobEffect)Invoker.HEX.get(), 56, 0, false, false))) {
         return false;
      }

      target.m_5810_();
      if (target instanceof Mob mob) {
         CompoundTag n = mob.getPersistentData();
         if (!n.m_128441_("invoker_hex_ai")) {
            n.m_128379_("invoker_hex_ai", mob.m_21525_());
         }

         mob.m_21557_(true);
         mob.m_6710_(null);
         mob.m_21573_().m_26573_();
      }

      s.hexCooldown = 400;
      s.ghost = 0;
      p.m_36335_().m_41524_((Item)Invoker.SCYTHE.get(), 400);
      InvokerNetwork.hex(target, 56);
      InvokerSounds.play(p.m_284548_(), target.m_20182_(), "hex");
      InvokerLogic.persist(p);
      InvokerLogic.sync(p);
      return true;
   }

   public static void refresh(InvokerState s) {
      Arrays.fill(s.cooldowns, 0);
      s.invokeCooldown = 0;
      s.refresherCooldown = 2400;
   }
}
