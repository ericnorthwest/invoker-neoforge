package dev.pavel.invoker.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.pavel.invoker.Invoker;
import dev.pavel.invoker.InvokerNetwork;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

public final class InvokerModel {
   private static final float[][] COLORS = new float[][]{
      {0.28F, 0.075F, 0.42F}, {0.95F, 0.68F, 0.23F}, {0.88F, 0.73F, 0.62F}, {0.92F, 0.91F, 0.86F}, {0.1F, 0.055F, 0.15F}, {0.54F, 0.8F, 1.0F}
   };
   private final List<ModelPart> roots = new ArrayList<>();

   public InvokerModel() {
      for (int i = 0; i < COLORS.length; i++) {
         this.roots.add(build(i));
      }
   }

   private static PartDefinition node(PartDefinition root, String name, float x, float y, float z) {
      return root.m_171599_(name, CubeListBuilder.m_171558_(), PartPose.m_171419_(x, y, z));
   }

   private static void box(PartDefinition p, String name, float x, float y, float z, float w, float h, float d) {
      p.m_171599_(name, CubeListBuilder.m_171558_().m_171514_(0, 0).m_171481_(x, y, z, w, h, d), PartPose.f_171404_);
   }

   private static ModelPart build(int material) {
      MeshDefinition m = new MeshDefinition();
      PartDefinition root = m.m_171576_();
      PartDefinition head = node(root, "head", 0.0F, 0.0F, 0.0F);
      PartDefinition body = node(root, "body", 0.0F, 0.0F, 0.0F);
      PartDefinition right = node(root, "right", -5.0F, 2.0F, 0.0F);
      PartDefinition left = node(root, "left", 5.0F, 2.0F, 0.0F);
      PartDefinition rl = node(root, "rl", -2.0F, 12.0F, 0.0F);
      PartDefinition ll = node(root, "ll", 2.0F, 12.0F, 0.0F);
      PartDefinition cape = node(root, "cape", 0.0F, 1.0F, 3.0F);
      if (material == 0) {
         box(body, "robe", -4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F);
         box(body, "skirt", -4.5F, 10.0F, -2.5F, 9.0F, 8.0F, 5.0F);
         box(right, "sleeve", -3.0F, -2.0F, -2.5F, 5.0F, 9.0F, 5.0F);
         box(left, "sleeve", -2.0F, -2.0F, -2.5F, 5.0F, 9.0F, 5.0F);
         box(body, "collarL", 4.0F, -6.0F, 0.0F, 3.0F, 8.0F, 4.0F);
         box(body, "collarR", -7.0F, -6.0F, 0.0F, 3.0F, 8.0F, 4.0F);
         box(body, "collarBack", -6.0F, -6.0F, 3.0F, 12.0F, 8.0F, 2.0F);
         box(cape, "cloth", -5.0F, 0.0F, 0.0F, 10.0F, 20.0F, 1.0F);
      } else if (material == 1) {
         box(body, "belt", -4.6F, 9.0F, -2.6F, 9.2F, 2.0F, 5.2F);
         box(body, "front", -1.3F, 0.0F, -2.3F, 2.6F, 18.0F, 0.5F);
         box(body, "trimL", 6.7F, -6.0F, -0.2F, 0.6F, 8.0F, 4.5F);
         box(body, "trimR", -7.3F, -6.0F, -0.2F, 0.6F, 8.0F, 4.5F);
         box(body, "trimBack", -7.0F, -6.4F, 3.0F, 14.0F, 0.8F, 2.3F);
         box(right, "cuff", -3.2F, 6.0F, -2.7F, 5.4F, 2.0F, 5.4F);
         box(left, "cuff", -2.2F, 6.0F, -2.7F, 5.4F, 2.0F, 5.4F);
         box(head, "crown", -4.2F, -7.0F, -4.2F, 8.4F, 1.0F, 8.4F);
      } else if (material == 2) {
         box(head, "face", -4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F);
         box(right, "hand", -2.5F, 8.0F, -2.0F, 4.0F, 2.8F, 4.0F);
         box(left, "hand", -1.5F, 8.0F, -2.0F, 4.0F, 2.8F, 4.0F);
      } else if (material == 3) {
         box(head, "hair", -4.4F, -8.7F, -4.0F, 8.8F, 2.0F, 8.5F);
         box(head, "hairBack", -4.3F, -7.0F, 2.8F, 8.6F, 8.0F, 1.6F);
         box(head, "hairL", -4.5F, -7.0F, -2.0F, 1.0F, 5.0F, 6.0F);
         box(head, "hairR", 3.5F, -7.0F, -2.0F, 1.0F, 5.0F, 6.0F);
         box(head, "browL", -3.2F, -5.4F, -4.15F, 2.7F, 0.7F, 0.3F);
         box(head, "browR", 0.5F, -5.4F, -4.15F, 2.7F, 0.7F, 0.3F);
      } else if (material == 4) {
         box(rl, "boot", -2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F);
         box(ll, "boot", -2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F);
         box(head, "mouth", -1.3F, -1.5F, -4.1F, 2.6F, 0.4F, 0.2F);
      } else {
         box(head, "eyeL", -2.8F, -4.5F, -4.2F, 1.8F, 0.7F, 0.3F);
         box(head, "eyeR", 1.0F, -4.5F, -4.2F, 1.8F, 0.7F, 0.3F);
         box(body, "gem", -1.0F, 3.0F, -2.7F, 2.0F, 2.0F, 1.0F);
      }

      return LayerDefinition.m_171565_(m, 64, 64).m_171564_();
   }

   public void render(Player p, InvokerNetwork.Snapshot s, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
      float time = p.f_19797_ + partial;
      float walk = (p.f_19867_ + (p.f_19787_ - p.f_19867_) * partial) * 4.0F;
      float speed = Math.min(1.0F, (float)p.m_20184_().m_165924_() * 5.0F);

      for (int i = 0; i < this.roots.size(); i++) {
         ModelPart root = this.roots.get(i);
         root.m_171331_().forEach(ModelPart::m_233569_);
         root.m_171324_("head").f_104204_ = Mth.m_14177_(Mth.m_14189_(partial, p.f_20886_, p.f_20885_) - Mth.m_14189_(partial, p.f_20884_, p.f_20883_))
            * (float) (Math.PI / 180.0);
         root.m_171324_("head").f_104203_ = p.m_146909_() * (float) (Math.PI / 180.0);
         root.m_171324_("right").f_104203_ = s.castTicks() > 0 ? -1.45F : Mth.m_14089_(walk) * speed * 0.55F;
         root.m_171324_("left").f_104203_ = s.castTicks() > 0 ? -1.25F : -Mth.m_14089_(walk) * speed * 0.55F;
         root.m_171324_("right").f_104205_ = 0.1F;
         root.m_171324_("left").f_104205_ = -0.1F;
         root.m_171324_("rl").f_104203_ = -Mth.m_14089_(walk) * speed * 0.65F;
         root.m_171324_("ll").f_104203_ = Mth.m_14089_(walk) * speed * 0.65F;
         root.m_171324_("cape").f_104203_ = 0.12F + speed * 0.25F + Mth.m_14031_(time * 0.08F) * 0.035F;
         float[] c = COLORS[i];
         root.m_104306_(
            pose, buffers.m_6299_(RenderType.m_110458_(ArcaneRenderer.WHITE)), i == 5 ? 15728880 : light, OverlayTexture.f_118083_, c[0], c[1], c[2], 1.0F
         );
      }

      for (boolean left : new boolean[]{false, true}) {
         ItemStack stack = left ? p.m_21206_() : p.m_21205_();
         if (!stack.m_41619_() && !stack.m_150930_((Item)Invoker.SCYTHE.get()) && !stack.m_150930_((Item)Invoker.REFRESHER.get())) {
            pose.m_85836_();
            this.roots.get(0).m_171324_(left ? "left" : "right").m_104299_(pose);
            pose.m_85837_(0.0, 0.65, 0.0);
            pose.m_252781_(Axis.f_252529_.m_252977_(-90.0F));
            pose.m_252781_(Axis.f_252436_.m_252977_(180.0F));
            Minecraft.m_91087_()
               .m_91290_()
               .m_234586_()
               .m_269530_(p, stack, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, pose, buffers, light);
            pose.m_85849_();
         }
      }
   }

   public void hand(PoseStack pose, MultiBufferSource buffers, boolean left, float swing) {
      pose.m_85836_();
      pose.m_85837_(left ? -0.5 : 0.5, -0.5 - Mth.m_14031_(swing * (float) Math.PI) * 0.12, -0.8);
      pose.m_252781_(Axis.f_252529_.m_252977_(-20.0F));
      ArcaneRenderer.box(pose, buffers, 0.0F, 0.0F, 0.0F, 0.22F, 0.42F, 0.23F, 0.3F, 0.075F, 0.43F, 1.0F, 0.0F);
      ArcaneRenderer.box(pose, buffers, 0.0F, 0.2F, 0.0F, 0.23F, 0.06F, 0.24F, 0.95F, 0.68F, 0.23F, 1.0F, 0.0F);
      ArcaneRenderer.box(pose, buffers, 0.0F, 0.27F, 0.0F, 0.17F, 0.12F, 0.18F, 0.88F, 0.73F, 0.62F, 1.0F, 0.0F);
      pose.m_85849_();
   }
}
