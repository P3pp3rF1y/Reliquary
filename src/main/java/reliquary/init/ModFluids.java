package reliquary.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.registries.DeferredRegister;
import reliquary.Reliquary;

import java.util.function.Supplier;

public class ModFluids {
	private ModFluids() {
	}

	private static Fluid.Properties fluidProperties() {
		return Fluid.Properties.of().descriptionId("fluid.reliquary.xp_still").lightEmission(10);
	}

	public static final Identifier EXPERIENCE_TAG_NAME = Identifier.fromNamespaceAndPath("c", "experience");
	public static final TagKey<Fluid> EXPERIENCE_TAG = TagKey.create(Registries.FLUID, EXPERIENCE_TAG_NAME);
	public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Reliquary.MOD_ID);
	public static final Supplier<FlowingFluid> XP_STILL = FLUIDS.register("xp_still", () -> new BaseFlowingFluid(fluidProperties(), null));

	public static void registerHandlers(IEventBus modBus) {
		FLUIDS.register(modBus);
	}
}
