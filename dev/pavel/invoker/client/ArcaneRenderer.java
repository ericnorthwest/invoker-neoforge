package dev.pavel.invoker.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.pavel.invoker.ArcaneVisual;
import dev.pavel.invoker.CombatRules;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

public final class ArcaneRenderer extends EntityRenderer<ArcaneVisual> {
   public static final ResourceLocation WHITE = new ResourceLocation("minecraft", "textures/block/white_concrete.png");
   private static final ModelPart CUBE = cube();

   public ArcaneRenderer(Context context) {
      super(context);
      this.f_114477_ = 0.0F;
   }

   private static ModelPart cube() {
      MeshDefinition mesh = new MeshDefinition();
      mesh.m_171576_().m_171599_("cube", CubeListBuilder.m_171558_().m_171514_(0, 0).m_171481_(-8.0F, -8.0F, -8.0F, 16.0F, 16.0F, 16.0F), PartPose.f_171404_);
      return LayerDefinition.m_171565_(mesh, 64, 64).m_171564_();
   }

   public static void box(
      PoseStack pose, MultiBufferSource buffers, float x, float y, float z, float sx, float sy, float sz, float r, float g, float b, float alpha, float spin
   ) {
      pose.m_85836_();
      pose.m_252880_(x, y, z);
      pose.m_252781_(Axis.f_252436_.m_252961_(spin));
      pose.m_85841_(sx, sy, sz);
      CUBE.m_104306_(pose, buffers.m_6299_(RenderType.m_110473_(WHITE)), 15728880, OverlayTexture.f_118083_, r, g, b, alpha);
      pose.m_85849_();
   }

   public static void ring(
      PoseStack pose, MultiBufferSource buffers, float radius, float y, float size, int count, float phase, float r, float g, float b, float alpha
   ) {
      for (int i = 0; i < count; i++) {
         float a = phase + i * (float) Math.PI * 2.0F / count;
         box(pose, buffers, (float)Math.cos(a) * radius, y, (float)Math.sin(a) * radius, size, size * 0.55F, size, r, g, b, alpha, a);
      }
   }

   private static void vertex(VertexConsumer v, PoseStack p, float x, float y, float z, float r, float g, float b, float a) {
      v.m_252986_(p.m_85850_().m_252922_(), x, y, z).m_85950_(r, g, b, a).m_5752_();
   }

   private static void sphere(PoseStack p, MultiBufferSource buffers, float radius, float r, float g, float b, float alpha) {
      VertexConsumer v = buffers.m_6299_(RenderType.m_110502_());

      for (int row = 0; row < 8; row++) {
         for (int col = 0; col < 16; col++) {
            for (int k = 0; k < 4; k++) {
               float lat = (float)((-Math.PI / 2) + (row + (k >= 2 ? 1 : 0)) * Math.PI / 8.0);
               float lon = (float)((col + (k != 1 && k != 2 ? 0 : 1)) * Math.PI * 2.0 / 16.0);
               vertex(
                  v,
                  p,
                  (float)Math.cos(lat) * (float)Math.cos(lon) * radius,
                  (float)Math.sin(lat) * radius,
                  (float)Math.cos(lat) * (float)Math.sin(lon) * radius,
                  r,
                  g,
                  b,
                  alpha
               );
            }
         }
      }
   }

   private static void crescent(PoseStack p, MultiBufferSource buffers, float width) {
      VertexConsumer v = buffers.m_6299_(RenderType.m_110473_(WHITE));

      for (int layer = 0; layer < 3; layer++) {
         for (int i = 0; i < 24; i++) {
            for (int face = 0; face < 2; face++) {
               for (int vertex = 0; vertex < 4; vertex++) {
                  int k = face == 0 ? vertex : 3 - vertex;
                  float a = -1.3F + (i + (k != 1 && k != 2 ? 0 : 1)) * 2.6F / 24.0F;
                  float halfHeight = 0.5F * (0.55F + 0.4F * (float)Math.cos(a)) * (layer == 0 ? 1.0F : (layer == 1 ? 0.63F : 0.22F));
                  v.m_252986_(
                        p.m_85850_().m_252922_(),
                        (float)Math.sin(a) * width,
                        (k < 2 ? 1 : -1) * halfHeight,
                        (float)Math.cos(a) * width - width + layer * 0.045F
                     )
                     .m_85950_(layer == 2 ? 1.0F : 0.92F, layer == 2 ? 1.0F : (layer == 1 ? 0.95F : 0.9F), 1.0F, layer == 0 ? 0.6F : 0.95F)
                     .m_7421_(k != 1 && k != 2 ? 0.0F : 1.0F, k < 2 ? 0.0F : 1.0F)
                     .m_86008_(OverlayTexture.f_118083_)
                     .m_85969_(15728880)
                     .m_252939_(p.m_85850_().m_252943_(), 0.0F, 0.0F, face == 0 ? 1.0F : -1.0F)
                     .m_5752_();
               }
            }
         }
      }
   }

   private static void scorch(PoseStack p, MultiBufferSource buffers, float alpha) {
      VertexConsumer v = buffers.m_6299_(RenderType.m_110473_(new ResourceLocation("invoker", "textures/gui/scorch.png")));

      for (int k = 0; k < 4; k++) {
         float x = k < 2 ? -1.5F : 1.5F;
         float z = k != 0 && k != 3 ? 1.5F : -1.5F;
         v.m_252986_(p.m_85850_().m_252922_(), x, 0.025F, z)
            .m_85950_(1.0F, 1.0F, 1.0F, alpha)
            .m_7421_(k < 2 ? 0.0F : 1.0F, k != 0 && k != 3 ? 1.0F : 0.0F)
            .m_86008_(OverlayTexture.f_118083_)
            .m_85969_(15728880)
            .m_252939_(p.m_85850_().m_252943_(), 0.0F, 1.0F, 0.0F)
            .m_5752_();
      }
   }

   private static void shockRing(PoseStack p, MultiBufferSource buffers, float radius) {
      VertexConsumer v = buffers.m_6299_(RenderType.m_110502_());

      for (int layer = 0; layer < 3; layer++) {
         for (int i = 0; i < 64; i++) {
            for (int k = 0; k < 4; k++) {
               double angle = CombatRules.blastAngle(i + (k != 1 && k != 2 ? 0 : 1), 64);
               float rad = Math.max(0.0F, radius - layer * 0.3F - (k >= 2 ? 0.18F : 0.0F));
               vertex(
                  v,
                  p,
                  (float)Math.cos(angle) * rad,
                  k < 2 ? 0.2F : -0.2F,
                  (float)Math.sin(angle) * rad,
                  layer == 0 ? 1.0F : 0.6F,
                  layer == 0 ? 0.86F : 0.3F,
                  1.0F,
                  layer == 0 ? 0.88F : 0.45F
               );
            }
         }
      }
   }

   public void render(ArcaneVisual entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      float time = entity.visualAge(partial);
      pose.m_85836_();
      switch (entity.kind()) {
         case 0:
            for (int layer = 0; layer < 9; layer++) {
               ring(pose, buffers, 0.25F + layer * 0.16F, layer * 0.645F, 0.23F + layer * 0.025F, 9, time * 0.3F - layer * 0.6F, 0.5F, 0.35F, 1.0F, 0.65F);
            }

            for (int i = 0; i < 18; i++) {
               float a = time * 0.34F - i * 0.7F;
               float y = i * 0.28F;
               box(
                  pose,
                  buffers,
                  (float)Math.cos(a) * (0.3F + y * 0.23F),
                  y,
                  (float)Math.sin(a) * (0.3F + y * 0.23F),
                  0.12F,
                  0.07F,
                  0.35F,
                  0.8F,
                  0.85F,
                  1.0F,
                  0.65F,
                  -a
               );
            }
            break;
         case 1:
            pose.m_252781_(Axis.f_252529_.m_252961_(time * 0.11F));
            pose.m_252781_(Axis.f_252403_.m_252961_(time * 0.07F));
            sphere(pose, buffers, 1.15F, 0.85F, 0.12F, 0.025F, 0.95F);
            sphere(pose, buffers, 1.3F, 1.0F, 0.32F, 0.02F, 0.22F);

            for (int i = 0; i < 14; i++) {
               double a = i * Math.PI / 7.0;
               box(
                  pose,
                  buffers,
                  (float)Math.cos(a) * 0.85F,
                  (i % 3 - 1) * 0.6F,
                  (float)Math.sin(a) * 0.85F,
                  0.45F,
                  0.55F,
                  0.45F,
                  1.0F,
                  0.65F,
                  0.035F,
                  0.95F,
                  time * 0.08F + i
               );
            }

            for (int i = 0; i < 12; i++) {
               float a = i * (float) Math.PI / 6.0F;
               box(
                  pose,
                  buffers,
                  (float)Math.cos(a) * 1.03F,
                  (i % 3 - 1) * 0.52F,
                  (float)Math.sin(a) * 1.03F,
                  0.34F,
                  0.27F,
                  0.3F,
                  0.15F,
                  0.055F,
                  0.035F,
                  0.98F,
                  i
               );
            }
            break;
         case 2:
            float size = 0.3F + Math.min(1.0F, time / 58.0F) * 1.2F;
            box(pose, buffers, 0.0F, 0.0F, 0.0F, size, size, size, 0.6F, 0.1F, 1.0F, 0.6F, time * 0.12F);
            ring(pose, buffers, size + 0.3F, 0.0F, 0.16F, 18, -time * 0.15F, 0.85F, 0.45F, 1.0F, 0.85F);
            sphere(pose, buffers, size, 0.6F, 0.1F, 1.0F, 0.3F);

            for (int bolt = 0; bolt < 12; bolt++) {
               pose.m_85836_();
               pose.m_252781_(Axis.f_252436_.m_252961_(bolt * (float) Math.PI / 6.0F + time * 0.04F));

               for (int k = 0; k < 5; k++) {
                  float x = size + k * 0.45F;
                  float yy = (float)Math.sin(k * 4 + bolt + Math.floor(time / 2.0F)) * 0.5F;
                  box(pose, buffers, x, yy, 0.0F, 0.5F, 0.035F, 0.035F, 0.85F, 0.65F, 1.0F, 0.9F, 0.0F);
               }

               pose.m_85849_();
            }
            break;
         case 3:
            ring(pose, buffers, 2.1F, 0.03F, 0.18F, 32, time * 0.025F, 1.0F, 0.75F, 0.18F, 0.9F);
            ring(pose, buffers, 1.3F, 0.06F, 0.09F, 16, -time * 0.04F, 1.0F, 0.45F, 0.08F, 0.65F);
            if (time < 34.0F) {
               float rise = time / 34.0F;
               ring(pose, buffers, 2.1F * (1.0F - rise), 0.08F, 0.07F, 12, time * 0.09F, 1.0F, 0.95F, 0.55F, 0.8F);
            }

            if (time >= 34.0F) {
               scorch(pose, buffers, Math.max(0.0F, 1.0F - (time - 34.0F) / 26.0F));
            }

            if (time > 30.0F && time < 44.0F) {
               box(pose, buffers, 0.0F, 9.0F, 0.0F, 1.2F, 18.0F, 1.2F, 1.0F, 0.9F, 0.45F, 0.65F, 0.0F);
            }

            if (time >= 34.0F && time < 43.0F) {
               box(pose, buffers, 0.0F, 9.0F, 0.0F, 0.3F, 18.0F, 0.3F, 1.0F, 1.0F, 0.93F, 0.95F, 0.0F);
               ring(pose, buffers, (time - 34.0F) * 0.4F, 0.12F, 0.14F, 16, 0.0F, 1.0F, 0.63F, 0.1F, Math.max(0.0F, 1.0F - (time - 34.0F) / 9.0F));
            }
            break;
         case 4:
            pose.m_252781_(Axis.f_252436_.m_252977_(-entity.m_146908_()));

            for (int i = -15; i <= 15; i++) {
               float size = 0.6F + (float)Math.sin(i * 3.2F) * 0.2F;
               box(pose, buffers, i * 0.5F, size, 0.0F, 0.36F, size * 2.0F, 0.45F, 0.4F, 0.78F, 1.0F, 0.7F, i * 0.1F);
            }

            for (int i = -10; i <= 10; i++) {
               box(pose, buffers, i * 0.72F, 0.3F, 0.23F, 0.15F, 0.6F, 0.16F, 0.82F, 0.94F, 1.0F, 0.85F, i * 0.5F);
            }
            break;
         case 5:
            pose.m_252781_(Axis.f_252436_.m_252977_(-entity.m_146908_()));
            crescent(pose, buffers, 2.1F + Math.min(1.0F, time * 0.025F));
         case 6:
         case 8:
         default:
            break;
         case 7:
            sphere(pose, buffers, 0.22F, 0.9F, 0.4F, 1.0F, 0.8F);
            pose.m_252781_(Axis.f_252403_.m_252961_(0.6F));
            ring(pose, buffers, 0.45F, 0.0F, 0.08F, 16, time * 0.17F, 0.9F, 0.5F, 1.0F, 0.9F);
            break;
         case 9:
            shockRing(pose, buffers, time * 0.55F);
            break;
         case 10:
            pose.m_252781_(Axis.f_252436_.m_252977_(-entity.m_146908_()));
            pose.m_252781_(Axis.f_252529_.m_252977_(entity.m_146909_()));
            box(pose, buffers, 0.0F, 0.0F, 0.0F, 0.18F, 0.18F, 0.24F, 1.0F, 0.95F, 1.0F, 1.0F, 0.0F);
            box(pose, buffers, 0.0F, 0.0F, -0.25F, 0.12F, 0.12F, 0.5F, 0.7F, 0.3F, 1.0F, 0.8F, 0.0F);
            box(pose, buffers, 0.0F, 0.0F, -0.6F, 0.06F, 0.06F, 0.35F, 0.5F, 0.8F, 1.0F, 0.6F, 0.0F);
      }

      pose.m_85849_();
      super.m_7392_(entity, yaw, partial, pose, buffers, light);
   }

   public ResourceLocation getTextureLocation(ArcaneVisual entity) {
      return WHITE;
   }

   public boolean shouldRender(ArcaneVisual e, Frustum f, double x, double y, double z) {
      return e.m_20275_(x, y, z) < 16384.0 && f.m_113029_(e.m_20191_().m_82400_(e.kind() == 10 ? 2.0 : 20.0));
   }
}
