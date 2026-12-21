package reliquary.handler;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.locale.Language;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import reliquary.Reliquary;
import reliquary.client.color.item.CharmTintSources;
import reliquary.client.gui.components.Box;
import reliquary.client.gui.components.Component;
import reliquary.client.gui.components.ItemStackPane;
import reliquary.client.gui.components.TextPane;
import reliquary.client.gui.hud.*;
import reliquary.client.init.ModBlockColors;
import reliquary.client.init.ModParticles;
import reliquary.client.model.MobCharmBeltModel;
import reliquary.client.model.VoidTearItemModel;
import reliquary.client.model.WitchHatModel;
import reliquary.client.registry.PedestalClientRegistry;
import reliquary.client.render.*;
import reliquary.crafting.InfernalTearValueHelper;
import reliquary.init.ModBlocks;
import reliquary.init.ModEntities;
import reliquary.init.ModFluids;
import reliquary.init.ModItems;
import reliquary.item.*;
import reliquary.item.properties.conditional.InfernalTearEmpty;
import reliquary.item.properties.conditional.LyssaRodCast;
import reliquary.item.util.IScrollableItem;
import reliquary.network.ScrolledItemPayload;
import reliquary.reference.ClientReference;
import reliquary.reference.Colors;
import reliquary.reference.Config;
import reliquary.util.InventoryHelper;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

public class ClientEventHandler {
	private ClientEventHandler() {
	}

	public static final BiConsumer<Avatar, AvatarRenderState> RENDER_STATE_MODIFIER = (avatar, avatarRenderState) -> {
		HumanoidArm primaryHand = avatar.getMainArm();
		if (isActiveHandgun(avatar, avatar.getMainHandItem())) {
			if (primaryHand == HumanoidArm.RIGHT && avatarRenderState.rightArmPose != HumanoidModel.ArmPose.BOW_AND_ARROW) {
				avatarRenderState.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
			} else if (primaryHand == HumanoidArm.LEFT && avatarRenderState.leftArmPose != HumanoidModel.ArmPose.BOW_AND_ARROW) {
				avatarRenderState.leftArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
			}
		} else if (isActiveHandgun(avatar, avatar.getOffhandItem())) {
			if (primaryHand == HumanoidArm.RIGHT && avatarRenderState.leftArmPose != HumanoidModel.ArmPose.BOW_AND_ARROW) {
				avatarRenderState.leftArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
			} else if (primaryHand == HumanoidArm.LEFT && avatarRenderState.rightArmPose != HumanoidModel.ArmPose.BOW_AND_ARROW) {
				avatarRenderState.rightArmPose = HumanoidModel.ArmPose.BOW_AND_ARROW;
			}
		}
	};

	private static final int KEY_UNKNOWN = -1;
	public static final KeyMapping.Category KEY_MAPPING_CATEGORY = new KeyMapping.Category(Reliquary.getIdentifier("main"));
	public static final KeyMapping FORTUNE_COIN_TOGGLE_KEYBIND = new KeyMapping("key.reliquary.fortune_coin", KeyConflictContext.UNIVERSAL,
			InputConstants.UNKNOWN, KEY_MAPPING_CATEGORY);
	private static final String VOID_TEAR_MODE_TRANSLATION = "item." + Reliquary.MOD_ID + ".void_tear.mode.";
	public static final ModelLayerLocation WITCH_HAT_LAYER = new ModelLayerLocation(Reliquary.getIdentifier("witch_hat"), "main");
	public static final ModelLayerLocation MOB_CHARM_BELT_LAYER = new ModelLayerLocation(Reliquary.getIdentifier("mob_charm_belt"), "main");

	public static void registerHandlers() {
		IEventBus modBus = ModLoadingContext.get().getActiveContainer().getEventBus();
		if (modBus == null) {
			return;
		}

		modBus.addListener(ClientEventHandler::registerKeyMappings);
		modBus.addListener(ClientEventHandler::loadComplete);
		ModParticles.ProviderHandler.registerProviders(modBus);
		registerEntityRenderers(modBus);
		modBus.addListener(ClientEventHandler::registerLayer);
		modBus.addListener(ModBlockColors::registerBlockColors);
		modBus.addListener(ClientEventHandler::registerOverlay);
		modBus.addListener(ClientEventHandler::registerWitchHatClientExtension);
		modBus.addListener(ClientEventHandler::registerFluidModels);
		registerVoidTearItemModel(modBus);
		registerConditionalItemModelProperties(modBus);
		registerTintSources(modBus);
		modBus.addListener(ClientEventHandler::registerMovingStorageRenderStateModifiers);

		IEventBus eventBus = NeoForge.EVENT_BUS;
		eventBus.addListener(ClientEventHandler::onMouseScrolled);
		eventBus.addListener(ClientEventHandler::onRecipesReceived);
		eventBus.addListener(ClientEventHandler::onClientLogout);

		// container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new); TODO add but requires adding a ton of translations and
		// translation keys (so that they follow config setting levels)
	}

	private static void onRecipesReceived(RecipesReceivedEvent event) {
		InfernalTearValueHelper.setClientItemExperiences(event.getRecipeMap());
	}

	private static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
		InfernalTearValueHelper.clearClientItemExperiences();
	}

	private static void registerTintSources(IEventBus modBus) {
		DeferredRegister<MapCodec<? extends ItemTintSource>> tintSources = DeferredRegister.create(ClientRegistries.ITEM_TINT_SOURCE_TYPE, Reliquary.MOD_ID);
		tintSources.register("charm_main_tint", () -> CharmTintSources.Main.MAP_CODEC);
		tintSources.register("charm_accent_tint", () -> CharmTintSources.Accent.MAP_CODEC);
		tintSources.register(modBus);
	}

	private static void registerVoidTearItemModel(IEventBus modBus) {
		DeferredRegister<MapCodec<? extends ItemModel.Unbaked>> itemModels = DeferredRegister.create(ClientRegistries.ITEM_MODEL_TYPE, Reliquary.MOD_ID);
		itemModels.register("void_tear", () -> VoidTearItemModel.Unbaked.MAP_CODEC);
		itemModels.register(modBus);
	}

	private static void registerMovingStorageRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
		// noinspection unchecked,RedundantCast - actually necessary to prevent compiler error
		event.registerEntityModifier((Class<? extends EntityRenderer<? extends Avatar, ? extends AvatarRenderState>>) (Class<?>) AvatarRenderer.class,
				RENDER_STATE_MODIFIER);
	}

	private static void registerLayer(EntityRenderersEvent.RegisterLayerDefinitions event) {
		event.registerLayerDefinition(WITCH_HAT_LAYER, WitchHatModel::createBodyLayer);
		event.registerLayerDefinition(MOB_CHARM_BELT_LAYER, MobCharmBeltModel::createBodyLayer);
	}

	private static boolean isActiveHandgun(Avatar avatar, ItemStack stack) {
		if (stack.getItem() != ModItems.HANDGUN.get()) {
			return false;
		}

		long cooldownTime = ModItems.HANDGUN.get().getCooldown(stack) + 5;
		Level level = avatar.level();

		return cooldownTime - level.getGameTime() <= ModItems.HANDGUN.get().getUseDuration(stack, avatar) && cooldownTime >= level.getGameTime();
	}

	private static final List<Pair<Component, HUDPosition>> hudComponents = Lists.newArrayList();

	private static void registerOverlay(RegisterHudLayersEvent event) {
		event.registerAbove(VanillaHudLayers.HOTBAR, Reliquary.getIdentifier("reliquary_hud"), guiGraphics -> {
			if (hudComponents.isEmpty()) {
				initHUDComponents();
			}
			renderHUDComponents(guiGraphics);
		});
	}

	private static void onMouseScrolled(InputEvent.MouseScrollingEvent evt) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.gui.screen() != null || !mc.hasShiftDown()) {
			return;
		}
		LocalPlayer player = mc.player;
		if (player == null) {
			return;
		}
		ItemStack stack = player.getMainHandItem();
		double scrollDelta = evt.getScrollDeltaY();
		if (stack.getItem() instanceof IScrollableItem scrollableItem && scrollableItem.onMouseScrolled(stack, player, scrollDelta) == InteractionResult.PASS) {
			ClientPacketDistributor.sendToServer(new ScrolledItemPayload(scrollDelta));
			evt.setCanceled(true);
		}
	}

	private static void renderHUDComponents(GuiGraphicsExtractor guiGraphics) {
		for (Pair<Component, HUDPosition> component : hudComponents) {
			HUDRenderrer.render(guiGraphics, component.getFirst(), component.getSecond());
		}
	}

	private static void initHUDComponents() {
		hudComponents.add(Pair.of(new ChargeableItemInfoPane(ModItems.ALKAHESTRY_TOME.get(), Config.CLIENT.hudPositions.alkahestryTome.get(),
				new ItemStack(Items.REDSTONE), AlkahestryTomeItem::getCharge), Config.CLIENT.hudPositions.alkahestryTome.get()));

		hudComponents.add(Pair.of(
				new ChargeableItemInfoPane(ModItems.DESTRUCTION_CATALYST.get(), Config.CLIENT.hudPositions.destructionCatalyst.get(),
						new ItemStack(Items.GUNPOWDER), stack -> ((DestructionCatalystItem) stack.getItem()).getFuelCount(stack)),
				Config.CLIENT.hudPositions.destructionCatalyst.get()));

		hudComponents.add(Pair.of(
				new ChargeableItemInfoPane(ModItems.MIDAS_TOUCHSTONE.get(), Config.CLIENT.hudPositions.midasTouchstone.get(),
						new ItemStack(Items.GLOWSTONE_DUST), stack -> ModItems.MIDAS_TOUCHSTONE.get().getFuelCount(stack)),
				Config.CLIENT.hudPositions.midasTouchstone.get()));

		hudComponents
				.add(Pair.of(
						new ChargeableItemInfoPane(ModItems.INFERNAL_CHALICE.get(), Config.CLIENT.hudPositions.infernalChalice.get(),
								new ItemStack(Items.LAVA_BUCKET), InfernalChaliceItem::getFluidBucketAmount, Colors.get(Colors.RED)),
						Config.CLIENT.hudPositions.infernalChalice.get()));

		hudComponents.add(
				Pair.of(new ChargeableItemInfoPane(ModItems.ICE_MAGUS_ROD.get(), Config.CLIENT.hudPositions.iceMagusRod.get(), new ItemStack(Items.SNOWBALL),
						stack -> ((IceMagusRodItem) stack.getItem()).getFuelCount(stack)), Config.CLIENT.hudPositions.iceMagusRod.get()));

		hudComponents.add(
				Pair.of(new ChargeableItemInfoPane(ModItems.GLACIAL_STAFF.get(), Config.CLIENT.hudPositions.glacialStaff.get(), new ItemStack(Items.SNOWBALL),
						stack -> ((GlacialStaffItem) stack.getItem()).getFuelCount(stack)), Config.CLIENT.hudPositions.glacialStaff.get()));

		hudComponents.add(Pair.of(
				new ChargeableItemInfoPane(ModItems.ENDER_STAFF.get(), Config.CLIENT.hudPositions.enderStaff.get(),
						is -> ModItems.ENDER_STAFF.get().getMode(is).getSerializedName(),
						Map.of(EnderStaffItem.Mode.CAST.getSerializedName(),
								new ChargePane(ModItems.ENDER_STAFF.get(), new ItemStack(Items.ENDER_PEARL), is -> ModItems.ENDER_STAFF.get().getFuelCount(is)),
								EnderStaffItem.Mode.NODE_WARP.getSerializedName(),
								new ChargePane(ModItems.ENDER_STAFF.get(), new ItemStack(ModBlocks.WRAITH_NODE.get()),
										is -> ModItems.ENDER_STAFF.get().getFuelCount(is)),
								EnderStaffItem.Mode.LONG_CAST.getSerializedName(),
								new ChargePane(ModItems.ENDER_STAFF.get(), new ItemStack(Items.ENDER_EYE), is -> ModItems.ENDER_STAFF.get().getFuelCount(is)))),
				Config.CLIENT.hudPositions.enderStaff.get()));

		hudComponents.add(Pair.of(
				new ChargeableItemInfoPane(ModItems.PYROMANCER_STAFF.get(), Config.CLIENT.hudPositions.pyromancerStaff.get(),
						is -> ModItems.PYROMANCER_STAFF.get().getMode(is).getSerializedName(),
						Map.of(PyromancerStaffItem.Mode.BLAZE.getSerializedName(),
								new ChargePane(ModItems.PYROMANCER_STAFF.get(), new ItemStack(Items.BLAZE_POWDER),
										staff -> ModItems.PYROMANCER_STAFF.get().getFuelCount(staff, PyromancerStaffItem.BLAZE_POWDER_SLOT)),
								PyromancerStaffItem.Mode.FIRE_CHARGE.getSerializedName(),
								new ChargePane(ModItems.PYROMANCER_STAFF.get(), new ItemStack(Items.FIRE_CHARGE),
										staff -> ModItems.PYROMANCER_STAFF.get().getFuelCount(staff, PyromancerStaffItem.FIRE_CHARGE_SLOT)),
								PyromancerStaffItem.Mode.ERUPTION.getSerializedName(),
								Box.createVertical(Box.Alignment.RIGHT, new TextPane("ERUPT"),
										new ChargePane(ModItems.PYROMANCER_STAFF.get(), new ItemStack(Items.BLAZE_POWDER),
												staff -> ModItems.PYROMANCER_STAFF.get().getFuelCount(staff, PyromancerStaffItem.BLAZE_POWDER_SLOT))),
								PyromancerStaffItem.Mode.FLINT_AND_STEEL.getSerializedName(), new ItemStackPane(Items.FLINT_AND_STEEL))),
				Config.CLIENT.hudPositions.pyromancerStaff.get()));

		ChargePane rendingGaleFeatherPane = new ChargePane(ModItems.RENDING_GALE.get(), new ItemStack(Items.FEATHER), is -> {
			LocalPlayer player = Minecraft.getInstance().player;
			return player == null ? 0 : ModItems.RENDING_GALE.get().getFuelCount(is);
		});
		hudComponents.add(Pair.of(new ChargeableItemInfoPane(ModItems.RENDING_GALE.get(), Config.CLIENT.hudPositions.rendingGale.get(),
				is -> ModItems.RENDING_GALE.get().getMode(is).getSerializedName(),
				Map.of(RendingGaleItem.Mode.PUSH.getSerializedName(), Box.createVertical(Box.Alignment.RIGHT, new TextPane("PUSH"), rendingGaleFeatherPane),
						RendingGaleItem.Mode.PULL.getSerializedName(), Box.createVertical(Box.Alignment.RIGHT, new TextPane("PULL"), rendingGaleFeatherPane),
						RendingGaleItem.Mode.BOLT.getSerializedName(), Box.createVertical(Box.Alignment.RIGHT, new TextPane("BOLT"), rendingGaleFeatherPane),
						RendingGaleItem.Mode.FLIGHT.getSerializedName(),
						Box.createVertical(Box.Alignment.RIGHT, new TextPane("FLIGHT"), rendingGaleFeatherPane))),
				Config.CLIENT.hudPositions.rendingGale.get()));

		Component contentsPane = new DynamicChargePane(ModItems.VOID_TEAR.get(), VoidTearItem::getTearContents,
				is -> VoidTearItem.getTearContents(is).getCount());
		hudComponents
				.add(Pair.of(new ChargeableItemInfoPane(ModItems.VOID_TEAR.get(), Config.CLIENT.hudPositions.voidTear.get(),
						is -> ModItems.VOID_TEAR.get().getMode(is).getSerializedName(),
						Map.of(VoidTearItem.Mode.FULL_INVENTORY.getSerializedName(), Box.createVertical(Box.Alignment.RIGHT,
								new TextPane(Language.getInstance().getOrDefault(
										VOID_TEAR_MODE_TRANSLATION + VoidTearItem.Mode.FULL_INVENTORY.getSerializedName().toLowerCase())),
								contentsPane), VoidTearItem.Mode.NO_REFILL.getSerializedName(),
								Box.createVertical(Box.Alignment.RIGHT,
										new TextPane(Language.getInstance().getOrDefault(
												VOID_TEAR_MODE_TRANSLATION + VoidTearItem.Mode.NO_REFILL.getSerializedName().toLowerCase())),
										contentsPane),
								VoidTearItem.Mode.ONE_STACK.getSerializedName(),
								Box.createVertical(Box.Alignment.RIGHT,
										new TextPane(Language.getInstance()
												.getOrDefault(VOID_TEAR_MODE_TRANSLATION + VoidTearItem.Mode.ONE_STACK.getSerializedName().toLowerCase())),
										contentsPane))) {
					@Override
					public boolean shouldRender() {
						LocalPlayer player = Minecraft.getInstance().player;
						return player != null
								&& !ModItems.VOID_TEAR.get().isEmpty(InventoryHelper.getCorrectItemFromEitherHand(player, ModItems.VOID_TEAR.get()));
					}
				}, Config.CLIENT.hudPositions.voidTear.get()));

		hudComponents
				.add(Pair.of(
						new ChargeableItemInfoPane(ModItems.HARVEST_ROD.get(), Config.CLIENT.hudPositions.harvestRod.get(),
								is -> ModItems.HARVEST_ROD.get().getMode(is).getSerializedName(),
								Map.of(HarvestRodItem.Mode.BONE_MEAL.getSerializedName(),
										new ChargePane(ModItems.HARVEST_ROD.get(), new ItemStack(Items.BONE_MEAL),
												is -> ModItems.HARVEST_ROD.get().getFuelCount(is, HarvestRodItem.BONEMEAL_SLOT)),
										HarvestRodItem.Mode.HOE.getSerializedName(), new ItemStackPane(Items.WOODEN_HOE), ChargeableItemInfoPane.DYNAMIC_PANE,
										new DynamicChargePane(ModItems.HARVEST_ROD.get(), is -> ModItems.HARVEST_ROD.get().getCurrentPlantable(is),
												is -> ModItems.HARVEST_ROD.get().getPlantableQuantity(is,
														ModItems.HARVEST_ROD.get().getCurrentPlantableSlot(is))))),
						Config.CLIENT.hudPositions.harvestRod.get()));

		hudComponents.add(Pair.of(new ChargeableItemInfoPane(ModItems.SOJOURNER_STAFF.get(), Config.CLIENT.hudPositions.sojournerStaff.get(),
				is -> ChargeableItemInfoPane.DYNAMIC_PANE,
				Map.of(ChargeableItemInfoPane.DYNAMIC_PANE, new DynamicChargePane(ModItems.SOJOURNER_STAFF.get(), stack -> {
					ItemStack currentTorch = ModItems.SOJOURNER_STAFF.get().getCurrentTorch(stack);
					return currentTorch.isEmpty() ? new ItemStack(Items.TORCH) : currentTorch;
				}, ModItems.SOJOURNER_STAFF.get()::getTorchCount))), Config.CLIENT.hudPositions.sojournerStaff.get()));

		hudComponents.add(Pair.of(new HeroMedallionPane(), Config.CLIENT.hudPositions.heroMedallion.get()));

		hudComponents
				.add(Pair.of(Box.createVertical(Box.Alignment.RIGHT, new HandgunPane(InteractionHand.OFF_HAND), new HandgunPane(InteractionHand.MAIN_HAND)),
						Config.CLIENT.hudPositions.handgun.get()));

		hudComponents.add(Pair.of(new CharmPane(), Config.CLIENT.hudPositions.mobCharm.get()));
	}

	private static void registerEntityRenderers(IEventBus modBus) {
		DependentDeferredRegister.BlockEntityRenderers blockEntityRenderers = DependentDeferredRegister.createBlockEntityRenderers(Reliquary.MOD_ID);
		blockEntityRenderers.registerRenderer(ModBlocks.APOTHECARY_MORTAR_TILE_TYPE, ApothecaryMortarRenderer::new);
		blockEntityRenderers.registerRenderer(ModBlocks.PEDESTAL_TILE_TYPE, PedestalRenderer::new);
		blockEntityRenderers.registerRenderer(ModBlocks.PASSIVE_PEDESTAL_TILE_TYPE, PassivePedestalRenderer::new);
		blockEntityRenderers.register(modBus);

		DependentDeferredRegister.EntityRenderers entityRenderers = DependentDeferredRegister.createEntityRenderers(Reliquary.MOD_ID);
		entityRenderers.registerRenderer(ModEntities.LYSSA_HOOK, FishingHookRenderer::new);
		entityRenderers.registerRenderer(ModEntities.BLAZE_SHOT, context -> new ShotRenderer<>(context, ClientReference.BLAZE));
		entityRenderers.registerRenderer(ModEntities.BUSTER_SHOT, context -> new ShotRenderer<>(context, ClientReference.BUSTER));
		entityRenderers.registerRenderer(ModEntities.CONCUSSIVE_SHOT, context -> new ShotRenderer<>(context, ClientReference.CONCUSSIVE));
		entityRenderers.registerRenderer(ModEntities.ENDER_SHOT, context -> new ShotRenderer<>(context, ClientReference.ENDER));
		entityRenderers.registerRenderer(ModEntities.EXORCISM_SHOT, context -> new ShotRenderer<>(context, ClientReference.EXORCISM));
		entityRenderers.registerRenderer(ModEntities.NEUTRAL_SHOT, context -> new ShotRenderer<>(context, ClientReference.NEUTRAL));
		entityRenderers.registerRenderer(ModEntities.SEEKER_SHOT, context -> new ShotRenderer<>(context, ClientReference.SEEKER));
		entityRenderers.registerRenderer(ModEntities.SAND_SHOT, context -> new ShotRenderer<>(context, ClientReference.SAND));
		entityRenderers.registerRenderer(ModEntities.STORM_SHOT, context -> new ShotRenderer<>(context, ClientReference.STORM));
		entityRenderers.registerRenderer(ModEntities.TIPPED_ARROW, TippedArrowRenderer::new);
		entityRenderers.registerRenderer(ModEntities.GLOWING_WATER, ThrownItemRenderer::new);
		entityRenderers.registerRenderer(ModEntities.APHRODITE_POTION, ThrownItemRenderer::new);
		entityRenderers.registerRenderer(ModEntities.FERTILE_POTION, ThrownItemRenderer::new);
		entityRenderers.registerRenderer(ModEntities.HOLY_HAND_GRENADE, ThrownItemRenderer::new);
		entityRenderers.registerRenderer(ModEntities.KRAKEN_SLIME, ThrownItemRenderer::new);
		entityRenderers.registerRenderer(ModEntities.SPECIAL_SNOWBALL, ThrownItemRenderer::new);
		entityRenderers.registerRenderer(ModEntities.ENDER_STAFF_PROJECTILE, ThrownItemRenderer::new);
		entityRenderers.registerRenderer(ModEntities.THROWN_POTION, ThrownItemRenderer::new);
		entityRenderers.register(modBus);
	}

	private static void registerConditionalItemModelProperties(IEventBus modBus) {
		DeferredRegister<MapCodec<? extends ConditionalItemModelProperty>> properties = DeferredRegister
				.create(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, Reliquary.MOD_ID);
		properties.register("lyssa_rod_cast", () -> LyssaRodCast.MAP_CODEC);
		properties.register("infernal_tear_empty", () -> InfernalTearEmpty.MAP_CODEC);
		properties.register(modBus);
	}

	private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
		event.registerCategory(KEY_MAPPING_CATEGORY);
		event.register(FORTUNE_COIN_TOGGLE_KEYBIND);
	}

	private static void loadComplete(FMLLoadCompleteEvent event) {
		event.enqueueWork(() -> {
			PedestalClientRegistry.registerItemRenderer(FishingRodItem.class, PedestalFishHookRenderer::new);
			PedestalClientRegistry.registerItemRenderer(RodOfLyssaItem.class, PedestalFishHookRenderer::new);
			NeoForge.EVENT_BUS.addListener(FortuneCoinToggler::handleKeyInputEvent);
		});
	}

	private static void registerWitchHatClientExtension(RegisterClientExtensionsEvent event) {
		event.registerItem(new IClientItemExtensions() {
			private WitchHatModel hatModel = null;

			@Override
			public Model getHumanoidArmorModel(ItemStack itemStack, EquipmentClientInfo.LayerType layerType, Model original) {
				if (hatModel == null) {
					EntityModelSet entityModels = Minecraft.getInstance().getEntityModels();
					hatModel = new WitchHatModel(entityModels.bakeLayer(WITCH_HAT_LAYER));
				}
				return hatModel;
			}
		}, ModItems.WITCH_HAT.get());

	}

	private static void registerFluidModels(RegisterFluidModelsEvent event) {
		event.register(ModFluids.XP_STILL.get(), new FluidModel.Unbaked(new Material(Reliquary.getIdentifier("block/xp_still")),
				new Material(Reliquary.getIdentifier("block/xp_flowing")), null, null, null));
	}
}
