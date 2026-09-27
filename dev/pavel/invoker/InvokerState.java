package dev.pavel.invoker;

import net.minecraft.nbt.CompoundTag;

public final class InvokerState {
   public boolean active;
   public boolean practice;
   public boolean walletInitialized = true;
   public int attackCooldown;
   public int attackWindup;
   public int attackCadence = 6;
   public int[] orbs = new int[]{0, 0, 0};
   public int first = -1;
   public int second = -1;
   public int invokeCooldown;
   public int ghost;
   public int castTicks;
   public int[] cooldowns = new int[10];
   public int xp;
   public int quas = 1;
   public int wex = 1;
   public int exort = 1;
   public int upgrades;
   public int hexCooldown;
   public int refresherCooldown;
   public long requestTick = -1L;
   public int requests;

   public boolean upgrade(int id) {
      return id >= 0 && id < 4 && (this.upgrades & 1 << id) != 0;
   }

   public boolean learn(int orb) {
      if (orb == 0 && this.quas < 8) {
         this.quas++;
         return true;
      } else if (orb == 1 && this.wex < 8) {
         this.wex++;
         return true;
      } else if (orb == 2 && this.exort < 8) {
         this.exort++;
         return true;
      } else {
         return false;
      }
   }

   public void addOrb(int orb) {
      if (orb >= 0 && orb <= 2) {
         this.orbs[0] = this.orbs[1];
         this.orbs[1] = this.orbs[2];
         this.orbs[2] = orb;
      }
   }

   public void invoke() {
      Spell spell = Spell.recipe(this.orbs);
      if (spell != null) {
         int id = spell.ordinal();
         if (this.first != id) {
            this.second = this.first;
            this.first = id;
         }

         this.invokeCooldown = 0;
      }
   }

   public void tick() {
      this.attackCooldown = Math.max(0, this.attackCooldown - 1);
      this.hexCooldown = Math.max(0, this.hexCooldown - 1);
      this.refresherCooldown = Math.max(0, this.refresherCooldown - 1);
      this.invokeCooldown = 0;
      if (this.castTicks > 0) {
         this.castTicks--;
      }

      if (this.ghost > 0) {
         this.ghost--;
      }

      for (int i = 0; i < 10; i++) {
         this.cooldowns[i] = Math.max(0, this.cooldowns[i] - 1);
      }
   }

   public CompoundTag save() {
      CompoundTag n = new CompoundTag();
      n.m_128379_("active", this.active);
      n.m_128379_("practice", this.practice);
      n.m_128385_("orbs", this.orbs);
      n.m_128405_("first", this.first);
      n.m_128405_("second", this.second);
      n.m_128385_("cooldowns", this.cooldowns);
      n.m_128405_("invokeCooldown", this.invokeCooldown);
      n.m_128379_("walletV1", this.walletInitialized);
      n.m_128405_("xp", this.xp);
      n.m_128405_("quas", this.quas);
      n.m_128405_("wex", this.wex);
      n.m_128405_("exort", this.exort);
      n.m_128405_("upgrades", this.upgrades);
      n.m_128405_("hexCooldown", this.hexCooldown);
      n.m_128405_("refresherCooldown", this.refresherCooldown);
      return n;
   }

   public static InvokerState load(CompoundTag n) {
      InvokerState s = new InvokerState();
      if (n.m_128456_()) {
         return s;
      }

      s.active = n.m_128471_("active");
      s.practice = n.m_128471_("practice");
      s.walletInitialized = n.m_128471_("walletV1");
      s.xp = Math.max(0, n.m_128451_("xp"));
      s.quas = Progression.clampOrb(n.m_128451_("quas"));
      s.wex = Progression.clampOrb(n.m_128451_("wex"));
      s.exort = Progression.clampOrb(n.m_128451_("exort"));
      s.upgrades = n.m_128451_("upgrades") & 15;
      s.hexCooldown = Math.max(0, Math.min(400, n.m_128451_("hexCooldown")));
      s.refresherCooldown = Math.max(0, Math.min(2400, n.m_128451_("refresherCooldown")));
      s.invokeCooldown = 0;
      int[] o = n.m_128465_("orbs");
      if (Spell.recipe(o) != null) {
         s.orbs = o;
      }

      s.first = Spell.byId(n.m_128451_("first")) == null ? -1 : n.m_128451_("first");
      s.second = Spell.byId(n.m_128451_("second")) == null ? -1 : n.m_128451_("second");
      int[] cd = n.m_128465_("cooldowns");
      if (cd.length == 10) {
         for (int i = 0; i < 10; i++) {
            s.cooldowns[i] = Math.max(0, cd[i]);
         }
      }

      return s;
   }
}
