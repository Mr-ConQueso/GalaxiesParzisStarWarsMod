package dev.pswg.gadgets;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ChargeClusterShapes
{
	static final VoxelShape[] THERMAL = {
		Shapes.or(
				Shapes.box(0.40625, 0, 0.40625, 0.59375, 0.1875, 0.59375),
				Shapes.box(0.46875, 0.15625, 0.453125, 0.53125, 0.21875, 0.578125)
		),
		Shapes.or(
				Shapes.box(0.296875, 0, 0.40625, 0.484375, 0.1875, 0.59375),
				Shapes.box(0.359375, 0.15625, 0.453125, 0.421875, 0.21875, 0.578125),
				Shapes.box(0.515625, 0, 0.40625, 0.703125, 0.1875, 0.59375),
				Shapes.box(0.578125, 0.15625, 0.453125, 0.640625, 0.21875, 0.578125)
		),
		Shapes.or(
				Shapes.box(0.296875, 0, 0.296875, 0.484375, 0.1875, 0.484375),
				Shapes.box(0.359375, 0.15625, 0.34375, 0.421875, 0.21875, 0.46875),
				Shapes.box(0.515625, 0, 0.296875, 0.703125, 0.1875, 0.484375),
				Shapes.box(0.578125, 0.15625, 0.34375, 0.640625, 0.21875, 0.46875),
				Shapes.box(0.40625, 0, 0.515625, 0.59375, 0.1875, 0.703125),
				Shapes.box(0.46875, 0.15625, 0.5625, 0.53125, 0.21875, 0.6875)
		),
		Shapes.or(
				Shapes.box(0.296875, 0, 0.296875, 0.484375, 0.1875, 0.484375),
				Shapes.box(0.359375, 0.15625, 0.34375, 0.421875, 0.21875, 0.46875),
				Shapes.box(0.515625, 0, 0.296875, 0.703125, 0.1875, 0.484375),
				Shapes.box(0.578125, 0.15625, 0.34375, 0.640625, 0.21875, 0.46875),
				Shapes.box(0.296875, 0, 0.515625, 0.484375, 0.1875, 0.703125),
				Shapes.box(0.359375, 0.15625, 0.5625, 0.421875, 0.21875, 0.6875),
				Shapes.box(0.515625, 0, 0.515625, 0.703125, 0.1875, 0.703125),
				Shapes.box(0.578125, 0.15625, 0.5625, 0.640625, 0.21875, 0.6875)
		),
		Shapes.or(
				Shapes.box(0.296875, 0, 0.296875, 0.484375, 0.1875, 0.484375),
				Shapes.box(0.359375, 0.15625, 0.34375, 0.421875, 0.21875, 0.46875),
				Shapes.box(0.515625, 0, 0.296875, 0.703125, 0.1875, 0.484375),
				Shapes.box(0.578125, 0.15625, 0.34375, 0.640625, 0.21875, 0.46875),
				Shapes.box(0.296875, 0, 0.515625, 0.484375, 0.1875, 0.703125),
				Shapes.box(0.359375, 0.15625, 0.5625, 0.421875, 0.21875, 0.6875),
				Shapes.box(0.40625, 0, 0.40625, 0.59375, 0.1875, 0.59375),
				Shapes.box(0.46875, 0.15625, 0.421875, 0.53125, 0.21875, 0.546875),
				Shapes.box(0.515625, 0, 0.515625, 0.703125, 0.1875, 0.703125),
				Shapes.box(0.578125, 0.15625, 0.5625, 0.640625, 0.21875, 0.6875),
				Shapes.box(0.40625, 0.1875, 0.40625, 0.59375, 0.375, 0.59375),
				Shapes.box(0.46875, 0.34375, 0.453125, 0.53125, 0.40625, 0.578125)
		),
	};

	static final VoxelShape[] FRAGMENTATION = {
		Shapes.or(
				Shapes.box(0.28125, 0.015625, 0.4375, 0.71875, 0.140625, 0.5625)
		),
		Shapes.or(
				Shapes.box(0.28125, 0.015625, 0.34375, 0.71875, 0.140625, 0.46875),
				Shapes.box(0.281255, 0.015625, 0.53125, 0.71875, 0.140625, 0.65625)
		),
		Shapes.or(
				Shapes.box(0.28125, 0.015625, 0.53125, 0.71875, 0.140625, 0.65625),
				Shapes.box(0.28125, 0.015625, 0.34375, 0.71875, 0.140625, 0.46875),
				Shapes.box(0.28125, 0.165625, 0.4375, 0.71875, 0.290625, 0.5625)
		),
		Shapes.or(
				Shapes.box(0.28125, 0.015625, 0.3625, 0.71875, 0.140625, 0.4875),
				Shapes.box(0.28125, 0.165625, 0.3625, 0.71875, 0.290625, 0.4875),
				Shapes.box(0.28125, 0.015625, 0.5125, 0.71875, 0.140625, 0.6375),
				Shapes.box(0.28125, 0.165625, 0.5125, 0.71875, 0.290625, 0.6375)
		),
		Shapes.or(
				Shapes.box(0.28125, 0.015625, 0.3625, 0.71875, 0.140625, 0.4875),
				Shapes.box(0.28125, 0.165625, 0.3625, 0.71875, 0.290625, 0.4875),
				Shapes.box(0.28125, 0.0156258, 0.5125, 0.71875, 0.140625, 0.6375),
				Shapes.box(0.28125, 0.165625, 0.5125, 0.71875, 0.290625, 0.6375),
				Shapes.box(0.28125, 0.315625, 0.4375, 0.71875, 0.440625, 0.5625)
		),
	};

	static final VoxelShape[] IMPACT = {
		Block.box(6.5, 0, 6.5, 9.5, 3, 9.5),
		Shapes.or(Block.box(4.75, 0, 6.5, 7.75, 3, 9.5), Block.box(8.25, 0, 6.5, 11.25, 3, 9.5)),
		Shapes.or(Block.box(4.75, 0, 4.75, 7.75, 3, 7.75), Block.box(8.25, 0, 4.75, 11.25, 3, 7.75),
				Block.box(6.5, 0, 8.25, 9.5, 3, 11.25)),
		Shapes.or(Block.box(4.75, 0, 4.75, 7.75, 3, 7.75), Block.box(8.25, 0, 4.75, 11.25, 3, 7.75),
				Block.box(4.75, 0, 8.25, 7.75, 3, 11.25), Block.box(8.25, 0, 8.25, 11.25, 3, 11.25))
	};

	static final VoxelShape[] INFERNO = {
		Block.box(6.5, 0, 6.5, 9.5, 6, 9.5),
		Shapes.or(Block.box(4.75, 0, 6.5, 7.75, 6, 9.5), Block.box(8.25, 0, 6.5, 11.25, 6, 9.5)),
		Shapes.or(Block.box(4.75, 0, 4.75, 7.75, 6, 7.75), Block.box(8.25, 0, 4.75, 11.25, 6, 7.75),
				Block.box(6.5, 0, 8.25, 9.5, 6, 11.25))
	};

	static final VoxelShape[] NERVE = {
		Shapes.or(Block.box(7, 0, 7, 9, 2, 9), Block.box(7.5, 2, 7.5, 8.5, 6, 8.5)),
		Shapes.or(Block.box(5, 0, 5, 10, 2, 10), Block.box(8, 2, 8, 9, 6, 9)),
		Shapes.or(Block.box(5, 0, 5, 10, 4, 10), Block.box(8, 4, 8, 9, 6, 9))
	};

	private static final VoxelShape CRYO_PAIR = Shapes.or(cryoban(8, 0, 6.5), cryoban(8, 0, 9.5));
	private static final VoxelShape CRYO_TRIPLE = Shapes.or(CRYO_PAIR, cryoban(9.5, 0, 8));
	private static final VoxelShape CRYO_QUAD = Shapes.or(CRYO_TRIPLE, cryoban(6.5, 0, 8));
	static final VoxelShape[] CRYOBAN = {
		cryoban(8, 0, 8), CRYO_PAIR, CRYO_TRIPLE, CRYO_QUAD, Shapes.or(CRYO_QUAD, cryoban(8, 3, 8))
	};

	private static VoxelShape cryoban(double x, double y, double z)
	{
		return Shapes.or(Block.box(x - 1.42, y, z - 1.42, x + 1.42, y + 3, z + 1.42),
				Block.box(x - 0.5, y + 3, z - 0.5, x + 0.5, y + 7, z + 0.5));
	}

	private ChargeClusterShapes()
	{
	}
}
