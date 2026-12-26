package com.example.magicvillage;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;

import java.util.function.Function;

public class MagicVillage implements ModInitializer {
    public static final String MODID = "magicvillage";

    public static final Item ESSENCE = item("magic_essence", Item::new);
    public static final Item GALE_STAFF = item("gale_staff", GaleStaffItem::new);
    public static final Item RECALL_STONE = item("recall_stone", RecallStoneItem::new);
    public static final Item SKY_KEY = item("sky_key", SkyKeyItem::new);
    public static final Block HARVESTER = harvester();

    /** Saved data for villagers (family) and players (friendship, quests). */
    public static final AttachmentType<CompoundTag> VILLAGER_DATA = AttachmentRegistry.create(id("villager"),
            b -> b.initializer(CompoundTag::new).persistent(CompoundTag.CODEC));
    public static final AttachmentType<CompoundTag> PLAYER_DATA = AttachmentRegistry.create(id("player"),
            b -> b.initializer(CompoundTag::new).persistent(CompoundTag.CODEC).copyOnDeath());

    private static Identifier id(String name) { return Identifier.fromNamespaceAndPath(MODID, name); }

    private static Item item(String name, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    private static Block harvester() {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id("arcane_harvester"));
        Block block = Registry.register(BuiltInRegistries.BLOCK, key, new HarvesterBlock(BlockBehaviour.Properties.of().setId(key)));
        item("arcane_harvester", p -> new BlockItem(block, p.useBlockDescriptionPrefix()));
        return block;
    }

    @Override
    public void onInitialize() {
        SocialEvents.register();
    }
}
