package reliquary.data;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import org.jspecify.annotations.Nullable;
import reliquary.reference.Config;

public class EntityLootEnabledCondition implements LootItemCondition {
	private static final EntityLootEnabledCondition INSTANCE = new EntityLootEnabledCondition();
	public static final MapCodec<EntityLootEnabledCondition> CODEC = MapCodec.unit(() -> INSTANCE);

	private EntityLootEnabledCondition() {
	}

	@Override
	public MapCodec<? extends LootItemCondition> codec() {
		return CODEC;
	}

	@Override
	public @Nullable Boolean constantValue(ConstantConditionEvaluationContext context) {
		return null;
	}

	@Override
	public void validate(ValidationContext context) {
		// This condition reads mod config only, not the loot context.
	}

	@Override
	public boolean test(LootContext lootContext) {
		return Boolean.TRUE.equals(Config.COMMON.mobDropsEnabled.get());
	}

	public static Builder builder() {
		return new Builder();
	}

	public static class Builder implements LootItemCondition.Builder {
		@Override
		public LootItemCondition build() {
			return new EntityLootEnabledCondition();
		}
	}
}
