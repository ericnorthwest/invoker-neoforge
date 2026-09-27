package dev.pavel.invoker.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.pavel.invoker.HudLayout;
import dev.pavel.invoker.Invoker;
import dev.pavel.invoker.InvokerNetwork;
import dev.pavel.invoker.Spell;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.EntityRenderersEvent.RegisterRenderers;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.client.event.ScreenEvent.Init.Post;
import net.minecraftforge.client.event.ScreenEvent.Render.Pre;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(modid = "invoker", value = Dist.CLIENT)
public final class InvokerClient {
   private static int attackCadence = 6;
   private static final Map<UUID, InvokerNetwork.Snapshot> STATES = new HashMap<>();
   private static InvokerModel model;
   private static int handTicks;
   private static int handAction;
   private static int attackDelay;
   private static final int[] COLORS = new int[]{-8926721, -4752641, -23747};
   private static final String[] ACTIONS = new String[]{"quas", "wex", "exort", "invoke", "first", "second"};
   private static final int[] DEFAULTS = new int[]{90, 88, 67, 82, 71, 86};
   public static final KeyMapping[] KEYS = new KeyMapping[6];
   private static final Set<String> ORIGINAL_ICONS;

   private static InvokerModel model() {
      if (model == null) {
         model = new InvokerModel();
      }

      return model;
   }

   public static void accept(InvokerNetwork.Snapshot s) {
      STATES.put(s.player(), s);
   }

   public static InvokerNetwork.Snapshot local() {
      Minecraft mc = Minecraft.m_91087_();
      return mc.f_91074_ == null ? null : STATES.get(mc.f_91074_.m_20148_());
   }

   public static void send(int action) {
      InvokerNetwork.CHANNEL.sendToServer(new InvokerNetwork.Request(action));
   }

   @SubscribeEvent
   public static void inventory(Post e) {
      Screen screen = e.getScreen();
      if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
         AbstractContainerScreen<?> container = (AbstractContainerScreen<?>)screen;
         e.addListener(new InvokerClient.InvokerTab(container));
      }
   }

   @SubscribeEvent
   public static void layoutTab(Pre e) {
      for (GuiEventListener child : e.getScreen().m_6702_()) {
         if (child instanceof InvokerClient.InvokerTab tab) {
            tab.position();
         }
      }
   }

   @SubscribeEvent
   public static void attack(InteractionKeyMappingTriggered event) {
      Minecraft mc = Minecraft.m_91087_();
      InvokerNetwork.Snapshot s = local();
      if (event.isAttack() && mc.f_91074_ != null && mc.f_91080_ == null && s != null && s.active() && mc.f_91074_.m_21205_().m_41619_()) {
         if (mc.f_91077_ == null || mc.f_91077_.m_6662_() != Type.BLOCK) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (attackDelay == 0 && !HexRenderer.isHexed(mc.f_91074_)) {
               send(7);
               attackCadence += 4;
               attackDelay = 8 + attackCadence / 7;
               attackCadence %= 7;
               handAction = 7;
               handTicks = 10;
            }
         }
      }
   }

   @SubscribeEvent
   public static void tick(ClientTickEvent e) {
      if (e.phase == Phase.END) {
         Minecraft mc = Minecraft.m_91087_();
         if (mc.f_91073_ != null && mc.f_91074_ != null && !mc.m_91104_()) {
            STATES.replaceAll(
               (id, sx) -> {
                  int[] cd = (int[])sx.cooldowns().clone();

                  for (int ix = 0; ix < 10; ix++) {
                     cd[ix] = Math.max(0, cd[ix] - 1);
                  }

                  return new InvokerNetwork.Snapshot(
                     id,
                     sx.active(),
                     sx.practice(),
                     sx.orbs(),
                     sx.first(),
                     sx.second(),
                     cd,
                     Math.max(0, sx.ghost() - 1),
                     Math.max(0, sx.castTicks() - 1),
                     sx.xp(),
                     sx.quas(),
                     sx.wex(),
                     sx.exort(),
                     sx.upgrades()
                  );
               }
            );
            if (handTicks > 0) {
               handTicks--;
            }

            if (attackDelay > 0) {
               attackDelay--;
            }

            InvokerNetwork.Snapshot s = STATES.get(mc.f_91074_.m_20148_());

            for (int i = 0; i < 6; i++) {
               while (KEYS[i].m_90859_()) {
                  if (mc.f_91080_ == null && mc.f_91074_.m_6084_() && !mc.f_91074_.m_21023_((MobEffect)Invoker.HEX.get()) && s != null && s.active()) {
                     InvokerNetwork.CHANNEL.sendToServer(new InvokerNetwork.Request(i, Screen.m_96639_()));
                     handAction = i;
                     handTicks = i < 3 ? 8 : 10;
                  }
               }
            }

            if (mc.f_91074_.f_19797_ % 200 == 0) {
               STATES.keySet().removeIf(id -> mc.f_91073_.m_46003_(id) == null);
            }
         }
      }
   }

   @SubscribeEvent
   public static void disconnect(LoggingOut e) {
      STATES.clear();
      handTicks = 0;
      attackDelay = 0;
      attackCadence = 6;
   }

   @SubscribeEvent
   public static void render(net.minecraftforge.client.event.RenderPlayerEvent.Pre e) {
      Player p = e.getEntity();
      InvokerNetwork.Snapshot s = STATES.get(p.m_20148_());
      Minecraft mc = Minecraft.m_91087_();
      if (HexRenderer.render(p, e.getPartialTick(), e.getPoseStack(), e.getMultiBufferSource(), e.getPackedLight())) {
         e.setCanceled(true);
      } else if (s != null && s.active() && !p.m_5833_() && mc.f_91074_ != null) {
         e.setCanceled(true);
         if (s.ghost() <= 0 && !p.m_20177_(mc.f_91074_)) {
            PoseStack pose = e.getPoseStack();
            pose.m_85836_();
            float time = p.f_19797_ + e.getPartialTick();

            for (int i = 0; i < 3; i++) {
               float a = time * 0.055F + i * (float) Math.PI * 2.0F / 3.0F;
               int color = COLORS[Math.floorMod(s.orbs()[i], 3)];
               ArcaneRenderer.box(
                  pose,
                  e.getMultiBufferSource(),
                  (float)Math.cos(a) * 0.85F,
                  1.3F + (float)Math.sin(a * 2.0F) * 0.13F,
                  (float)Math.sin(a) * 0.85F,
                  0.22F,
                  0.22F,
                  0.22F,
                  (color >> 16 & 0xFF) / 255.0F,
                  (color >> 8 & 0xFF) / 255.0F,
                  (color & 0xFF) / 255.0F,
                  0.95F,
                  time * 0.045F
               );
            }

            pose.m_252781_(Axis.f_252436_.m_252977_(180.0F - Mth.m_14189_(e.getPartialTick(), p.f_20884_, p.f_20883_)));
            if (p.f_20919_ > 0) {
               pose.m_252781_(Axis.f_252403_.m_252977_(Math.min(90, p.f_20919_ * 5)));
            }

            pose.m_85841_(-1.0F, -1.0F, 1.0F);
            pose.m_85837_(0.0, -1.501 + (p.m_6047_() ? 0.12 : 0.0), 0.0);
            model().render(p, s, e.getPartialTick(), pose, e.getMultiBufferSource(), e.getPackedLight());
            pose.m_85849_();
         }
      }
   }

   @SubscribeEvent
   public static void hand(RenderHandEvent e) {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91074_ != null) {
         boolean hiddenItem = e.getItemStack().m_150930_((Item)Invoker.SCYTHE.get()) || e.getItemStack().m_150930_((Item)Invoker.REFRESHER.get());
         InvokerNetwork.Snapshot s = STATES.get(mc.f_91074_.m_20148_());
         if (s != null && s.active()) {
            e.setCanceled(true);
            if (s.ghost() <= 0) {
               boolean left = e.getHand() == InteractionHand.OFF_HAND;
               PoseStack arms = e.getPoseStack();
               arms.m_85836_();
               float pulse = (float)Math.sin(Math.PI * Math.max(0.0F, handTicks - e.getPartialTick()) / (handAction < 3 ? 8 : 10));
               if (handAction < 3) {
                  if (left == (handAction % 2 == 0)) {
                     arms.m_85837_(0.0, pulse * 0.19, -pulse * 0.08);
                     arms.m_252781_(Axis.f_252529_.m_252977_(-pulse * 12.0F));
                  }
               } else {
                  arms.m_85837_(left ? -pulse * 0.025 : pulse * 0.025, pulse * 0.025, -pulse * 0.2);
               }

               model().hand(arms, e.getMultiBufferSource(), left, e.getSwingProgress());
               arms.m_85849_();
               if (!hiddenItem && !e.getItemStack().m_41619_()) {
                  PoseStack pose = e.getPoseStack();
                  pose.m_85836_();
                  pose.m_85837_(left ? -0.55 : 0.55, -0.25, -0.85);
                  pose.m_85841_(0.65F, 0.65F, 0.65F);
                  mc.m_91290_()
                     .m_234586_()
                     .m_269530_(
                        mc.f_91074_,
                        e.getItemStack(),
                        left ? ItemDisplayContext.FIRST_PERSON_LEFT_HAND : ItemDisplayContext.FIRST_PERSON_RIGHT_HAND,
                        left,
                        pose,
                        e.getMultiBufferSource(),
                        e.getPackedLight()
                     );
                  pose.m_85849_();
               }
            }
         }
      }
   }

   private static String key(int i) {
      return KEYS[i].m_90863_().getString();
   }

   public static void hud(GuiGraphics g, int w, int h) {
      Minecraft mc = Minecraft.m_91087_();
      if (mc.f_91074_ != null && !mc.f_91066_.f_92062_ && !mc.f_91074_.m_5833_()) {
         InvokerNetwork.Snapshot s = STATES.get(mc.f_91074_.m_20148_());
         if (s != null && s.active()) {
            HudLayout layout = HudLayout.fit(h);
            int size = layout.size();
            int top = layout.top();
            int gap = layout.gap();

            for (Spell spell : Spell.values()) {
               int id = spell.ordinal();
               int yy = top + id * (size + gap);
               int cd = s.cooldowns()[id];
               icon(g, spell.name().toLowerCase(Locale.ROOT), 5, yy, size);
               if (cd > 0) {
                  g.m_280509_(5, yy, 5 + size, yy + size, -1728053248);
                  g.m_280137_(mc.f_91062_, String.format(Locale.ROOT, "%.1f", cd / 20.0F), 5 + size / 2, yy + (size - 8) / 2, -1);
               }
            }

            int y = h - 112;
            int c = w / 2;

            for (int i = 0; i < 3; i++) {
               int o = Math.floorMod(s.orbs()[i], 3);
               icon(g, new String[]{"quas", "wex", "exort"}[o], c - 53 + i * 27, y, 24);
            }

            icon(g, "invoke", c + 30, y, 24);
            g.m_280137_(mc.f_91062_, key(3), c + 42, y + 25, -1648451);

            for (int i = 0; i < 2; i++) {
               Spell spell = Spell.byId(i == 0 ? s.first() : s.second());
               int x = c - 36 + i * 40;
               int yy = y + 40;
               g.m_280509_(x - 1, yy - 1, x + 33, yy + 33, -868999106);
               if (spell != null) {
                  icon(g, spell.name().toLowerCase(Locale.ROOT), x, yy, 32);
                  int cd = s.cooldowns()[spell.ordinal()];
                  if (cd > 0) {
                     g.m_280509_(x, yy, x + 32, yy + 32, -1728053248);
                     g.m_280137_(mc.f_91062_, String.format(Locale.ROOT, "%.1f", cd / 20.0F), x + 16, yy + 12, -1);
                  }
               }

               g.m_280137_(mc.f_91062_, key(4 + i), x + 16, yy + 34, -1648451);
            }
         }
      }
   }

   public static void icon(GuiGraphics g, String n, int x, int y, int size) {
      int inset = Math.min((size - 1) / 2, Math.max(2, (int)Math.ceil(size * 0.18)));
      int inner = Math.max(1, size - inset * 2);
      inner = Math.min(size, Math.max(1, Math.round(inner * 1.5F)));
      inset = (size - inner) / 2;
      g.m_280509_(x, y, x + size, y + size, -585690337);
      int pixels = ORIGINAL_ICONS.contains(n) ? 128 : 32;
      g.m_280411_(Invoker.id("textures/gui/" + n + ".png"), x + inset, y + inset, inner, inner, 0.0F, 0.0F, pixels, pixels, pixels, pixels);
   }

   static {
      for (int i = 0; i < 6; i++) {
         final int index = i;
         KEYS[i] = new KeyMapping(
            "key.invoker." + ACTIONS[i],
            KeyConflictContext.IN_GAME,
            com.mojang.blaze3d.platform.InputConstants.Type.KEYSYM,
            DEFAULTS[i],
            "key.categories.invoker"
         ) {
            public int compareTo(KeyMapping other) {
               for (int j = 0; j < InvokerClient.KEYS.length; j++) {
                  if (InvokerClient.KEYS[j] == other) {
                     return Integer.compare(index, j);
                  }
               }

               return super.compareTo(other);
            }
         };
      }

      ORIGINAL_ICONS = Set.of(
         "deafening_blast",
         "chaos_meteor",
         "forge_spirit",
         "sun_strike",
         "alacrity",
         "tornado",
         "emp",
         "ice_wall",
         "ghost_walk",
         "cold_snap",
         "invoke",
         "exort",
         "wex",
         "quas"
      );
   }

   private static final class InvokerTab extends Button {
      private final AbstractContainerScreen<?> screen;

      InvokerTab(AbstractContainerScreen<?> screen) {
         super(0, 0, 28, 28, Component.m_237113_("Invoker"), b -> Minecraft.m_91087_().m_91152_(new InvokerScreen(screen)), f_252438_);
         this.screen = screen;
         this.m_257544_(Tooltip.m_257550_(Component.m_237113_("Invoker")));
         this.position();
      }

      void position() {
         int left = this.screen.getGuiLeft();
         int right = left + this.screen.getXSize();
         boolean book = this.screen instanceof InventoryScreen inv && inv.m_5564_().m_100385_();
         int x = left - 32;
         if (book) {
            x = right + 4;
            if (x + 28 > this.screen.f_96543_ - 2) {
               x = 2;
            }
         }

         this.m_252865_(Math.max(2, Math.min(this.screen.f_96543_ - 30, x)));
         this.m_253211_(Math.max(2, Math.min(this.screen.f_96544_ - 30, this.screen.getGuiTop() + 34)));
      }

      public void m_87963_(GuiGraphics g, int mouseX, int mouseY, float partial) {
         g.m_280509_(this.m_252754_(), this.m_252907_(), this.m_252754_() + 28, this.m_252907_() + 28, this.m_198029_() ? -11910 : -7900847);
         InvokerClient.icon(g, "invoke", this.m_252754_() + 2, this.m_252907_() + 2, 24);
      }
   }

   @EventBusSubscriber(modid = "invoker", value = Dist.CLIENT, bus = Bus.MOD)
   public static final class Registration {
      @SubscribeEvent
      public static void keys(RegisterKeyMappingsEvent e) {
         for (KeyMapping k : InvokerClient.KEYS) {
            e.register(k);
         }
      }

      @SubscribeEvent
      public static void renderers(RegisterRenderers e) {
         e.registerEntityRenderer((EntityType)Invoker.VISUAL.get(), ArcaneRenderer::new);
      }

      @SubscribeEvent
      public static void overlays(RegisterGuiOverlaysEvent e) {
         e.registerAboveAll("invoker", (gui, g, partial, w, h) -> InvokerClient.hud(g, w, h));
      }
   }
}
