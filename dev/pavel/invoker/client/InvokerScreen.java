package dev.pavel.invoker.client;

import dev.pavel.invoker.Invoker;
import dev.pavel.invoker.InvokerNetwork;
import dev.pavel.invoker.Progression;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;

public final class InvokerScreen extends Screen {
   private final Screen parent;
   private int tab;
   private int left;
   private int top;
   private final List<Button> actions = new ArrayList<>();
   private static final String[] ORBS = new String[]{"Quas", "Wex", "Exort"};
   private static final String[] UPGRADES = new String[]{"Forge Spirit x2", "Chaos Meteor x3", "Deafening Blast x8", "Cataclysm"};

   public InvokerScreen(Screen parent) {
      super(Component.m_237113_("Invoker"));
      this.parent = parent;
   }

   protected void m_7856_() {
      this.left = (this.f_96543_ - 300) / 2;
      this.top = Math.max(4, (this.f_96544_ - 210) / 2);
      this.m_169413_();
      this.actions.clear();
      String[] tabs = new String[]{"Orbs", "Items", "Upgrades"};

      for (int i = 0; i < 3; i++) {
         int selected = i;
         this.m_142416_(Button.m_253074_(Component.m_237113_(tabs[i]), bx -> {
            this.tab = selected;
            this.m_7856_();
         }).m_252987_(this.left + 8 + i * 96, this.top + 27, 92, 20).m_253136_());
      }

      if (this.tab == 0) {
         for (int i = 0; i < 3; i++) {
            int orb = i;
            Button b = Button.m_253074_(Component.m_237113_("+"), button -> InvokerClient.send(10 + orb))
               .m_252987_(this.left + 251, this.top + 88 + i * 31, 32, 24)
               .m_253136_();
            this.actions.add((Button)this.m_142416_(b));
         }
      }

      if (this.tab == 1) {
         for (int i = 0; i < 2; i++) {
            int action = 20 + i;
            Button b = Button.m_253074_(Component.m_237113_(Progression.itemCost(action) + " XP"), button -> InvokerClient.send(action))
               .m_252987_(this.left + 211, this.top + 83 + i * 51, 72, 24)
               .m_253136_();
            this.actions.add((Button)this.m_142416_(b));
         }
      }

      if (this.tab == 2) {
         for (int i = 0; i < 4; i++) {
            int action = 22 + i;
            Button b = Button.m_253074_(Component.m_237113_("55 XP"), button -> InvokerClient.send(action))
               .m_252987_(this.left + 215, this.top + 74 + i * 26, 68, 22)
               .m_253136_();
            this.actions.add((Button)this.m_142416_(b));
         }
      }

      this.m_142416_(Button.m_253074_(Component.m_237113_("Back"), bx -> this.m_7379_()).m_252987_(this.left + 161, this.top + 183, 78, 20).m_253136_());
      this.m_142416_(
         Button.m_253074_(Component.m_237113_("Transform"), bx -> InvokerClient.send(6)).m_252987_(this.left + 61, this.top + 183, 92, 20).m_253136_()
      );
      this.refresh();
   }

   private int balance() {
      InvokerNetwork.Snapshot s = InvokerClient.local();
      return s == null ? 0 : s.xp();
   }

   private void refresh() {
      InvokerNetwork.Snapshot s = InvokerClient.local();
      if (s == null) {
         this.actions.forEach(bx -> bx.f_93623_ = false);
      } else {
         boolean allowed = this.f_96541_.f_91074_ != null
            && this.f_96541_.f_91074_.m_6084_()
            && !this.f_96541_.f_91074_.m_5833_()
            && !this.f_96541_.f_91074_.m_21023_((MobEffect)Invoker.HEX.get());
         int[] ranks = new int[]{s.quas(), s.wex(), s.exort()};

         for (int i = 0; i < this.actions.size(); i++) {
            Button b = this.actions.get(i);
            if (this.tab == 0) {
               b.f_93623_ = allowed && ranks[i] < 8 && this.balance() >= Progression.orbCost(ranks[0], ranks[1], ranks[2]);
            }

            if (this.tab == 1) {
               b.f_93623_ = allowed && this.balance() >= Progression.itemCost(20 + i) && this.f_96541_.f_91074_.m_150109_().m_36062_() >= 0;
               b.m_257544_(
                  Tooltip.m_257550_(
                     Component.m_237113_(i == 0 ? "Hex: 2.8 s | Cooldown: 20 s" : "Refresh spells | Cooldown: 120 s\nDoes not refresh Scythe of Vyse")
                  )
               );
            }

            if (this.tab == 2) {
               boolean owned = (s.upgrades() & 1 << i) != 0;
               b.m_93666_(Component.m_237113_(owned ? "Owned" : "55 XP"));
               b.f_93623_ = allowed && !owned && this.balance() >= 55;
               if (i == 3) {
                  b.m_257544_(Tooltip.m_257550_(Component.m_237113_("Two Sun Strikes per mob within 14 blocks\nAlt + cast: Sun Strike")));
               }
            }
         }
      }
   }

   public void m_86600_() {
      this.refresh();
   }

   public void m_88315_(GuiGraphics g, int mouseX, int mouseY, float partial) {
      this.m_280273_(g);
      g.m_280509_(this.left, this.top, this.left + 300, this.top + 210, -266791902);
      g.m_280509_(this.left, this.top, this.left + 300, this.top + 2, -2838940);
      g.m_280653_(this.f_96547_, this.f_96539_, this.left + 150, this.top + 10, -1451848);
      InvokerNetwork.Snapshot s = InvokerClient.local();
      if (s != null) {
         int cost = Progression.orbCost(s.quas(), s.wex(), s.exort());
         int xp = this.balance();
         int missing = Math.max(0, cost - xp);
         String progress = cost == 0 ? "Orbs: MAX" : "Orb: " + Math.min(xp, cost) + " / " + cost + " XP";
         g.m_280056_(this.f_96547_, progress, this.left + 10, this.top + 53, -1451848, false);
         g.m_280056_(this.f_96547_, "XP: " + this.balance(), this.left + 207, this.top + 53, -4332127, false);
         g.m_280509_(this.left + 10, this.top + 66, this.left + 290, this.top + 70, -12963769);
         float f = cost == 0 ? 1.0F : Math.max(0.0F, Math.min(1.0F, (float)xp / cost));
         g.m_280509_(this.left + 10, this.top + 66, this.left + 10 + (int)(280.0F * f), this.top + 70, -5074717);
         if (this.tab == 0) {
            int[] ranks = new int[]{s.quas(), s.wex(), s.exort()};
            g.m_280056_(
               this.f_96547_,
               cost == 0 ? "MAX" : (missing == 0 ? "Ready" : "Need " + missing + " XP") + " | Cost: " + cost + " XP",
               this.left + 10,
               this.top + 76,
               -2838940,
               false
            );

            for (int i = 0; i < 3; i++) {
               int y = this.top + 88 + i * 31;
               InvokerClient.icon(g, ORBS[i].toLowerCase(Locale.ROOT), this.left + 14, y, 26);
               g.m_280056_(this.f_96547_, ORBS[i], this.left + 48, y + 8, -1451848, false);
               g.m_280056_(this.f_96547_, ranks[i] + " / 8", this.left + 191, y + 8, -3426336, false);
            }
         } else if (this.tab == 1) {
            String[] names = new String[]{"Scythe of Vyse", "Refresher Orb"};
            String[] textures = new String[]{"scythe_of_vyse", "refresher_orb"};

            for (int i = 0; i < 2; i++) {
               int y = this.top + 78 + i * 51;
               InvokerClient.icon(g, textures[i], this.left + 11, y, 34);
               g.m_280056_(this.f_96547_, names[i], this.left + 52, y + 11, -1451848, false);
            }
         } else {
            for (int i = 0; i < 4; i++) {
               g.m_280056_(this.f_96547_, UPGRADES[i], this.left + 12, this.top + 81 + i * 26, -1451848, false);
            }
         }

         if (mouseX >= this.left + 10 && mouseX <= this.left + 290 && mouseY >= this.top + 64 && mouseY <= this.top + 72) {
            g.m_280557_(
               this.f_96547_,
               Component.m_237113_(cost == 0 ? "All orbs upgraded" : (missing == 0 ? "Orb upgrade ready" : "Next orb: " + missing + " XP needed")),
               mouseX,
               mouseY
            );
         }
      }

      super.m_88315_(g, mouseX, mouseY, partial);
   }

   public boolean m_7043_() {
      return false;
   }

   public void m_7379_() {
      this.f_96541_.m_91152_(this.parent);
   }
}
