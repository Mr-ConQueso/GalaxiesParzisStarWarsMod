package dev.pswg.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.List;

public final class AntennaBlock extends MultipartBlock<BlockEntity>
{
	private static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);

	public AntennaBlock(Properties properties)
	{
		super(properties, List.of(
				new Part(BlockPos.ZERO, box(0, 0, 5, 16, 16, 11)),
				new Part(BlockPos.ZERO.above(), box(1, 0, 0, 16, 16, 16)),
				new Part(BlockPos.ZERO.above(2), box(1, 0, 0, 16, 16, 14)),
				new Part(BlockPos.ZERO.above(3), box(1, 0, 1, 16, 16, 16))), null, null);
	}

	@Override
	protected IntegerProperty partProperty() { return PART; }
}
