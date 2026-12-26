package com.example.magicvillage;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

import java.util.Set;

/** Sneak + use to bind a home point. Use to teleport there, even across worlds. */
public class RecallStoneItem extends Item {
    public RecallStoneItem(Properties p) { super(p.stacksTo(1)); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
            if (sp.isShiftKeyDown()) {
                tag.putDouble("x", sp.getX());
                tag.putDouble("y", sp.getY());
                tag.putDouble("z", sp.getZ());
                tag.putString("dim", level.dimension().identifier().toString());
                stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
                sp.sendSystemMessage(Component.literal("The stone remembers this place."));
            } else if (tag.contains("dim")) {
                ServerLevel target = sp.level().getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
                        Identifier.parse(tag.getStringOr("dim", "minecraft:overworld"))));
                if (target != null) {
                    sp.teleportTo(target, tag.getDoubleOr("x", 0), tag.getDoubleOr("y", 100), tag.getDoubleOr("z", 0),
                            Set.of(), sp.getYRot(), sp.getXRot(), true);
                    sp.getCooldowns().addCooldown(stack, 200);
                }
            } else {
                sp.sendSystemMessage(Component.literal("Sneak + use to bind the stone first."));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
