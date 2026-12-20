/*
 * This file is part of  Dungeons2.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
 *
 * Dungeons2 is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Dungeons2 is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Dungeons2.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.neo.dungeons2.test;

import mod.gottsch.neo.dungeons2.Dungeons;
import mod.gottsch.neo.dungeons2.core.block.DungeonsBlocks;
import mod.gottsch.neo.dungeons2.core.entity.DungeonsEntities;
import mod.gottsch.neo.dungeons2.core.entity.projectile.AnnihilationRay;
import mod.gottsch.neo.dungeons2.core.map.DungeonMaps;
import mod.gottsch.neo.dungeons2.core.map.FloorMapStamp;
import mod.gottsch.neo.dungeons2.core.world.BossRoomRegistry;
import mod.gottsch.neo.dungeons2.core.world.DungeonFloorIndex;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.ModLoader;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.gui.LoadingErrorScreen;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Checks Dungeons2's drawing by eye in a dev client. Screenshots go to {@code run/screenshots}, lines
 * marked {@code [clientcheck]} to {@code run/logs/latest.log}; then the client quits.
 *
 * <ul>
 *   <li>{@code gradlew runClient -Pclientcheck=true}: a flat world showing every item, mob,
 *       projectile, the Mining Chest, worn and held gear, and each dungeon biome's fog. Add
 *       {@code -PclientcheckOnly=items,mobs,gear,fog} to take only some of them.</li>
 *   <li>{@code gradlew runClient -Pworldcheck=<folder in run/saves>}: opens a saved world, reports its
 *       dungeons, photographs the boss rooms and floors, then saves and quits. Use a copy.</li>
 * </ul>
 *
 * @author Mark Gottschling on 12/18/2026
 */
@EventBusSubscriber(modid = Dungeons.MOD_ID, value = Dist.CLIENT)
public final class ClientCheck {
    private static final boolean ON = Boolean.getBoolean("dungeons2.clientcheck");
    private static final String SAVED = System.getProperty("dungeons2.worldcheck", "");
    private static final String WORLD = "d2check";
    /** the flat world's surface: the player stands at y -60 */
    private static final int Y = -60;

    private static final List<Step> STEPS = new ArrayList<>();
    private static boolean started;
    private static boolean planned;
    private static int start = -1;
    private static int next = 60;
    private static int index;
    private static boolean leaving;
    private static String lastScreen = "";
    private static int leavingTicks;

    /** an action, and how many server ticks to wait after it before the next step */
    private record Step(int delay, Consumer<Minecraft> action) { }

    private ClientCheck() { }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!ON && SAVED.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        // before the in-world guard: once the world is left there is no player
        if (leaving) {
            if (++leavingTicks > 40) {
                mc.stop();
            }
            return;
        }
        String open = mc.screen == null ? "none" : mc.screen.getClass().getName();
        if (!open.equals(lastScreen)) {
            lastScreen = open;
            Dungeons.LOGGER.info("[clientcheck] screen {}", open);
        }
        if (mc.screen instanceof LoadingErrorScreen screen) {
            // warnings (another mod's old logo setting) only need a click; an error stops the check here
            ModLoader.getLoadingIssues().forEach(issue -> Dungeons.LOGGER.info("[clientcheck] loading issue: {}", issue));
            if (ModLoader.hasErrors()) {
                Dungeons.LOGGER.error("[clientcheck] FAIL the mods did not load");
                mc.stop();
            } else {
                ((Runnable) field(LoadingErrorScreen.class, "nextScreenTask", screen)).run();
            }
            return;
        }
        if (!started) {
            if (mc.screen instanceof TitleScreen) {
                started = true;
                // a single-player server pauses whenever the window loses focus
                mc.options.pauseOnLostFocus = false;
                mc.getWindow().setWindowed(1600, 900);
                if (SAVED.isEmpty()) {
                    planLooks();
                    createWorld(mc);
                } else {
                    mc.createWorldOpenFlows().openWorld(SAVED,
                            () -> Dungeons.LOGGER.error("[clientcheck] FAIL could not open {}", SAVED));
                }
            }
            return;
        }
        if (mc.screen instanceof BackupConfirmScreen screen) {
            ((BackupConfirmScreen.Listener) field(BackupConfirmScreen.class, "onProceed", screen)).proceed(false, false);
            return;
        }
        if (mc.screen instanceof ConfirmScreen screen) {
            Dungeons.LOGGER.info("[clientcheck] answering yes to: {}", screen.getTitle().getString());
            ((it.unimi.dsi.fastutil.booleans.BooleanConsumer) field(ConfirmScreen.class, "callback", screen)).accept(true);
            return;
        }
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        // the server's ticks, not the client's: a client catching up runs several at once
        int ticks = mc.getSingleplayerServer().getTickCount();
        if (start < 0) {
            start = ticks;
        }
        if (ticks - start < next) {
            return;
        }
        if (!SAVED.isEmpty() && !planned) {
            planned = true;
            planWorld(mc);
        }
        if (index >= STEPS.size()) {
            Dungeons.LOGGER.info("[clientcheck] done");
            leaving = true;
            // leaving saves the world in 26.1's form, for a second run to read back
            mc.disconnectFromWorld(Component.literal("check done"));
            return;
        }
        Step step = STEPS.get(index++);
        next = ticks - start + step.delay();
        step.action().accept(mc);
    }

    /* ---------------------------------------------------------------- the looks */

    private static void planLooks() {
        step(20, mc -> {
            mc.options.hideGui = true;
            for (String rule : List.of("spawn_mobs", "advance_time", "advance_weather")) {
                command(mc, "gamerule " + rule + " false");
            }
            reset(mc);
        });
        if (wanted("items")) {
            planItems();
        }
        if (wanted("mobs")) {
            planMobs();
        }
        if (wanted("gear")) {
            planGear();
        }
        if (wanted("fog")) {
            planFog();
        }
    }

    private static boolean wanted(String part) {
        String only = System.getProperty("dungeons2.clientcheck.only", "");
        return only.isEmpty() || List.of(only.split(",")).contains(part);
    }

    private static void planItems() {
        step(10, mc -> mc.setScreen(new ItemSheet(items(false))));
        step(10, mc -> shoot(mc, "items"));
        step(10, mc -> mc.setScreen(new ItemSheet(items(true))));
        step(10, mc -> shoot(mc, "eggs"));
        step(5, mc -> mc.setScreen(null));
    }

    /** every mob, four at a time; the Grave Zombie starts burrowed, so it can't be seen */
    private static void planMobs() {
        List<EntityType<?>> mobs = BuiltInRegistries.ENTITY_TYPE.stream()
                .filter(t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).getNamespace().equals(Dungeons.MOD_ID))
                .filter(t -> t.getCategory() != MobCategory.MISC).toList();
        for (int i = 0; i < mobs.size(); i += 4) {
            List<EntityType<?>> group = mobs.subList(i, Math.min(i + 4, mobs.size()));
            String name = "mobs_" + String.format("%02d", i / 4);
            step(20, mc -> {
                reset(mc);
                Dungeons.LOGGER.info("[clientcheck] {}: {}", name, group.stream().map(EntityType::toShortString).toList());
                for (int n = 0; n < group.size(); n++) {
                    float big = Math.max(group.get(n).getWidth(), group.get(n).getHeight());
                    spawn(mc, group.get(n), 5.0 - n * 3.0, Y, 6.5 + (big > 3 ? 5 : 0), 180F);
                }
            });
            step(5, mc -> shoot(mc, name));
        }

    }

    private static void planGear() {
        // the Mining Chest, all four ways, closed and then open
        step(20, mc -> {
            reset(mc);
            String[] ways = {"north", "south", "east", "west"};
            for (int n = 0; n < 4; n++) {
                command(mc, "setblock " + (3 - n * 2) + " " + Y + " 4 dungeons2:mining_chest[facing=" + ways[n] + "]");
            }
        });
        step(5, mc -> shoot(mc, "chest_closed"));
        step(20, mc -> onServer(mc, player -> {
            for (int n = 0; n < 4; n++) {
                player.level().blockEvent(new BlockPos(3 - n * 2, Y, 4), DungeonsBlocks.MINING_CHEST.get(), 1, 1);
            }
        }));
        step(5, mc -> shoot(mc, "chest_open"));
        step(5, mc -> command(mc, "fill -8 " + Y + " 2 8 " + Y + " 6 air"));

        // the thrown lumps, hung still in the air
        step(10, mc -> {
            reset(mc);
            for (int n = 0; n < 4; n++) {
                command(mc, "summon dungeons2:" + BuiltInRegistries.ENTITY_TYPE.getKey(DungeonsEntities.BOULDER_ENTITY.get()).getPath()
                        + " " + (3.5 - n * 2) + " " + (Y + 2) + " 5.5 {NoGravity:1b}");
                command(mc, "summon dungeons2:" + BuiltInRegistries.ENTITY_TYPE.getKey(DungeonsEntities.SMASH_SHARD_ENTITY.get()).getPath()
                        + " " + (1.5 - n * 0.7) + " " + (Y + 1.2) + " 2.5 {NoGravity:1b}");
            }
        });
        step(1, mc -> shoot(mc, "projectiles"));

        // the Annihilation Ray, from the side
        step(10, mc -> {
            reset(mc);
            spawn(mc, BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.fromNamespaceAndPath(Dungeons.MOD_ID, "beholder")), 5.0, Y + 1, 8.5, 90F);
        });
        step(10, mc -> onServer(mc, player -> player.level().getAllEntities().forEach(e -> {
            if (e instanceof Mob mob) {
                boolean lit = AnnihilationRay.fire(mob, new Vec3(-1, 0, 0), AnnihilationRay.Mode.values()[0]);
                Dungeons.LOGGER.info("[clientcheck] ray lit: {}", lit);
            }
        })));
        step(5, mc -> shoot(mc, "ray_1"));
        step(5, mc -> shoot(mc, "ray_2"));

        // worn boots and the shield, then the shield raised, the compass and the Dungeon Map in hand
        step(20, mc -> {
            reset(mc);
            command(mc, "summon armor_stand 1.5 " + Y + " 3.0 {ShowArms:1b,Rotation:[180f,0f],equipment:{"
                    + "feet:{id:\"dungeons2:boots_of_shock_absorption\"},mainhand:{id:\"dungeons2:minotaur_axe\"},"
                    + "offhand:{id:\"dungeons2:mirror_shield\"}}}");
            command(mc, "summon armor_stand -1.0 " + Y + " 3.0 {ShowArms:1b,Rotation:[0f,0f],equipment:{"
                    + "mainhand:{id:\"dungeons2:orc_warlord_cleaver\"},offhand:{id:\"dungeons2:mirror_shield\"}}}");
        });
        step(5, mc -> shoot(mc, "worn"));
        // hiding the HUD hides the hand as well
        step(20, mc -> {
            reset(mc);
            mc.options.hideGui = false;
            command(mc, "item replace entity @s weapon.offhand with dungeons2:mirror_shield");
            command(mc, "item replace entity @s weapon.mainhand with dungeons2:dungeon_compass");
        });
        step(5, mc -> shoot(mc, "hand_shield"));
        step(15, mc -> {
            command(mc, "item replace entity @s weapon.mainhand with air");
            mc.options.keyUse.setDown(true);
        });
        step(5, mc -> {
            Dungeons.LOGGER.info("[clientcheck] shield raised: {}", mc.player.isBlocking());
            shoot(mc, "hand_shield_up");
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        });
        step(5, mc -> shoot(mc, "third_shield_up"));
        step(5, mc -> {
            mc.options.keyUse.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        step(20, mc -> {
            command(mc, "item replace entity @s weapon.offhand with air");
            onServer(mc, player -> player.getInventory().setItem(player.getInventory().getSelectedSlot(), map(player.level())));
        });
        step(5, mc -> shoot(mc, "hand_map"));

    }

    /** each dungeon biome's fog, over the same scene, after the dark has had time to ease in */
    private static void planFog() {
        step(0, mc -> mc.options.hideGui = true);
        for (String biome : List.of("minecraft:plains", "dungeons2:stone_halls", "dungeons2:mud_crypts",
                "dungeons2:deep_vaults", "dungeons2:flooded_cistern", "dungeons2:molten_halls")) {
            step(120, mc -> {
                reset(mc);
                command(mc, "effect clear @s");
                command(mc, "time set noon");
                for (int z = 5; z <= 45; z += 8) {
                    command(mc, "fill -3 " + Y + " " + z + " -3 " + (Y + 4) + " " + z + " stone_bricks");
                    command(mc, "setblock 2 " + Y + " " + z + " lantern");
                }
                // in pieces: fillbiome has a limit on the volume it changes
                for (int x = -48; x < 48; x += 32) {
                    for (int z = -48; z < 80; z += 32) {
                        command(mc, "fillbiome " + x + " " + (Y - 4) + " " + z + " " + (x + 31) + " " + (Y + 15) + " " + (z + 31) + " " + biome);
                    }
                }
            });
            step(5, mc -> {
                Dungeons.LOGGER.info("[clientcheck] camera biome {}", mc.level.getBiome(mc.player.blockPosition()).getRegisteredName());
                shoot(mc, "fog_" + biome.substring(biome.indexOf(':') + 1));
            });
        }
    }

    /* ---------------------------------------------------------------- a saved world */

    private static void planWorld(Minecraft mc) {
        mc.options.hideGui = true;
        MinecraftServer server = mc.getSingleplayerServer();
        ServerLevel level = server.overworld();
        BossRoomRegistry bosses = BossRoomRegistry.get(level);
        DungeonFloorIndex floors = DungeonFloorIndex.get(level);
        Dungeons.LOGGER.info("[clientcheck] boss rooms {}, floors {}", bosses.size(), floors.size());
        var rooms = bosses.save(new net.minecraft.nbt.CompoundTag(), null);
        var stamps = floors.save(new net.minecraft.nbt.CompoundTag(), null).getListOrEmpty("floors");
        Dungeons.LOGGER.info("[clientcheck] saved rooms {} floors {}", rooms, stamps);
        step(5, m -> {
            onServer(m, player -> {
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);
                    if (!stack.isEmpty()) {
                        Dungeons.LOGGER.info("[clientcheck] inventory {}: {} {} map={}", slot, stack, stack.getHoverName().getString(),
                                DungeonMaps.stampOf(stack));
                    }
                }
            });
            m.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(m.player));
        });
        step(5, m -> shoot(m, "world_inventory"));
        step(5, m -> {
            m.setScreen(null);
            command(m, "gamemode creative");
            // frozen, not Peaceful, which would delete the world's mobs
            command(m, "tick freeze");
        });
        var boxes = rooms.getListOrEmpty("rooms");
        for (int i = 0; i < boxes.size(); i++) {
            int[] b = boxes.getIntArray(i).orElseThrow();
            look(mc, "world_boss_" + i, (b[0] + b[3]) / 2, b[1] + 3, (b[2] + b[5]) / 2);
            step(5, m -> onServer(m, player -> tally(player.level(), "boss room", b)));
        }
        for (int i = 0; i < stamps.size(); i++) {
            FloorMapStamp stamp = FloorMapStamp.load(stamps.getCompoundOrEmpty(i));
            look(mc, "world_floor_" + i, stamp.centerX(), stamp.floorY() + 2, stamp.centerZ());
            step(5, m -> onServer(m, player -> tally(player.level(), "floor " + stamp.floorIndex(), new int[]{
                    stamp.minX(), stamp.floorY() - 4, stamp.minZ(), stamp.maxX(), stamp.floorY() + 12, stamp.maxZ()})));
        }
        if (Boolean.getBoolean("dungeons2.worldcheck.generate")) {
            planGenerate();
        }
    }

    /** {@code -PworldcheckGenerate=true}: builds a new two-floor dungeon far away and photographs it */
    private static void planGenerate() {
        step(200, m -> {
            command(m, "gamemode spectator");
            command(m, "effect give @s night_vision infinite 0 true");
            command(m, "tp @s 4000 120 4000");
            command(m, "forceload add 3904 3904 4128 4128");
        });
        int[] before = {0};
        step(100, m -> {
            before[0] = DungeonFloorIndex.get(m.getSingleplayerServer().overworld()).size();
            command(m, "d2-generate 4000 60 4000 small 2");
        });
        step(5, m -> {
            var floors = DungeonFloorIndex.get(m.getSingleplayerServer().overworld())
                    .save(new net.minecraft.nbt.CompoundTag(), null).getListOrEmpty("floors");
            Dungeons.LOGGER.info("[clientcheck] floors before {} after {}", before[0], floors.size());
            if (floors.size() <= before[0]) {
                Dungeons.LOGGER.error("[clientcheck] FAIL no dungeon was generated");
            }
            for (int i = before[0]; i < floors.size(); i++) {
                FloorMapStamp stamp = FloorMapStamp.load(floors.getCompoundOrEmpty(i));
                look(m, "new_floor_" + i, stamp.centerX(), stamp.floorY() + 2, stamp.centerZ());
                // from above, with the roof cut away
                step(40, n -> {
                    command(n, "fill " + stamp.minX() + " " + (stamp.floorY() + 3) + " " + stamp.minZ() + " " + stamp.maxX()
                            + " " + (stamp.floorY() + 7) + " " + stamp.maxZ() + " air");
                    command(n, "tp @s " + stamp.centerX() + " " + (stamp.floorY() + 7) + " " + stamp.minZ() + " 0 35");
                });
                step(5, n -> shoot(n, "new_floor_" + stamp.floorIndex() + "_cut"));
                step(5, n -> onServer(n, player -> tally(player.level(), "new floor " + stamp.floorIndex(), new int[]{
                        stamp.minX(), stamp.floorY() - 1, stamp.minZ(), stamp.maxX(), stamp.floorY() + 2, stamp.maxZ()})));
            }
        });
    }

    /** goes there (loading the chunks around), with and without night vision */
    private static void look(Minecraft mc, String name, int x, int y, int z) {
        step(100, m -> {
            command(m, "gamemode spectator");
            command(m, "effect give @s night_vision infinite 0 true");
            command(m, "tp @s " + x + " " + y + " " + z + " 0 10");
        });
        step(5, m -> shoot(m, name + "_a"));
        step(20, m -> command(m, "tp @s " + x + " " + y + " " + z + " 120 15"));
        step(5, m -> shoot(m, name + "_b"));
    }

    /** every modded block, block entity and entity in a box, counted, so two runs can be compared */
    private static void tally(ServerLevel level, String name, int[] b) {
        Map<String, Integer> counts = new TreeMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(b[0], b[1], b[2], b[3], b[4], b[5])) {
            String id = BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).toString();
            counts.merge(id, 1, Integer::sum);
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
                counts.merge("BE " + BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType())
                        + " " + be.saveCustomOnly(level.registryAccess()).getStringOr("LootTable", ""), 1, Integer::sum);
            }
        }
        Dungeons.LOGGER.info("[clientcheck] tally {}: {}", name, counts);
    }

    /* ---------------------------------------------------------------- helpers */

    private static void step(int delay, Consumer<Minecraft> action) {
        STEPS.add(new Step(delay, action));
    }

    private static List<ItemStack> items(boolean eggs) {
        List<ItemStack> stacks = new ArrayList<>();
        BuiltInRegistries.ITEM.stream()
                .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(Dungeons.MOD_ID))
                .filter(item -> item instanceof SpawnEggItem == eggs)
                .forEach(item -> stacks.add(new ItemStack(item)));
        if (!eggs) {
            stacks.add(new ItemStack(Items.FILLED_MAP));
            ItemStack map = new ItemStack(Items.FILLED_MAP);
            stamp(map);
            stacks.add(map);
        }
        return stacks;
    }

    /** marks a filled map as a Dungeon Map, as {@link DungeonMaps} does */
    private static void stamp(ItemStack map) {
        net.minecraft.nbt.CompoundTag tag = new net.minecraft.nbt.CompoundTag();
        tag.put(DungeonMaps.TAG, new FloorMapStamp(0, Y, -20, -20, 20, 20, new int[]{0, 0, 4, 4}).save());
        map.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
    }

    private static ItemStack map(ServerLevel level) {
        return DungeonMaps.create(level, new FloorMapStamp(0, Y, -20, -20, 20, 20, new int[]{0, 0, 4, 4}));
    }

    /** clears everything and puts the player back at the start, looking down the +z axis, at night */
    private static void reset(Minecraft mc) {
        onServer(mc, player -> {
            List<Entity> others = new ArrayList<>();
            player.level().getAllEntities().forEach(entity -> {
                if (!(entity instanceof ServerPlayer)) {
                    others.add(entity);
                }
            });
            others.forEach(Entity::discard);
        });
        command(mc, "gamemode creative");
        command(mc, "time set midnight");
        command(mc, "effect give @s night_vision infinite 0 true");
        command(mc, "tp @s 0.5 " + Y + " 0.5 0 8");
    }

    private static void spawn(Minecraft mc, EntityType<?> type, double x, double y, double z, float yaw) {
        onServer(mc, player -> {
            // turned before it joins the world, or the client turns the body over about 25 ticks
            Entity entity = type.spawn(player.level(), e -> {
                e.snapTo(x, y, z, yaw, 0F);
                if (e instanceof Mob mob) {
                    mob.setYHeadRot(yaw);
                    mob.setYBodyRot(yaw);
                    mob.setPersistenceRequired();
                    mob.setNoAi(true);
                }
            }, BlockPos.containing(x, y, z), EntitySpawnReason.SPAWN_ITEM_USE, false, false);
            if (entity == null) {
                Dungeons.LOGGER.error("[clientcheck] FAIL spawn {}", type.toShortString());
            }
        });
    }

    private static void onServer(Minecraft mc, Consumer<ServerPlayer> action) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void command(Minecraft mc, String command) {
        onServer(mc, player -> {
            var commands = mc.getSingleplayerServer().getCommands();
            var source = player.createCommandSourceStack()
                    .withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER).withSuppressedOutput();
            // output is suppressed, so a command that doesn't parse would fail unseen
            var parse = commands.getDispatcher().parse(command, source);
            if (parse.getReader().canRead() || !parse.getExceptions().isEmpty()) {
                Dungeons.LOGGER.error("[clientcheck] FAIL command doesn't parse: {}", command);
            }
            commands.performPrefixedCommand(source, command);
        });
    }

    private static void shoot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "d2_" + name + ".png", mc.getMainRenderTarget(), 1,
                message -> Dungeons.LOGGER.info("[clientcheck] {}", message.getString()));
    }

    private static Object field(Class<?> owner, String name, Object on) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field.get(on);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(name, e);
        }
    }

    private static void createWorld(Minecraft mc) {
        Path old = mc.getLevelSource().getBaseDir().resolve(WORLD);
        if (Files.exists(old)) {
            try (Stream<Path> files = Files.walk(old)) {
                files.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            } catch (IOException e) {
                Dungeons.LOGGER.warn("[clientcheck] can't delete the old world", e);
            }
        }
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, SelectWorldScreen.TEST_OPTIONS,
                WorldPresets::createFlatWorldDimensions, mc.screen);
    }

    /** items in a grid, three times their inventory size, each with its name */
    private static final class ItemSheet extends Screen {
        private final List<ItemStack> stacks;

        private ItemSheet(List<ItemStack> stacks) {
            super(Component.literal("items"));
            this.stacks = stacks;
        }

        /** The steps are counted in server ticks, which stop while the game is paused. */
        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            graphics.fill(0, 0, width, height, 0xFF8B8B8B);
            int columns = 9;
            int cell = width / columns;
            for (int i = 0; i < stacks.size(); i++) {
                int x = i % columns * cell + 6;
                int y = i / columns * 42 + 6;
                graphics.pose().pushMatrix();
                graphics.pose().translate(x, y);
                graphics.pose().scale(1.6F, 1.6F);
                graphics.item(stacks.get(i), 0, 0);
                graphics.pose().popMatrix();
                String name = stacks.get(i).getHoverName().getString().replace(" Spawn Egg", "");
                graphics.text(font, font.plainSubstrByWidth(name, cell - 4), x - 4, y + 28, 0xFFFFFFFF, false);
            }
        }
    }
}
