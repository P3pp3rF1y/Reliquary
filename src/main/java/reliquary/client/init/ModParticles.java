package reliquary.client.init;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import reliquary.Reliquary;
import reliquary.client.particle.CauldronBubbleParticle;
import reliquary.client.particle.CauldronBubbleParticleType;
import reliquary.client.particle.CauldronSteamParticle;
import reliquary.client.particle.CauldronSteamParticleType;

public class ModParticles {
	private ModParticles() {
	}

	private static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, Reliquary.MOD_ID);
	public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> CAULDRON_STEAM = PARTICLE_TYPES.register("cauldron_steam",
			CauldronSteamParticleType::new);
	public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> CAULDRON_BUBBLE = PARTICLE_TYPES.register("cauldron_bubble",
			CauldronBubbleParticleType::new);

	public static void registerListeners(IEventBus modBus) {
		PARTICLE_TYPES.register(modBus);
	}

	public static class ProviderHandler {
		private ProviderHandler() {
		}

		public static void registerProviders(IEventBus modBus) {
			DependentDeferredRegister.ParticleProviders providers = DependentDeferredRegister.createParticleProviders(Reliquary.MOD_ID);
			providers.registerSpriteRegistration(CAULDRON_STEAM, CauldronSteamParticle.Provider::new);
			providers.registerSpriteRegistration(CAULDRON_BUBBLE, CauldronBubbleParticle.Provider::new);
			providers.register(modBus);
		}
	}
}
