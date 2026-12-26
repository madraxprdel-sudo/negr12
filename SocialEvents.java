package com.example.magicvillage;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class SocialEvents {
    private static final String[] FIRST = {"Anna","Bruno","Clara","Dorian","Elsa","Felix","Greta","Hugo","Ivy","Jonas","Klara","Milo","Nora","Otto","Petra","Rolf"};
    private static final String[] LAST = {"Baker","Stone","Willow","Ashford","Miller","Thorn","Brook","Hollow"};
    private static final String[] TALK = {
        "Nice weather, as long as the creepers stay away.",
        "{kin} snores so loudly the golem complains.",
        "Don't tell {kin}, but I burned the bread again.",
        "I dreamed of islands floating in the sky.",
        "{other} still owes me two carrots.",
        "{kin} and I argued about whose turn it is to farm.",
        "They say magic essence lingers where monsters fall."
    };

    // ---------- data ----------
    public static void register() {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            // normal click stays vanilla trading; sneak + click opens the talk menu
            if (!(entity instanceof Villager v) || hand != InteractionHand.MAIN_HAND
                    || !player.isShiftKeyDown() || player.isSpectator()) return InteractionResult.PASS;
            if (player instanceof ServerPlayer sp) {
                ensureFamily(v);
                nearby(v, 48).forEach(SocialEvents::ensureFamily);
                menu(sp, v);
            }
            return InteractionResult.SUCCESS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> commands(dispatcher));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            onDeath(entity, source);
            onDrops(entity, source);
        });
    }

    private static CompoundTag playerData(Player p) {
        return p.getAttachedOrCreate(MagicVillage.PLAYER_DATA);
    }

    private static String family(Villager v) { return v.getAttachedOrCreate(MagicVillage.VILLAGER_DATA).getStringOr("mv_family", ""); }

    /** Personal friendship minus the grudge held by the whole family. */
    private static int score(Player p, Villager v) {
        CompoundTag d = playerData(p);
        return d.getIntOr("rep_" + v.getStringUUID(), 0) - d.getIntOr("grudge_" + family(v), 0);
    }

    private static void addRep(Player p, Villager v, int amount) {
        String key = "rep_" + v.getStringUUID();
        CompoundTag d = playerData(p);
        d.putInt(key, Math.min(100, d.getIntOr(key, 0) + amount));
    }

    private static int tier(int score) { return score >= 80 ? 3 : score >= 40 ? 2 : score >= 15 ? 1 : 0; }

    private static List<Villager> nearby(Villager v, double range) {
        return v.level().getEntitiesOfClass(Villager.class, v.getBoundingBox().inflate(range), o -> o != v && o.isAlive());
    }

    /** Join a nearby family with room (max 4), otherwise found a new one. */
    private static void ensureFamily(Villager v) {
        CompoundTag d = v.getAttachedOrCreate(MagicVillage.VILLAGER_DATA);
        if (d.contains("mv_family")) return;
        List<Villager> near = nearby(v, 24);
        String fam = null;
        for (Villager o : near) {
            String f = family(o);
            if (!f.isEmpty() && near.stream().filter(x -> family(x).equals(f)).count() < 4) { fam = f; break; }
        }
        if (fam == null) fam = LAST[v.getRandom().nextInt(LAST.length)] + "#" + v.getRandom().nextInt(100000);
        d.putString("mv_family", fam);
        if (!v.hasCustomName()) {
            v.setCustomName(Component.literal(FIRST[v.getRandom().nextInt(FIRST.length)] + " " + fam.substring(0, fam.indexOf('#'))));
        }
    }

    // ---------- talking ----------
    private static MutableComponent button(String label, Villager v, String action) {
        return Component.literal("[" + label + "] ").withStyle(s -> s.withColor(0x55FFFF)
                .withClickEvent(new ClickEvent.RunCommand("/mv " + v.getStringUUID() + " " + action)));
    }

    private static void say(ServerPlayer p, Villager v, String text) {
        p.sendSystemMessage(Component.literal("<" + v.getName().getString() + "> " + text));
    }

    private static void menu(ServerPlayer p, Villager v) {
        int s = score(p, v);
        String mood = s <= -20 ? "Hostile" : s < 0 ? "Wary" : new String[]{"Stranger", "Acquaintance", "Friend", "Best friend"}[tier(s)];
        say(p, v, s <= -20 ? "You hurt my family. Stay away." : "Yes?");
        p.sendSystemMessage(Component.literal(mood + " (" + s + ")"));
        p.sendSystemMessage(button("Chat", v, "chat").append(button("Quest", v, "quest")).append(button("Turn in", v, "turnin"))
                .append(button("Give held item", v, "gift")).append(button("Friend trade", v, "trade")).append(button("Family", v, "family")));
    }

    private static void commands(com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mv")
                .then(Commands.argument("villager", UuidArgument.uuid())
                .then(Commands.argument("action", StringArgumentType.word()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    ServerLevel level = p.level();
                    if (level.getEntity(UuidArgument.getUuid(c, "villager")) instanceof Villager v && v.isAlive() && p.distanceTo(v) < 8) {
                        ensureFamily(v);
                        act(p, v, StringArgumentType.getString(c, "action"));
                    }
                    return 1;
                }))));
    }

    private static void act(ServerPlayer p, Villager v, String action) {
        CompoundTag d = playerData(p);
        String id = v.getStringUUID();
        String questKey = "q_" + id;
        long day = p.level().getGameTime() / 24000L + 1;
        int s = score(p, v);
        List<Villager> near = nearby(v, 48);
        List<Villager> kin = near.stream().filter(o -> family(o).equals(family(v))).toList();

        if (action.equals("family")) {
            say(p, v, kin.isEmpty() ? "I have no family nearby." : "My family: "
                    + String.join(", ", kin.stream().map(o -> o.getName().getString()).toList()));
            return;
        }
        if (s <= -20 && !action.equals("gift")) { say(p, v, "I have nothing for you."); return; }

        switch (action) {
            case "chat" -> {
                List<Villager> others = near.stream().filter(o -> !kin.contains(o)).toList();
                String kinName = kin.isEmpty() ? "My cousin" : kin.get(v.getRandom().nextInt(kin.size())).getName().getString();
                String other = others.isEmpty() ? "The mayor" : others.get(v.getRandom().nextInt(others.size())).getName().getString();
                say(p, v, TALK[v.getRandom().nextInt(TALK.length)].replace("{kin}", kinName).replace("{other}", other));
                if (d.getLongOr("chat_" + id, 0L) != day) { d.putLong("chat_" + id, day); addRep(p, v, 2); }
            }
            case "gift" -> {
                ItemStack held = p.getMainHandItem();
                boolean liked = held.is(Items.EMERALD) || held.is(Items.BREAD) || held.is(Items.CAKE)
                        || held.is(Items.POPPY) || held.is(Items.DIAMOND);
                if (!liked) { say(p, v, "Hmm, no thanks. I like flowers, bread, cake and shiny things."); return; }
                if (d.getLongOr("gift_" + id, 0L) == day) { say(p, v, "You already gave me something today."); return; }
                d.putLong("gift_" + id, day);
                held.shrink(1);
                // gifts also slowly heal a family grudge
                String g = "grudge_" + family(v);
                if (d.getIntOr(g, 0) > 0) d.putInt(g, Math.max(0, d.getIntOr(g, 0) - 3));
                else addRep(p, v, 5);
                say(p, v, "For me? Thank you!");
            }
            case "quest" -> {
                if (!d.contains(questKey)) {
                    if (d.keySet().stream().filter(k -> k.startsWith("q_")).count() >= 3) {
                        say(p, v, "You look busy. Finish your other tasks first (max 3)."); return;
                    }
                    List<Integer> open = new ArrayList<>();
                    for (int i = 0; i < Quest.ALL.length; i++) if (Quest.ALL[i].tier() <= tier(s)) open.add(i);
                    CompoundTag q = new CompoundTag();
                    q.putInt("id", open.get(v.getRandom().nextInt(open.size())));
                    d.put(questKey, q);
                }
                CompoundTag q = d.getCompoundOrEmpty(questKey);
                Quest quest = Quest.ALL[q.getIntOr("id", 0)];
                say(p, v, quest.story() + " " + quest.goal() + (quest.kill() ? " (" + q.getIntOr("done", 0) + " done)" : ""));
            }
            case "turnin" -> {
                if (!d.contains(questKey)) { say(p, v, "I haven't asked you for anything."); return; }
                CompoundTag q = d.getCompoundOrEmpty(questKey);
                Quest quest = Quest.ALL[q.getIntOr("id", 0)];
                if (quest.kill()) {
                    if (q.getIntOr("done", 0) < quest.count()) { say(p, v, "Not finished yet."); return; }
                } else if (!take(p, Quest.item(quest.target()), quest.count())) {
                    say(p, v, "You don't have enough yet."); return;
                }
                give(p, new ItemStack(Quest.item(quest.reward()), quest.rewardCount()));
                d.remove(questKey);
                addRep(p, v, 10 + 3 * quest.tier());
                for (Villager o : kin) addRep(p, o, 3); // word spreads in the family
                say(p, v, "Wonderful! My family will hear about this.");
            }
            case "trade" -> {
                if (tier(s) < 2) { say(p, v, "That's something I only offer friends (40+)."); return; }
                boolean best = tier(s) == 3;
                Item out = best ? MagicVillage.SKY_KEY : Items.ENDER_PEARL;
                if (!take(p, Items.EMERALD, best ? 24 : 6)) { say(p, v, "I need " + (best ? 24 : 6) + " emeralds."); return; }
                give(p, new ItemStack(out));
                say(p, v, "Only for you.");
            }
            default -> { }
        }
    }

    private static boolean take(Player p, Item item, int count) {
        if (p.getInventory().countItem(item) < count) return false;
        p.getInventory().clearOrCountMatchingItems(st -> st.is(item), count, p.inventoryMenu.getCraftSlots());
        return true;
    }

    private static void give(Player p, ItemStack stack) {
        if (!p.getInventory().add(stack)) p.drop(stack, false);
    }

    // ---------- consequences ----------
    private static void onDeath(LivingEntity entity, DamageSource source) {
        if (!(source.getEntity() instanceof ServerPlayer p)) return;
        CompoundTag d = playerData(p);
        if (entity instanceof Villager victim) {
            ensureFamily(victim);
            nearby(victim, 48).forEach(SocialEvents::ensureFamily);
            String g = "grudge_" + family(victim);
            d.putInt(g, d.getIntOr(g, 0) + 60);
            d.remove("q_" + victim.getStringUUID());
            for (Villager o : nearby(victim, 48)) {
                if (!family(o).equals(family(victim))) addRep(p, o, -15);
            }
            p.sendSystemMessage(Component.literal("The family of " + victim.getName().getString() + " will remember this."));
            return;
        }
        String type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        for (String key : d.keySet()) {
            if (!key.startsWith("q_")) continue;
            CompoundTag q = d.getCompoundOrEmpty(key);
            Quest quest = Quest.ALL[q.getIntOr("id", 0)];
            if (quest.kill() && quest.target().equals(type) && q.getIntOr("done", 0) < quest.count()) {
                q.putInt("done", q.getIntOr("done", 0) + 1);
                p.sendSystemMessage(Component.literal(quest.goal() + ": " + q.getIntOr("done", 0) + "/" + quest.count()));
            }
        }
    }

    private static void onDrops(LivingEntity mob, DamageSource source) {
        if (mob instanceof Enemy && source.getEntity() instanceof Player && mob.getRandom().nextFloat() < 0.35f) {
            mob.level().addFreshEntity(new ItemEntity(mob.level(), mob.getX(), mob.getY(), mob.getZ(),
                    new ItemStack(MagicVillage.ESSENCE)));
        }
    }
}
