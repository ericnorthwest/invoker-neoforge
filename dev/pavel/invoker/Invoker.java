package dev.pavel.invoker;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod("invoker")
public final class Invoker {
   public static final String ID = "invoker";
   public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "invoker");
   public static final RegistryObject<Item> SCYTHE = ITEMS.register("scythe_of_vyse", () -> new InvokerItems(false));
   public static final RegistryObject<Item> REFRESHER = ITEMS.register("refresher_orb", () -> new InvokerItems(true));
   public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, "invoker");
   public static final RegistryObject<MobEffect> HEX = EFFECTS.register(
      "hex",
      () -> (new MobEffect(MobEffectCategory.HARMFUL, 11656289) {})
         .m_19472_(Attributes.f_22279_, "a2feabc8-2afd-4eed-a9a7-d977533b9a20", -0.8, Operation.MULTIPLY_TOTAL)
   );
   public static final RegistryObject<Item> ESSENCE = ITEMS.register("essence", () -> new Item(new Properties().m_41487_(1).m_41497_(Rarity.EPIC)) {
      public InteractionResultHolder<ItemStack> m_7203_(Level level, Player player, InteractionHand hand) {
         if (player instanceof ServerPlayer p) {
            InvokerLogic.toggle(p);
         }

         return InteractionResultHolder.m_19092_(player.m_21120_(hand), level.f_46443_);
      }
   });
   public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "invoker");
   public static final RegistryObject<EntityType<ArcaneVisual>> VISUAL = ENTITIES.register(
      "arcane_visual",
      () -> Builder.m_20704_(ArcaneVisual::new, MobCategory.MISC).m_20699_(0.1F, 0.1F).m_20702_(8).m_20717_(1).m_20712_("invoker:arcane_visual")
   );

   public static ResourceLocation id(String path) {
      return new ResourceLocation("invoker", path);
   }

   public Invoker() {
      IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
      ITEMS.register(bus);
      EFFECTS.register(bus);
      InvokerSounds.REGISTER.register(bus);
      ENTITIES.register(bus);
      bus.addListener(this::creative);
      InvokerNetwork.register();
      ModLoadingContext.get().registerConfig(Type.COMMON, InvokerConfig.SPEC);
   }

   private void creative(BuildCreativeModeTabContentsEvent e) {
      if (e.getTabKey() == CreativeModeTabs.f_256869_) {
         e.accept(ESSENCE);
         e.accept(SCYTHE);
         e.accept(REFRESHER);
      }
   }
}
