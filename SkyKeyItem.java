package com.example.magicvillage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Set;

/** Travel between the Overworld and the Sky Realm. */
public class SkyKeyItem extends Item {
    public static final ResourceKey<Level> SKY = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(MagicVillage.MODID, "skyrealm"));

    public SkyKeyItem(Properties p) { super(p.stacksTo(1)); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            ServerLevel target = sp.level().getServer().getLevel(level.dimension() == SKY ? Level.OVERWORLD : SKY);
            if (target != null) {
                int x = sp.getBlockX(), z = sp.getBlockZ();
                target.getChunk(x >> 4, z >> 4); // generate before measuring height
                int y = target.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                if (y <= target.getMinY()) {
                    y = 101; // no island here: make a small platform
                    for (BlockPos p : BlockPos.betweenClosed(x - 2, 100, z - 2, x + 2, 100, z + 2)) {
                        target.setBlockAndUpdate(p, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
                    }
                }
                sp.teleportTo(target, x + 0.5, y, z + 0.5, Set.of(), sp.getYRot(), sp.getXRot(), true);
                sp.getCooldowns().addCooldown(stack, 100);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
