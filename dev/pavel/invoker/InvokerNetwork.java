package dev.pavel.invoker;

import dev.pavel.invoker.client.HexRenderer;
import dev.pavel.invoker.client.InvokerClient;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.NetworkEvent.Context;
import net.minecraftforge.network.simple.SimpleChannel;

public final class InvokerNetwork {
   public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Invoker.id("main"), () -> "6", "6"::equals, "6"::equals);

   public static void register() {
      CHANNEL.messageBuilder(InvokerNetwork.Request.class, 0, NetworkDirection.PLAY_TO_SERVER).encoder((m, b) -> {
         b.writeByte(m.action);
         b.writeBoolean(m.alt);
      }).decoder(b -> new InvokerNetwork.Request(b.readUnsignedByte(), b.readBoolean())).consumerMainThread((m, c) -> {
         ServerPlayer p = ((Context)c.get()).getSender();
         if (p != null) {
            InvokerLogic.request(p, m.action, m.alt);
         }
      }).add();
      CHANNEL.messageBuilder(InvokerNetwork.Snapshot.class, 1, NetworkDirection.PLAY_TO_CLIENT)
         .encoder(InvokerNetwork.Snapshot::encode)
         .decoder(InvokerNetwork.Snapshot::decode)
         .consumerMainThread((m, c) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> InvokerClient.accept(m)))
         .add();
      CHANNEL.messageBuilder(InvokerNetwork.HexStatus.class, 2, NetworkDirection.PLAY_TO_CLIENT)
         .encoder((m, b) -> {
            b.m_130077_(m.entity());
            b.m_130130_(m.ticks());
         })
         .decoder(b -> new InvokerNetwork.HexStatus(b.m_130259_(), b.m_130242_()))
         .consumerMainThread((m, c) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HexRenderer.accept(m)))
         .add();
   }

   public static void hex(LivingEntity target, int ticks) {
      CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> target), new InvokerNetwork.HexStatus(target.m_20148_(), ticks));
   }

   public static void hexTo(ServerPlayer observer, LivingEntity target) {
      MobEffectInstance effect = target.m_21124_((MobEffect)Invoker.HEX.get());
      if (effect != null) {
         CHANNEL.send(PacketDistributor.PLAYER.with(() -> observer), new InvokerNetwork.HexStatus(target.m_20148_(), effect.m_19557_()));
      }
   }

   public static void sync(ServerPlayer p) {
      CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), InvokerNetwork.Snapshot.of(p));
   }

   public static void syncTo(ServerPlayer observer, ServerPlayer p) {
      CHANNEL.send(PacketDistributor.PLAYER.with(() -> observer), InvokerNetwork.Snapshot.of(p));
   }

   public record HexStatus(UUID entity, int ticks) {
   }

   public record Request(int action, boolean alt) {
      public Request(int action) {
         this(action, false);
      }
   }

   public record Snapshot(
      UUID player,
      boolean active,
      boolean practice,
      int[] orbs,
      int first,
      int second,
      int[] cooldowns,
      int ghost,
      int castTicks,
      int xp,
      int quas,
      int wex,
      int exort,
      int upgrades
   ) {
      static InvokerNetwork.Snapshot of(ServerPlayer p) {
         InvokerState s = InvokerLogic.state(p);
         return new InvokerNetwork.Snapshot(
            p.m_20148_(),
            s.active,
            s.practice,
            (int[])s.orbs.clone(),
            s.first,
            s.second,
            (int[])s.cooldowns.clone(),
            s.ghost,
            s.castTicks,
            s.xp,
            s.quas,
            s.wex,
            s.exort,
            s.upgrades
         );
      }

      static void encode(InvokerNetwork.Snapshot m, FriendlyByteBuf b) {
         b.m_130077_(m.player);
         b.writeBoolean(m.active);
         b.writeBoolean(m.practice);

         for (int o : m.orbs) {
            b.writeByte(o);
         }

         b.writeByte(m.first);
         b.writeByte(m.second);

         for (int cd : m.cooldowns) {
            b.m_130130_(cd);
         }

         b.m_130130_(m.ghost);
         b.m_130130_(m.castTicks);
         b.m_130130_(m.xp);
         b.writeByte(m.quas);
         b.writeByte(m.wex);
         b.writeByte(m.exort);
         b.writeByte(m.upgrades);
      }

      static InvokerNetwork.Snapshot decode(FriendlyByteBuf b) {
         UUID p = b.m_130259_();
         boolean a = b.readBoolean();
         boolean pr = b.readBoolean();
         int[] o = new int[]{b.readByte(), b.readByte(), b.readByte()};
         int f = b.readByte();
         int s = b.readByte();
         int[] c = new int[10];

         for (int i = 0; i < 10; i++) {
            c[i] = b.m_130242_();
         }

         return new InvokerNetwork.Snapshot(
            p,
            a,
            pr,
            o,
            f,
            s,
            c,
            b.m_130242_(),
            b.m_130242_(),
            b.m_130242_(),
            b.readUnsignedByte(),
            b.readUnsignedByte(),
            b.readUnsignedByte(),
            b.readUnsignedByte()
         );
      }
   }
}
