package dev.pavel.invoker;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class ArcaneVisual extends Entity implements IEntityAdditionalSpawnData {
   private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.m_135353_(ArcaneVisual.class, EntityDataSerializers.f_135028_);
   private long born;
   private double targetX;
   private double targetY;
   private double targetZ;
   private int positionSteps;
   private static long particleTick = Long.MIN_VALUE;
   private static int particleBudget;

   public ArcaneVisual(EntityType<? extends ArcaneVisual> type, Level level) {
      super(type, level);
      this.f_19794_ = true;
      this.born = level.m_46467_();
   }

   public void writeSpawnData(FriendlyByteBuf buffer) {
      buffer.m_130130_(this.kind());
      buffer.writeLong(this.born);
   }

   public void readSpawnData(FriendlyByteBuf buffer) {
      this.kind(buffer.m_130242_());
      this.born = buffer.readLong();
      this.m_146867_();
   }

   public float visualAge(float partial) {
      return (float)Math.max(0L, this.m_9236_().m_46467_() - this.born) + partial;
   }

   protected void m_8097_() {
      this.f_19804_.m_135372_(KIND, 0);
   }

   public int kind() {
      return (Integer)this.f_19804_.m_135370_(KIND);
   }

   public void kind(int kind) {
      this.f_19804_.m_135381_(KIND, kind);
   }

   protected void m_7378_(CompoundTag n) {
   }

   protected void m_7380_(CompoundTag n) {
   }

   public boolean m_142391_() {
      return false;
   }

   public Packet<ClientGamePacketListener> m_5654_() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void m_6453_(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
      if (this.kind() == 10 && !teleport) {
         this.targetX = x;
         this.targetY = y;
         this.targetZ = z;
         this.positionSteps = 2;
         this.m_146922_(yaw);
         this.m_146926_(pitch);
      } else {
         super.m_6453_(x, y, z, yaw, pitch, steps, teleport);
         this.positionSteps = 0;
      }
   }

   public void m_8119_() {
      super.m_8119_();
      if (!this.m_9236_().f_46443_) {
         if (this.f_19797_ > 400) {
            this.m_146870_();
         }
      } else {
         if (this.positionSteps > 0) {
            this.m_6034_(
               this.m_20185_() + (this.targetX - this.m_20185_()) / this.positionSteps,
               this.m_20186_() + (this.targetY - this.m_20186_()) / this.positionSteps,
               this.m_20189_() + (this.targetZ - this.m_20189_()) / this.positionSteps
            );
            this.positionSteps--;
         }

         long now = this.m_9236_().m_46467_();
         if (particleTick != now) {
            particleTick = now;
            particleBudget = 90;
         }

         if (particleBudget > 0 && this.m_9236_().m_45930_(this, 48.0) != null) {
            int count = this.kind() == 1 ? 3 : (this.kind() != 0 && this.kind() != 2 ? 1 : 2);

            for (int i = 0; i < count && particleBudget > 0; particleBudget--) {
               double angle = (now * 0.24 + i * 2.1 + this.m_19879_()) % (Math.PI * 2);
               double r = this.kind() == 1 ? 1.2 : (this.kind() == 3 ? 2.1 : 0.7);

               SimpleParticleType particle = switch (this.kind()) {
                  case 0, 4 -> ParticleTypes.f_175821_;
                  case 1 -> i == 0 ? ParticleTypes.f_123762_ : ParticleTypes.f_123744_;
                  case 2, 7 -> ParticleTypes.f_175830_;
                  default -> ParticleTypes.f_123810_;
               };
               this.m_9236_()
                  .m_7106_(
                     particle,
                     this.m_20185_() + Math.cos(angle) * r,
                     this.m_20186_() + (this.kind() == 0 ? (now + i) % 12L * 0.4 : 0.2),
                     this.m_20189_() + Math.sin(angle) * r,
                     -Math.sin(angle) * 0.015,
                     0.025,
                     Math.cos(angle) * 0.015
                  );
               i++;
            }
         }
      }
   }
}
