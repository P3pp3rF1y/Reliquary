package reliquary.init;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.dispenser.DispenseBehaviorIds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.ItemCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import reliquary.Reliquary;
import reliquary.common.gui.AlkahestTomeMenu;
import reliquary.common.gui.MobCharmBeltMenu;
import reliquary.crafting.*;
import reliquary.crafting.conditions.*;
import reliquary.data.ChestLootEnabledCondition;
import reliquary.data.EntityLootEnabledCondition;
import reliquary.data.ReliquaryLootModifierProvider;
import reliquary.entity.shot.*;
import reliquary.item.*;
import reliquary.item.PotionItem;
import reliquary.item.TippedArrowItem;
import reliquary.item.util.HarvestRodCache;
import reliquary.item.util.fluid.FluidHandlerEmperorChalice;
import reliquary.item.util.fluid.FluidHandlerHeroMedallion;
import reliquary.item.util.fluid.FluidHandlerInfernalChalice;
import reliquary.reference.Colors;
import reliquary.reference.Config;
import reliquary.util.RegistryHelper;

import java.util.function.Supplier;

public class ModItems {
	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Reliquary.MOD_ID);
	public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Reliquary.MOD_ID);
	private static final DeferredRegister<MenuType<?>> MENU_TYPES = DeferredRegister.create(BuiltInRegistries.MENU, Reliquary.MOD_ID);
	private static final DeferredRegister<net.minecraft.world.item.crafting.RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(BuiltInRegistries.RECIPE_TYPE,
			Reliquary.MOD_ID);
	private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITION_CODECS = DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS,
			Reliquary.MOD_ID);
	private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER,
			Reliquary.MOD_ID);
	public static final DeferredRegister<MapCodec<? extends LootItemCondition>> LOOT_CONDITION_TYPES = DeferredRegister.create(Registries.LOOT_CONDITION_TYPE,
			Reliquary.MOD_ID);
	public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIERS = DeferredRegister
			.create(NeoForgeRegistries.GLOBAL_LOOT_MODIFIER_SERIALIZERS, Reliquary.MOD_ID);
	public static final DeferredHolder<Item, AlkahestryTomeItem> ALKAHESTRY_TOME = ITEMS.registerItem("alkahestry_tome", AlkahestryTomeItem::new);
	public static final Supplier<MercyCrossItem> MERCY_CROSS = ITEMS.registerItem("mercy_cross", MercyCrossItem::new);
	public static final Supplier<AngelheartVialItem> ANGELHEART_VIAL = ITEMS.registerItem("angelheart_vial", AngelheartVialItem::new);
	public static final Supplier<AngelicFeatherItem> ANGELIC_FEATHER = ITEMS.registerItem("angelic_feather", AngelicFeatherItem::new);
	public static final Supplier<AphroditePotionItem> APHRODITE_POTION = ITEMS.registerItem("aphrodite_potion", AphroditePotionItem::new);
	public static final Supplier<PotionEssenceItem> POTION_ESSENCE = ITEMS.registerItem("potion_essence", PotionEssenceItem::new);
	public static final Supplier<DestructionCatalystItem> DESTRUCTION_CATALYST = ITEMS.registerItem("destruction_catalyst", DestructionCatalystItem::new);
	public static final Supplier<EmperorChaliceItem> EMPEROR_CHALICE = ITEMS.registerItem("emperor_chalice", EmperorChaliceItem::new);
	public static final Supplier<EnderStaffItem> ENDER_STAFF = ITEMS.registerItem("ender_staff", EnderStaffItem::new);
	public static final Supplier<FertilePotionItem> FERTILE_POTION = ITEMS.registerItem("fertile_potion", FertilePotionItem::new);
	public static final Supplier<FortuneCoinItem> FORTUNE_COIN = ITEMS.registerItem("fortune_coin", FortuneCoinItem::new);
	public static final Supplier<GlacialStaffItem> GLACIAL_STAFF = ITEMS.registerItem("glacial_staff", GlacialStaffItem::new);
	public static final Supplier<GlowingWaterItem> GLOWING_WATER = ITEMS.registerItem("glowing_water", GlowingWaterItem::new);
	public static final Supplier<HolyHandGrenadeItem> HOLY_HAND_GRENADE = ITEMS.registerItem("holy_hand_grenade", HolyHandGrenadeItem::new);
	public static final Supplier<HandgunItem> HANDGUN = ITEMS.registerItem("handgun", HandgunItem::new);
	public static final Supplier<ItemBase> GRIP_ASSEMBLY = ITEMS.registerItem("grip_assembly",
			properties -> new ItemBase(properties.stacksTo(4), Config.COMMON.disable.disableHandgun));
	public static final Supplier<ItemBase> BARREL_ASSEMBLY = ITEMS.registerItem("barrel_assembly",
			properties -> new ItemBase(properties.stacksTo(4), Config.COMMON.disable.disableHandgun));
	public static final Supplier<ItemBase> HAMMER_ASSEMBLY = ITEMS.registerItem("hammer_assembly",
			properties -> new ItemBase(properties.stacksTo(4), Config.COMMON.disable.disableHandgun));
	public static final Supplier<HarvestRodItem> HARVEST_ROD = ITEMS.registerItem("harvest_rod", HarvestRodItem::new);
	public static final Supplier<MobCharmFragmentItem> MOB_CHARM_FRAGMENT = ITEMS.registerItem("mob_charm_fragment", MobCharmFragmentItem::new);
	public static final Supplier<HeroMedallionItem> HERO_MEDALLION = ITEMS.registerItem("hero_medallion", HeroMedallionItem::new);
	public static final Supplier<IceMagusRodItem> ICE_MAGUS_ROD = ITEMS.registerItem("ice_magus_rod", IceMagusRodItem::new);
	public static final Supplier<InfernalChaliceItem> INFERNAL_CHALICE = ITEMS.registerItem("infernal_chalice", InfernalChaliceItem::new);
	public static final Supplier<InfernalClawsItem> INFERNAL_CLAWS = ITEMS.registerItem("infernal_claws", InfernalClawsItem::new);
	public static final Supplier<InfernalTearItem> INFERNAL_TEAR = ITEMS.registerItem("infernal_tear", InfernalTearItem::new);
	public static final Supplier<KrakenShellItem> KRAKEN_SHELL = ITEMS.registerItem("kraken_shell", KrakenShellItem::new);
	public static final Supplier<MidasTouchstoneItem> MIDAS_TOUCHSTONE = ITEMS.registerItem("midas_touchstone", MidasTouchstoneItem::new);
	public static final Supplier<PhoenixDownItem> PHOENIX_DOWN = ITEMS.registerItem("phoenix_down", PhoenixDownItem::new);
	public static final Supplier<PyromancerStaffItem> PYROMANCER_STAFF = ITEMS.registerItem("pyromancer_staff", PyromancerStaffItem::new);
	public static final Supplier<RendingGaleItem> RENDING_GALE = ITEMS.registerItem("rending_gale", RendingGaleItem::new);
	public static final Supplier<RodOfLyssaItem> ROD_OF_LYSSA = ITEMS.registerItem("rod_of_lyssa", RodOfLyssaItem::new);
	public static final Supplier<SojournerStaffItem> SOJOURNER_STAFF = ITEMS.registerItem("sojourner_staff", SojournerStaffItem::new);
	public static final Supplier<TippedArrowItem> TIPPED_ARROW = ITEMS.registerItem("tipped_arrow", TippedArrowItem::new);
	public static final Supplier<VoidTearItem> VOID_TEAR = ITEMS.registerItem("void_tear", VoidTearItem::new);
	public static final Supplier<WitchHatItem> WITCH_HAT = ITEMS.registerItem("witch_hat", WitchHatItem::new);
	public static final Supplier<WitherlessRoseItem> WITHERLESS_ROSE = ITEMS.registerItem("witherless_rose", WitherlessRoseItem::new);
	public static final Supplier<ItemBase> EMPTY_POTION_VIAL = ITEMS.registerItem("empty_potion_vial",
			properties -> new ItemBase(Config.COMMON.disable.disablePotions, properties));
	public static final Supplier<PotionItemBase> POTION = ITEMS.registerItem("potion", PotionItem::new);
	public static final Supplier<PotionItemBase> SPLASH_POTION = ITEMS.registerItem("splash_potion", ThrownPotionItem::new);
	public static final Supplier<PotionItemBase> LINGERING_POTION = ITEMS.registerItem("lingering_potion", ThrownPotionItem::new);
	public static final DeferredHolder<Item, MobCharmBeltItem> MOB_CHARM_BELT = ITEMS.registerItem("mob_charm_belt", MobCharmBeltItem::new);
	public static final Supplier<MobCharmItem> MOB_CHARM = ITEMS.registerItem("mob_charm", MobCharmItem::new);
	public static final Supplier<MagazineItem> EMPTY_MAGAZINE = ITEMS.registerItem("magazines/empty_magazine",
			properties -> new MagazineItem(false, Integer.parseInt(Colors.DARKEST, 16), properties));
	public static final Supplier<MagazineItem> NEUTRAL_MAGAZINE = ITEMS.registerItem("magazines/neutral_magazine",
			properties -> new MagazineItem(true, Integer.parseInt(Colors.NEUTRAL_SHOT_COLOR, 16), properties));
	public static final Supplier<MagazineItem> EXORCISM_MAGAZINE = ITEMS.registerItem("magazines/exorcism_magazine",
			properties -> new MagazineItem(false, Integer.parseInt(Colors.EXORCISM_SHOT_COLOR, 16), properties));
	public static final Supplier<MagazineItem> BLAZE_MAGAZINE = ITEMS.registerItem("magazines/blaze_magazine",
			properties -> new MagazineItem(false, Integer.parseInt(Colors.BLAZE_SHOT_COLOR, 16), properties));
	public static final Supplier<MagazineItem> ENDER_MAGAZINE = ITEMS.registerItem("magazines/ender_magazine",
			properties -> new MagazineItem(false, Integer.parseInt(Colors.ENDER_SHOT_COLOR, 16), properties));
	public static final Supplier<MagazineItem> CONCUSSIVE_MAGAZINE = ITEMS.registerItem("magazines/concussive_magazine",
			properties -> new MagazineItem(false, Integer.parseInt(Colors.CONCUSSIVE_SHOT_COLOR, 16), properties));
	public static final Supplier<MagazineItem> BUSTER_MAGAZINE = ITEMS.registerItem("magazines/buster_magazine",
			properties -> new MagazineItem(false, Integer.parseInt(Colors.BUSTER_SHOT_COLOR, 16), properties));
	public static final Supplier<MagazineItem> SEEKER_MAGAZINE = ITEMS.registerItem("magazines/seeker_magazine",
			properties -> new MagazineItem(false, Integer.parseInt(Colors.SEEKER_SHOT_COLOR, 16), properties));
	public static final Supplier<MagazineItem> SAND_MAGAZINE = ITEMS.registerItem("magazines/sand_magazine",
			properties -> new MagazineItem(false, Integer.parseInt(Colors.SAND_SHOT_COLOR, 16), properties));
	public static final Supplier<MagazineItem> STORM_MAGAZINE = ITEMS.registerItem("magazines/storm_magazine",
			properties -> new MagazineItem(false, Integer.parseInt(Colors.STORM_SHOT_COLOR, 16), properties));
	public static final Supplier<BulletItem> EMPTY_BULLET = ITEMS.registerItem("bullets/empty_bullet",
			properties -> new BulletItem(false, false, Integer.parseInt(Colors.DARKEST, 16), properties));
	public static final Supplier<BulletItem> NEUTRAL_BULLET = ITEMS.registerItem("bullets/neutral_bullet",
			properties -> new BulletItem(false, true, Integer.parseInt(Colors.NEUTRAL_SHOT_COLOR, 16), properties));
	public static final Supplier<BulletItem> EXORCISM_BULLET = ITEMS.registerItem("bullets/exorcism_bullet",
			properties -> new BulletItem(true, false, Integer.parseInt(Colors.EXORCISM_SHOT_COLOR, 16), properties));
	public static final Supplier<BulletItem> BLAZE_BULLET = ITEMS.registerItem("bullets/blaze_bullet",
			properties -> new BulletItem(true, false, Integer.parseInt(Colors.BLAZE_SHOT_COLOR, 16), properties));
	public static final Supplier<BulletItem> ENDER_BULLET = ITEMS.registerItem("bullets/ender_bullet",
			properties -> new BulletItem(true, false, Integer.parseInt(Colors.ENDER_SHOT_COLOR, 16), properties));
	public static final Supplier<BulletItem> CONCUSSIVE_BULLET = ITEMS.registerItem("bullets/concussive_bullet",
			properties -> new BulletItem(true, false, Integer.parseInt(Colors.CONCUSSIVE_SHOT_COLOR, 16), properties));
	public static final Supplier<BulletItem> BUSTER_BULLET = ITEMS.registerItem("bullets/buster_bullet",
			properties -> new BulletItem(true, false, Integer.parseInt(Colors.BUSTER_SHOT_COLOR, 16), properties));
	public static final Supplier<BulletItem> SEEKER_BULLET = ITEMS.registerItem("bullets/seeker_bullet",
			properties -> new BulletItem(true, false, Integer.parseInt(Colors.SEEKER_SHOT_COLOR, 16), properties));
	public static final Supplier<BulletItem> SAND_BULLET = ITEMS.registerItem("bullets/sand_bullet",
			properties -> new BulletItem(true, false, Integer.parseInt(Colors.SAND_SHOT_COLOR, 16), properties));
	public static final Supplier<BulletItem> STORM_BULLET = ITEMS.registerItem("bullets/storm_bullet",
			properties -> new BulletItem(true, false, Integer.parseInt(Colors.STORM_SHOT_COLOR, 16), properties));
	public static final Supplier<ItemBase> ZOMBIE_HEART = ITEMS.registerItem("zombie_heart", MobDropItem::new);
	public static final Supplier<ItemBase> SQUID_BEAK = ITEMS.registerItem("squid_beak", MobDropItem::new);
	public static final Supplier<ItemBase> RIB_BONE = ITEMS.registerItem("rib_bone", MobDropItem::new);
	public static final Supplier<ItemBase> CATALYZING_GLAND = ITEMS.registerItem("catalyzing_gland", MobDropItem::new);
	public static final Supplier<ItemBase> CHELICERAE = ITEMS.registerItem("chelicerae", MobDropItem::new);
	public static final Supplier<ItemBase> SLIME_PEARL = ITEMS.registerItem("slime_pearl", MobDropItem::new);
	public static final Supplier<ItemBase> KRAKEN_SHELL_FRAGMENT = ITEMS.registerItem("kraken_shell_fragment", ItemBase::new);
	public static final Supplier<ItemBase> BAT_WING = ITEMS.registerItem("bat_wing", MobDropItem::new);
	public static final Supplier<ItemBase> WITHERED_RIB = ITEMS.registerItem("withered_rib", MobDropItem::new);
	public static final Supplier<ItemBase> MOLTEN_CORE = ITEMS.registerItem("molten_core", MobDropItem::new);
	public static final Supplier<ItemBase> EYE_OF_THE_STORM = ITEMS.registerItem("eye_of_the_storm", MobDropItem::new);
	public static final Supplier<ItemBase> FERTILE_ESSENCE = ITEMS.registerItem("fertile_essence", ItemBase::new);
	public static final Supplier<ItemBase> FROZEN_CORE = ITEMS.registerItem("frozen_core", MobDropItem::new);
	public static final Supplier<ItemBase> NEBULOUS_HEART = ITEMS.registerItem("nebulous_heart", MobDropItem::new);
	public static final Supplier<ItemBase> INFERNAL_CLAW = ITEMS.registerItem("infernal_claw", ItemBase::new);
	public static final Supplier<ItemBase> GUARDIAN_SPIKE = ITEMS.registerItem("guardian_spike", MobDropItem::new);
	public static final Supplier<ItemBase> CRIMSON_CLOTH = ITEMS.registerItem("crimson_cloth", ItemBase::new);
	public static final Supplier<LanternOfParanoiaItem> LANTERN_OF_PARANOIA = ITEMS.registerItem("lantern_of_paranoia", LanternOfParanoiaItem::new);
	public static final Supplier<MagicbaneItem> MAGICBANE = ITEMS.registerItem("magicbane", MagicbaneItem::new);
	public static final Supplier<SalamanderEyeItem> SALAMANDER_EYE = ITEMS.registerItem("salamander_eye", SalamanderEyeItem::new);
	public static final Supplier<SerpentStaffItem> SERPENT_STAFF = ITEMS.registerItem("serpent_staff", SerpentStaffItem::new);
	public static final Supplier<ShearsOfWinterItem> SHEARS_OF_WINTER = ITEMS.registerItem("shears_of_winter", ShearsOfWinterItem::new);
	public static final Supplier<TwilightCloakItem> TWILIGHT_CLOAK = ITEMS.registerItem("twilight_cloak", TwilightCloakItem::new);
	public static final Supplier<ItemBase> GLOWING_BREAD = ITEMS.registerItem("glowing_bread", properties -> new ItemBase(properties.rarity(Rarity.RARE)
			.food(new FoodProperties.Builder().nutrition(20).saturationModifier(1F).build(), Consumables.defaultFood().consumeSeconds(0.8F).build())));
	public static final Supplier<Item> XP_BUCKET = ITEMS.registerItem("xp_bucket",
			properties -> new BucketItem(ModFluids.XP_STILL.get(), properties.stacksTo(1)));

	public static final DeferredHolder<MenuType<?>, MenuType<AlkahestTomeMenu>> ALKAHESTRY_TOME_MENU_TYPE = MENU_TYPES.register("alkahestry_tome",
			() -> IMenuTypeExtension.create((windowId, inv, data) -> AlkahestTomeMenu.fromBuffer(windowId)));

	public static final DeferredHolder<MenuType<?>, MenuType<MobCharmBeltMenu>> MOB_CHAR_BELT_MENU_TYPE = MENU_TYPES.register("mob_char_belt",
			() -> IMenuTypeExtension.create(MobCharmBeltMenu::fromBuffer));

	public static final Supplier<MapCodec<AlkahestryEnabledCondition>> ALKAHESTRY_ENABLED_CONDITION = CONDITION_CODECS.register("alkahestry_enabled",
			() -> AlkahestryEnabledCondition.CODEC);
	public static final Supplier<MapCodec<MobDropsCraftableCondition>> MOB_DROPS_CRAFTABLE_CONDITION = CONDITION_CODECS.register("mob_drops_craftable",
			() -> MobDropsCraftableCondition.CODEC);
	public static final Supplier<MapCodec<HandgunEnabledCondition>> HANDGUN_ENABLED_CONDITION = CONDITION_CODECS.register("handgun_enabled",
			() -> HandgunEnabledCondition.CODEC);
	public static final Supplier<MapCodec<PotionsEnabledCondition>> POTIONS_ENABLED_CONDITION = CONDITION_CODECS.register("potions_enabled",
			() -> PotionsEnabledCondition.CODEC);
	public static final Supplier<MapCodec<PassivePedestalEnabledCondition>> PASSIVE_PEDESTAL_ENABLED_CONDITION = CONDITION_CODECS
			.register("passive_pedestal_enabled", () -> PassivePedestalEnabledCondition.CODEC);
	public static final Supplier<MapCodec<PedestalEnabledCondition>> PEDESTAL_ENABLED_CONDITION = CONDITION_CODECS.register("pedestal_enabled",
			() -> PedestalEnabledCondition.CODEC);
	public static final Supplier<MapCodec<SpawnEggEnabledCondition>> SPAWN_EGG_ENABLED_CONDITION = CONDITION_CODECS.register("spawn_egg_enabled",
			() -> SpawnEggEnabledCondition.CODEC);
	public static final Supplier<MapCodec<CharmEnabledCondition>> CHARM_ENABLED_CONDITION = CONDITION_CODECS.register("charm_enabled",
			() -> CharmEnabledCondition.CODEC);

	public static final Supplier<net.minecraft.world.item.crafting.RecipeType<InfernalTearValueRecipe>> INFERNAL_TEAR_VALUE_TYPE = RECIPE_TYPES
			.register("infernal_tear_value", () -> net.minecraft.world.item.crafting.RecipeType.simple(Reliquary.getIdentifier("infernal_tear_value")));
	public static final Supplier<RecipeSerializer<MobCharmRecipe>> MOB_CHARM_RECIPE_SERIALIZER = RECIPE_SERIALIZERS.register("mob_charm",
			() -> new RecipeSerializer<>(MobCharmRecipe.MAP_CODEC, MobCharmRecipe.STREAM_CODEC));
	public static final Supplier<RecipeSerializer<FragmentToSpawnEggRecipe>> FRAGMENT_TO_SPAWN_EGG_SERIALIZER = RECIPE_SERIALIZERS
			.register("fragment_to_spawn_egg", () -> new RecipeSerializer<>(FragmentToSpawnEggRecipe.MAP_CODEC, FragmentToSpawnEggRecipe.STREAM_CODEC));
	public static final Supplier<RecipeSerializer<InfernalTearValueRecipe>> INFERNAL_TEAR_VALUE_SERIALIZER = RECIPE_SERIALIZERS.register("infernal_tear_value",
			() -> new RecipeSerializer<>(InfernalTearValueRecipe.MAP_CODEC, InfernalTearValueRecipe.STREAM_CODEC));
	public static final Supplier<RecipeSerializer<MobCharmRepairRecipe>> MOB_CHARM_REPAIR_SERIALIZER = RECIPE_SERIALIZERS.register("mob_charm_repair",
			() -> MobCharmRepairRecipe.SERIALIZER);
	public static final Supplier<RecipeSerializer<AlkahestryChargingRecipe>> ALKAHESTRY_CHARGING_SERIALIZER = RECIPE_SERIALIZERS.register("alkahestry_charging",
			() -> new RecipeSerializer<>(AlkahestryChargingRecipe.MAP_CODEC, AlkahestryChargingRecipe.STREAM_CODEC));
	public static final Supplier<RecipeSerializer<AlkahestryCraftingRecipe>> ALKAHESTRY_CRAFTING_SERIALIZER = RECIPE_SERIALIZERS.register("alkahestry_crafting",
			() -> new RecipeSerializer<>(AlkahestryCraftingRecipe.MAP_CODEC, AlkahestryCraftingRecipe.STREAM_CODEC));
	public static final Supplier<RecipeSerializer<AlkahestryDrainRecipe>> ALKAHESTRY_DRAIN_SERIALIZER = RECIPE_SERIALIZERS.register("alkahestry_drain",
			() -> new RecipeSerializer<>(AlkahestryDrainRecipe.MAP_CODEC, AlkahestryDrainRecipe.STREAM_CODEC));
	public static final Supplier<RecipeSerializer<PotionEffectsRecipe>> POTION_EFFECTS_SERIALIZER = RECIPE_SERIALIZERS.register("potion_effects",
			() -> new RecipeSerializer<>(PotionEffectsRecipe.MAP_CODEC, PotionEffectsRecipe.STREAM_CODEC));
	public static final Supplier<MapCodec<? extends LootItemCondition>> CHEST_LOOT_ENABLED_CONDITION = LOOT_CONDITION_TYPES.register("chest_loot_enabled",
			() -> ChestLootEnabledCondition.CODEC);
	public static final Supplier<MapCodec<? extends LootItemCondition>> ENTITY_LOOT_ENABLED_CONDITION = LOOT_CONDITION_TYPES.register("entity_loot_enabled",
			() -> EntityLootEnabledCondition.CODEC);
	public static final Supplier<MapCodec<ReliquaryLootModifierProvider.InjectLootModifier>> INJECT_LOOT = LOOT_MODIFIERS.register("inject_loot",
			() -> ReliquaryLootModifierProvider.InjectLootModifier.CODEC);

	private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
			Reliquary.MOD_ID);
	public static final ItemCapability<HarvestRodCache, Void> HARVEST_ROD_CACHE_CAPABILITY = ItemCapability
			.createVoid(Reliquary.getIdentifier("harvest_rod_cache"), HarvestRodCache.class);
	public static final Supplier<CreativeModeTab> CREATIVE_TAB = CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
			.icon(() -> new ItemStack(MERCY_CROSS.get())).title(Component.translatable("itemGroup.reliquary")).displayItems((featureFlags, output) -> {
				ITEMS.getEntries().stream().filter(i -> i.get() instanceof ICreativeTabItemGenerator)
						.forEach(i -> ((ICreativeTabItemGenerator) i.get()).addCreativeTabItems(output::accept));
				ModBlocks.ITEMS.getEntries().stream().filter(i -> i.get() instanceof ICreativeTabItemGenerator)
						.forEach(i -> ((ICreativeTabItemGenerator) i.get()).addCreativeTabItems(output::accept));
				output.accept(new ItemStack(XP_BUCKET.get()));
			}).build());

	private static void registerDispenseBehaviors(ModifyDefaultComponentsEvent event) {
		if (!Config.COMMON.disable.disablePotions.get()) {
			registerProjectileBehavior(event, SPLASH_POTION.get());
			registerProjectileBehavior(event, LINGERING_POTION.get());
			registerProjectileBehavior(event, APHRODITE_POTION.get());
			registerProjectileBehavior(event, FERTILE_POTION.get());
			registerProjectileBehavior(event, TIPPED_ARROW.get());
		}
		registerProjectileBehavior(event, GLOWING_WATER.get());
		registerProjectileBehavior(event, HOLY_HAND_GRENADE.get());
	}

	private static void registerProjectileBehavior(ModifyDefaultComponentsEvent event, Item item) {
		event.modify(item, (components, registries, ignored) -> components.set(DataComponents.DISPENSE_BEHAVIOR,
				registries.getOrThrow(DispenseBehaviorIds.DEFAULT_PROJECTILE)));
	}

	public static void registerHandgunMagazines() {
		HandgunItem handgun = HANDGUN.get();
		handgun.registerMagazine(RegistryHelper.getRegistryName(NEUTRAL_MAGAZINE.get()), NeutralShot::new, NEUTRAL_BULLET);
		handgun.registerMagazine(RegistryHelper.getRegistryName(EXORCISM_MAGAZINE.get()), ExorcismShot::new, EXORCISM_BULLET);
		handgun.registerMagazine(RegistryHelper.getRegistryName(BLAZE_MAGAZINE.get()), BlazeShot::new, BLAZE_BULLET);
		handgun.registerMagazine(RegistryHelper.getRegistryName(ENDER_MAGAZINE.get()), EnderShot::new, ENDER_BULLET);
		handgun.registerMagazine(RegistryHelper.getRegistryName(CONCUSSIVE_MAGAZINE.get()), ConcussiveShot::new, CONCUSSIVE_BULLET);
		handgun.registerMagazine(RegistryHelper.getRegistryName(BUSTER_MAGAZINE.get()), BusterShot::new, BUSTER_BULLET);
		handgun.registerMagazine(RegistryHelper.getRegistryName(SEEKER_MAGAZINE.get()), SeekerShot::new, SEEKER_BULLET);
		handgun.registerMagazine(RegistryHelper.getRegistryName(SAND_MAGAZINE.get()), SandShot::new, SAND_BULLET);
		handgun.registerMagazine(RegistryHelper.getRegistryName(STORM_MAGAZINE.get()), StormShot::new, STORM_BULLET);
	}

	public static void registerListeners(IEventBus modBus) {
		ITEMS.register(modBus);
		MENU_TYPES.register(modBus);
		RECIPE_TYPES.register(modBus);
		RECIPE_SERIALIZERS.register(modBus);
		CONDITION_CODECS.register(modBus);
		LOOT_CONDITION_TYPES.register(modBus);
		LOOT_MODIFIERS.register(modBus);
		CREATIVE_MODE_TABS.register(modBus);
		ATTACHMENT_TYPES.register(modBus);
		modBus.addListener(ModItems::registerCapabilities);
		modBus.addListener(ModItems::registerDispenseBehaviors);
		NeoForge.EVENT_BUS.addListener(ModItems::onResourceReload);

		if (FMLEnvironment.getDist().isClient()) {
			ModItemsClient.init(modBus);
		}
	}

	private static void onResourceReload(AddServerReloadListenersEvent event) {
		MobCharmRecipe.REGISTERED_RECIPES.clear();
	}

	private static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerItem(Capabilities.Item.ITEM, (itemStack, context) -> VOID_TEAR.get().createHandler(itemStack), VOID_TEAR.get());
		event.registerItem(Capabilities.Item.ITEM, (itemStack, context) -> HARVEST_ROD.get().createHandler(itemStack), HARVEST_ROD.get());
		event.registerItem(Capabilities.Item.ITEM, (itemStack, context) -> ENDER_STAFF.get().createHandler(itemStack), ENDER_STAFF.get());
		event.registerItem(Capabilities.Item.ITEM, (itemStack, context) -> RENDING_GALE.get().createHandler(itemStack), RENDING_GALE.get());
		event.registerItem(Capabilities.Fluid.ITEM, (itemStack, context) -> new FluidHandlerEmperorChalice(itemStack), EMPEROR_CHALICE.get());
		event.registerItem(Capabilities.Fluid.ITEM, FluidHandlerHeroMedallion::new, HERO_MEDALLION.get());
		event.registerItem(Capabilities.Fluid.ITEM, FluidHandlerInfernalChalice::new, INFERNAL_CHALICE.get());
		event.registerItem(HARVEST_ROD_CACHE_CAPABILITY, (itemStack, context) -> new HarvestRodCache(), HARVEST_ROD.get());
	}
}
