package com.example.magicvillage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Automation: harvests and replants ripe crops in a 9x9 area; fills a chest placed on top. */
public class HarvesterBlock extends Block {
    public HarvesterBlock(Properties p) { super(p.strength(2.0F, 6.0F).requiresCorrectToolForDrops()); }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        level.scheduleTick(pos, this, 40);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, 40);
        if (level.hasNeighborSignal(pos)) return; // redstone turns it off
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, 0, -4), pos.offset(4, 1, 4))) {
            BlockState crop = level.getBlockState(p);
            if (crop.getBlock() instanceof CropBlock c && c.isMaxAge(crop)) {
                Container chest = HopperBlockEntity.getContainerAt(level, pos.above());
                for (ItemStack drop : Block.getDrops(crop, level, p, null)) {
                    ItemStack rest = chest == null ? drop : HopperBlockEntity.addItem(null, chest, drop, Direction.DOWN);
                    if (!rest.isEmpty()) Block.popResource(level, p, rest);
                }
                level.setBlockAndUpdate(p, c.getStateForAge(0));
                return; // one crop per cycle
            }
        }
    }
}
