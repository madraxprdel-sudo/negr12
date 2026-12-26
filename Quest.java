package com.example.magicvillage;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;

public record Quest(int tier, boolean kill, String target, int count, String story, String reward, int rewardCount) {
    public static final Quest[] ALL = {
        new Quest(0, false, "minecraft:bread", 5, "My pantry is empty.", "minecraft:emerald", 3),
        new Quest(0, false, "minecraft:oak_log", 16, "My roof leaks. I need wood.", "minecraft:emerald", 4),
        new Quest(0, true, "minecraft:zombie", 5, "Groans keep me awake at night.", "magicvillage:magic_essence", 3),
        new Quest(0, false, "minecraft:poppy", 6, "I want to surprise someone with flowers.", "minecraft:cake", 1),
        new Quest(1, true, "minecraft:skeleton", 8, "Arrows hit my fence again!", "magicvillage:magic_essence", 5),
        new Quest(1, false, "minecraft:iron_ingot", 12, "The golem needs repairs.", "minecraft:emerald", 10),
        new Quest(1, false, "minecraft:cod", 8, "We are planning a family dinner.", "minecraft:golden_carrot", 8),
        new Quest(1, true, "minecraft:spider", 8, "Webs all over my cellar.", "minecraft:name_tag", 1),
        new Quest(2, false, "minecraft:amethyst_shard", 16, "I am studying old magic.", "magicvillage:magic_essence", 10),
        new Quest(2, true, "minecraft:creeper", 6, "A creeper blew up grandma's garden.", "minecraft:diamond", 3),
        new Quest(2, false, "magicvillage:magic_essence", 12, "The village ward is fading.", "magicvillage:recall_stone", 1),
        new Quest(3, true, "minecraft:enderman", 7, "Something watches us from the dark.", "magicvillage:sky_key", 1),
        new Quest(3, true, "minecraft:witch", 3, "A curse lies on our family.", "magicvillage:gale_staff", 1)
    };

    public static Item item(String id) { return BuiltInRegistries.ITEM.getValue(Identifier.parse(id)); }

    public String goal() {
        return (kill ? "Defeat " : "Bring ") + count + "x " + target.substring(target.indexOf(':') + 1).replace('_', ' ');
    }
}
