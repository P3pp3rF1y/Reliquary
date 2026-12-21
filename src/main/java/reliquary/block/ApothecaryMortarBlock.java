package reliquary.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import reliquary.block.tile.ApothecaryMortarBlockEntity;
import reliquary.init.ModBlocks;
import reliquary.init.ModItems;
import reliquary.item.ICreativeTabItemGenerator;
import reliquary.reference.Config;
import reliquary.util.InventoryHelper;
import reliquary.util.WorldHelper;

import java.util.function.Consumer;
import java.util.stream.Stream;

public class ApothecaryMortarBlock extends Block implements EntityBlock, ICreativeTabItemGenerator {
	public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
	private static final VoxelShape MORTAR_SHAPE = Stream.of(box(6, 1.5, 6, 10, 2.5, 10), box(5, 2.5, 5, 11, 3.5, 11), box(5, 0, 5, 11, 1.5, 11),
			box(4, 3.5, 5, 5, 6.5, 11), box(11, 3.5, 5, 12, 6.5, 11), box(5, 3.5, 11, 11, 6.5, 12), box(5, 3.5, 4, 11, 6.5, 5))
			.reduce((v1, v2) -> Shapes.join(v1, v2, BooleanOp.OR)).get();

	public ApothecaryMortarBlock(Properties properties) {
		super(properties.mapColor(MapColor.STONE).strength(1.5F, 2.0F));
		registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
	}

	@Override
	public void addCreativeTabItems(Consumer<ItemStack> itemConsumer) {
		if (Boolean.TRUE.equals(Config.COMMON.disable.disablePotions.get())) {
			return;
		}
		itemConsumer.accept(new ItemStack(this));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(FACING);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return MORTAR_SHAPE;
	}

	@Nullable
	@Override
	public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
		return new ApothecaryMortarBlockEntity(pos, state);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
		return level.getBlockEntity(pos, ModBlocks.APOTHECARY_MORTAR_TILE_TYPE.get()).map(mortar -> {
			if (player.isCrouching()) {
				InventoryHelper.executeOnItemHandlerAt(level, pos, state, mortar,
						itemHandler -> InventoryHelper.tryRemovingLastStack(itemHandler, level, mortar.getBlockPos()));
				return InteractionResult.SUCCESS;
			}

			if (mortar.usePestle(level)) {
				playPestleSound(state, level, pos);
				player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
				return InteractionResult.CONSUME;
			}
			return InteractionResult.FAIL;
		}).orElse(InteractionResult.FAIL);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack heldItem, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
			BlockHitResult hitResult) {
		return level.getBlockEntity(pos, ModBlocks.APOTHECARY_MORTAR_TILE_TYPE.get()).map(mortar -> {
			// if we're in cooldown prevent player from insta inserting essence that they just got from mortar
			if (mortar.isInCooldown(level) && heldItem.getItem() == ModItems.POTION_ESSENCE.get()) {
				return InteractionResult.FAIL;
			}

			boolean putItemInSlot = false;

			if (!heldItem.isEmpty()) {
				ItemStack stackToAdd = heldItem.copy();
				stackToAdd.setCount(1);

				putItemInSlot = InventoryHelper.executeOnItemHandlerAt(level, pos, state, mortar, itemHandler -> {
					if (InventoryHelper.insertIntoInventory(stackToAdd, itemHandler) == 1) {
						heldItem.shrink(1);
						return true;
					}
					return false;
				}, false);
			}

			if (!putItemInSlot) {
				if (mortar.usePestle(level)) {
					playPestleSound(state, level, pos);
					return InteractionResult.CONSUME;
				} else {
					return InteractionResult.FAIL;
				}
			} else {
				mortar.setChanged();
			}
			return InteractionResult.SUCCESS;
		}).orElse(InteractionResult.FAIL);
	}

	private void playPestleSound(BlockState state, Level level, BlockPos pos) {
		BlockSoundSet sounds = state.getSounds(level, pos, null);
		sounds.stepSound()
				.ifPresent(sound -> level.playSound(null, pos, sound.value(), SoundSource.BLOCKS, (sounds.volume() + 1.0F) / 2.0F, sounds.pitch() * 0.8F));
	}

	@Nullable
	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		if (context.getPlayer() == null) {
			return defaultBlockState();
		}
		return defaultBlockState().setValue(FACING, context.getPlayer().getDirection());
	}

	@Override
	public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
		BlockState result = super.playerWillDestroy(level, pos, state, player);
		WorldHelper.getBlockEntity(level, pos, ApothecaryMortarBlockEntity.class).ifPresent(mortar -> mortar.dropItems(level));
		return result;
	}
}
