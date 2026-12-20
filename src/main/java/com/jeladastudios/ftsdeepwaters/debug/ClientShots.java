package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.dive.Gas;
import com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
import com.jeladastudios.ftsdeepwaters.registry.ModBlocks;
import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A run of scenes for checking the look of the mod by eye, when the environment has DEEPWATERS_SHOTS set to a folder:
 * each scene places the player, waits for the world and the particles, takes a screenshot, and the game closes.
 */
public final class ClientShots {
    record Scene(String name, int ticks, Runnable setUp, Runnable everyTick) {
    }

    static final List<Scene> SCENES = new ArrayList<>();
    private static int index = -1;
    private static boolean ready;
    private static int waited;
    private static int timer;
    private static int started;
    static BlockPos shallow, mid, abyss, land;

    private ClientShots() {
    }

    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ClientShots::onClientTick);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(Cinema::onRenderTick);
    }

    public static void onClientTick(net.neoforged.neoforge.client.event.ClientTickEvent.Post event) {
        String dir = System.getenv("DEEPWATERS_SHOTS");
        Minecraft mc = Minecraft.getInstance();
        if (dir == null) return;
        // A world from a data pack's preset asks before it loads; the run answers "load without a backup".
        if (mc.screen != null) {
            for (var child : mc.screen.children()) {
                if (child instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                        && (t.getKey().equals("selectWorld.backupJoinSkipButton") || t.getKey().equals("gui.proceed"))) {
                    b.onPress();
                    return;
                }
            }
        }
        if (mc.player == null || mc.getSingleplayerServer() == null) return;
        // A player saved dead (or killed by a scene) comes back before the next shot.
        if (mc.player.isDeadOrDying() && mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen) { mc.player.respawn(); mc.setScreen(null); return; }
        // With DEEPWATERS_SHOTS_AIR: the player's air, health and depth each second while aboard, on both sides.
        if (System.getenv("DEEPWATERS_SHOTS_AIR") != null && mc.player.tickCount % 20 == 0 && mc.player.getVehicle() != null) {
            var sp = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0);
            FtsDeepWaters.LOG.info("AIR client {} server {} health {} y {} vehicle {} eyeInWater {} sheltered {}", mc.player.getAirSupply(), sp.getAirSupply(),
                    sp.getHealth(), Math.round(sp.getY()), sp.getVehicle() == null ? "none" : sp.getVehicle().getType().toShortString(),
                    sp.isEyeInFluid(net.minecraft.tags.FluidTags.WATER), com.jeladastudios.ftsdeepwaters.dive.Diving.sheltered(sp));
        }
        if (started++ < 100) return;
        if (index < 0) {
            plan(mc);
            String only = System.getenv("DEEPWATERS_SHOTS_ONLY");
            if (only != null) SCENES.removeIf(sc -> java.util.Arrays.stream(only.split(",")).noneMatch(sc.name::startsWith));
            index = 0;
            timer = 0;
            SCENES.get(0).setUp.run();
            return;
        }
        if (index >= SCENES.size()) return;
        Scene s = SCENES.get(index);
        if (!ready && ++waited > 1200) {
            FtsDeepWaters.LOG.info("SHOTS giving up on {}", s.name);
            target = null;
        }
        if (!ready && !arrived(mc)) return;
        if (!ready) {
            ready = true;
            timer = 0;
        }
        if (s.everyTick != null) s.everyTick.run();
        if (++timer < s.ticks) return;
        File folder = new File(dir);
        if (Cinema.handles(s.name)) {
            if (!Cinema.done(s.name, folder)) return;
        } else {
            Screenshot.grab(folder, s.name + ".png", mc.getMainRenderTarget(), c -> FtsDeepWaters.LOG.info("SHOT {}", c.getString()));
        }
        index++;
        timer = 0;
        ready = false;
        waited = 0;
        if (index < SCENES.size()) SCENES.get(index).setUp.run();
        else mc.stop();
    }

    /** Runs on the server and waits for it: the server is often busy making terrain, and a queued job lands late. */
    static void server(java.util.function.Consumer<ServerPlayer> job) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        server.executeBlocking(() -> job.accept(server.getPlayerList().getPlayers().get(0)));
    }

    static void command(String c) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        server.executeBlocking(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), c));
    }

    static net.minecraft.world.phys.Vec3 target;

    private static void at(BlockPos p, double dy, float yaw, float pitch) {
        target = new net.minecraft.world.phys.Vec3(p.getX() + 0.5, p.getY() + dy, p.getZ() + 0.5);
        server(pl -> pl.teleportTo(pl.serverLevel(), p.getX() + 0.5, p.getY() + dy, p.getZ() + 0.5, yaw, pitch));
    }

    /** Has the client caught up: the player where the scene put it, the chunks round it in. */
    private static boolean arrived(Minecraft mc) {
        if (target == null) return true;
        if (waited % 100 == 0) FtsDeepWaters.LOG.info("SHOTS waiting: at {} for {}, chunk {}", mc.player.position(), target, mc.level.hasChunk(mc.player.chunkPosition().x, mc.player.chunkPosition().z));
        double dx = mc.player.getX() - target.x, dz = mc.player.getZ() - target.z;
        if (dx * dx + dz * dz > 4.0) return false;
        int cx = mc.player.chunkPosition().x, cz = mc.player.chunkPosition().z;
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) if (!mc.level.hasChunk(cx + i, cz + j)) return false;
        return true;
    }

    /** Makes the terrain round a place before any scene needs it. */
    private static void prepare(ServerLevel level, BlockPos p) {
        if (p == null) return;
        for (int i = -5; i <= 5; i++) for (int j = -5; j <= 5; j++) level.getChunk((p.getX() >> 4) + i, (p.getZ() >> 4) + j);
    }

    static void camera(CameraType type) {
        Minecraft.getInstance().options.setCameraType(type);
        Minecraft.getInstance().player.setNoGravity(true);
    }

    /** Each particle in a row three blocks ahead of the camera: snow, bubble, silt, glow from left to right. */
    private static void particleWall() {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        var level = mc.level;
        var look = p.getViewVector(1.0F);
        var side = new net.minecraft.world.phys.Vec3(-look.z, 0, look.x).normalize();
        var at = p.getEyePosition().add(look.scale(3.0));
        for (int i = 0; i < 2; i++) {
            double y = at.y + (level.random.nextDouble() - 0.5);
            var a = at.add(side.scale(-1.5 + level.random.nextDouble() * 0.4));
            var b = at.add(side.scale(0.5));
            var c = at.add(side.scale(1.5));
            mc.particleEngine.add(new com.jeladastudios.ftsdeepwaters.client.particle.MarineSnow(level, a.x, y, a.z, com.jeladastudios.ftsdeepwaters.client.particle.Sprites.snow));
            mc.particleEngine.add(new com.jeladastudios.ftsdeepwaters.client.particle.Silt(level, b.x, y, b.z, 0, 0, 0, 0xd8c99a, com.jeladastudios.ftsdeepwaters.client.particle.Sprites.silt));
            mc.particleEngine.add(new com.jeladastudios.ftsdeepwaters.client.particle.PlanktonGlow(level, c.x, y, c.z, com.jeladastudios.ftsdeepwaters.client.particle.Sprites.glow));
        }
        var d = at.add(side.scale(-0.5));
        if (level.getGameTime() % 4 == 0) mc.particleEngine.add(new com.jeladastudios.ftsdeepwaters.client.particle.RegulatorBubble(level, d.x, at.y - 1, d.z, 0, 0.02, 0,
                com.jeladastudios.ftsdeepwaters.client.particle.Sprites.bubble));
    }

    /**
     * A glass tank of water high over the land, and one portrait of each species in it, side on, the camera backed off
     * by the creature's length.
     */
    private static void addCreatureScenes(BlockPos stage) {
        String only = System.getenv("DEEPWATERS_SHOTS_ONLY");
        if (only == null || !only.contains("c_")) return;
        BlockPos tank = stage.offset(0, 20, -40);
        // Big enough to hold the camera too: a portrait through water, not through a wall of glass.
        command(String.format("fill %d %d %d %d %d %d minecraft:glass hollow", tank.getX() - 20, tank.getY() - 1, tank.getZ() - 12, tank.getX() + 20, tank.getY() + 14, tank.getZ() + 30));
        command(String.format("fill %d %d %d %d %d %d minecraft:water", tank.getX() - 19, tank.getY(), tank.getZ() - 11, tank.getX() + 19, tank.getY() + 13, tank.getZ() + 29));
        command(String.format("fill %d %d %d %d %d %d minecraft:sand", tank.getX() - 19, tank.getY(), tank.getZ() - 11, tank.getX() + 19, tank.getY(), tank.getZ() + 29));
        for (var entry : com.jeladastudios.ftsdeepwaters.creature.CreatureData.all().values()) {
            String id = entry.id;
            double size = Math.max(entry.length, Math.max(entry.model_height, entry.model_width));
            double distance = Math.min(28, 0.9 + size * 1.25);
            boolean floor = entry.walker() || entry.sessile() || entry.plan.equals("ray");
            double y = floor ? tank.getY() + 1.0 : tank.getY() + 6.0 - entry.model_height / 2;
            if (entry.plan.equals("man_o_war")) y = tank.getY() + 13.4 - entry.model_height;
            double cy = y;
            SCENES.add(new Scene("c_" + id, 60, () -> {
                server(p -> com.google.common.collect.Lists.newArrayList(p.serverLevel().getAllEntities()).forEach(e -> {
                    if (e instanceof com.jeladastudios.ftsdeepwaters.creature.SeaCreature) e.discard();
                }));
                Minecraft.getInstance().options.fov().set(50);
                command("time set 6000");
                command(String.format(java.util.Locale.ROOT, "summon fts_deepwaters:%s %.2f %.2f %.2f {NoAI:1b,PersistenceRequired:1b,Rotation:[90f,0f]}", id,
                        tank.getX() + 0.5, cy, tank.getZ() + 0.5));
                camera(CameraType.FIRST_PERSON);
                Minecraft.getInstance().options.hideGui = true;
                server(p -> {
                    p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                    p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.MASK.get()));
                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100000, 0, false, false));
                    p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 100000, 0, false, false));
                });
                double centre = entry.plan.equals("man_o_war") ? 12.5 : cy - tank.getY() + entry.model_height / 2;
                double eye = floor ? centre + 0.6 + size * 0.35 : centre;
                at(new BlockPos(tank.getX(), tank.getY(), (int) Math.round(tank.getZ() + distance)), eye - 1.62, 180, floor ? 22 : 0);
            }, null));
        }
    }

    /** One look at each kind of sea floor feature the probe found, and the three sonar instruments at work. */
    private static void addFeatureScenes() {
        String only = System.getenv("DEEPWATERS_SHOTS_ONLY");
        if (only == null || !(only.contains("w_") || only.contains("s_"))) return;
        java.util.Map<String, BlockPos> first = new java.util.LinkedHashMap<>();
        try {
            for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of("finds.txt"))) {
                String[] f = line.trim().split(" ");
                if (f.length == 4) first.putIfAbsent(f[0], new BlockPos(Integer.parseInt(f[1]), Integer.parseInt(f[2]), Integer.parseInt(f[3])));
            }
        } catch (java.io.IOException e) {
            FtsDeepWaters.LOG.warn("SHOTS no finds.txt", e);
            return;
        }
        first.forEach((what, at) -> {
            double up = switch (what) {
                case "galleon", "steamship" -> 16;
                case "blue_hole" -> 22;
                case "sea_cave" -> 0;
                case "treasure" -> 4;
                default -> 10;
            };
            int back = switch (what) {
                case "galleon", "steamship" -> 14;
                case "blue_hole", "sea_cave" -> 0;
                case "treasure" -> 4;
                default -> 8;
            };
            float pitch = what.equals("blue_hole") ? 88 : what.equals("sea_cave") ? 15 : 45;
            if (what.equals("lighthouse")) {
                // From a boat's height a little way off, by day and then by night with its lamp lit.
                for (String when : new String[]{"6000", "18000"}) {
                    SCENES.add(new Scene("w_lighthouse" + (when.equals("6000") ? "" : "_night"), 160, () -> {
                        Minecraft.getInstance().options.hideGui = true;
                        Minecraft.getInstance().options.fov().set(70);
                        camera(CameraType.FIRST_PERSON);
                        command("time set " + when);
                        command("weather clear");
                        server(p -> p.removeEffect(MobEffects.NIGHT_VISION));
                        at(at.offset(-20, 0, -20), 63 - at.getY() + 2.5, -45, -12);
                    }, null));
                }
                return;
            }
            if (what.startsWith("guarded_cave_view_")) {
                float yaw = Float.parseFloat(what.substring("guarded_cave_view_".length()));
                SCENES.add(new Scene("w_guarded_cave", 220, () -> {
                    Minecraft.getInstance().options.hideGui = true;
                    Minecraft.getInstance().options.fov().set(70);
                    camera(CameraType.FIRST_PERSON);
                    command("time set 6000");
                    server(p -> p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100000, 0, false, false)));
                    at(at, 0, yaw, 8);
                }, null));
                return;
            }
            if (what.startsWith("boss_cave_")) return;
            SCENES.add(new Scene("w_" + what, 220, () -> {
                Minecraft.getInstance().options.hideGui = true;
                Minecraft.getInstance().options.fov().set(70);
                camera(CameraType.FIRST_PERSON);
                command("time set 6000");
                server(p -> p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100000, 0, false, false)));
                at(at.offset(-back, 0, -back), up, -45, pitch);
            }, null));
        });
        BlockPos galleon = first.get("galleon"), treasure = first.get("treasure");
        if (galleon != null) {
            SCENES.add(new Scene("s_side_scan", 70, () -> {
                Minecraft.getInstance().options.hideGui = false;
                server(p -> {
                    p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SIDE_SCAN.get()));
                    p.teleportTo(p.serverLevel(), galleon.getX() + 0.5, galleon.getY() + 14, galleon.getZ() - 30.5, 0, 30);
                });
                target = new net.minecraft.world.phys.Vec3(galleon.getX() + 0.5, galleon.getY() + 14, galleon.getZ() - 30.5);
            }, () -> {
                if (timer == 30) server(p -> com.jeladastudios.ftsdeepwaters.sonar.SideScan.ping(p));
            }));
            SCENES.add(new Scene("s_fish_finder", 160, () -> {
                server(p -> {
                    p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.FISH_FINDER.get()));
                    for (int i = 0; i < 10; i++) {
                        var c = ModEntities.BY_ID.get("anchovy").get().create(p.serverLevel());
                        c.moveTo(p.getX() + p.getRandom().nextGaussian(), p.getY() - 6 - p.getRandom().nextInt(3), p.getZ() + p.getRandom().nextGaussian(), 0, 0);
                        p.serverLevel().addFreshEntity(c);
                    }
                });
            }, () -> {
                var p = Minecraft.getInstance().player;
                p.setDeltaMovement(0, 0, 0.12);
            }));
        }
        if (treasure != null) {
            SCENES.add(new Scene("s_metal", 50, () -> {
                server(p -> p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.METAL_DETECTOR.get())));
                at(treasure.offset(2, 0, 2), 1.5, 135, 40);
            }, null));
        }
    }

    static com.jeladastudios.ftsdeepwaters.vehicle.Submarine sub(net.minecraft.server.level.ServerPlayer p, com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType kind,
                                                                      double x, double y, double z) {
        var s = ModEntities.SUBMARINE_TYPES.get(kind).get().create(p.serverLevel());
        s.moveTo(x, y, z, 0, 0);
        s.inventory.setItem(com.jeladastudios.ftsdeepwaters.vehicle.Submarine.LIGHTS, new ItemStack(ModItems.FLOODLIGHT.get()));
        s.inventory.setItem(com.jeladastudios.ftsdeepwaters.vehicle.Submarine.SCRUBBER, new ItemStack(ModItems.CO2_SCRUBBER.get()));
        s.inventory.setItem(com.jeladastudios.ftsdeepwaters.vehicle.Submarine.SONAR, new ItemStack(ModItems.SIDE_SCAN.get()));
        s.inventory.setItem(com.jeladastudios.ftsdeepwaters.vehicle.Submarine.BATTERY0, new ItemStack(ModItems.BATTERY_PACK.get()));
        s.inventory.setItem(com.jeladastudios.ftsdeepwaters.vehicle.Submarine.HULL0, new ItemStack(ModItems.DEEP_PRESSURE_PLATE.get()));
        s.inventory.setItem(com.jeladastudios.ftsdeepwaters.vehicle.Submarine.HULL1, new ItemStack(ModItems.DEEP_PRESSURE_PLATE.get()));
        p.serverLevel().addFreshEntity(s);
        s.charge(s.capacity());
        return s;
    }

    /** The submarines driven, their fitting screen, the bell lowered from a quay, the hard suit on the floor. */
    private static void addVehicleScenes() {
        String only = System.getenv("DEEPWATERS_SHOTS_ONLY");
        if (only == null || !only.contains("v_") || shallow == null) return;
        final com.jeladastudios.ftsdeepwaters.vehicle.Submarine[] current = new com.jeladastudios.ftsdeepwaters.vehicle.Submarine[1];
        SCENES.add(new Scene("v_explorer", 140, () -> {
            Minecraft.getInstance().options.hideGui = false;
            server(p -> p.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY));
            camera(CameraType.THIRD_PERSON_BACK);
            command("time set 6000");
            server(p -> {
                p.removeAllEffects();
                current[0] = sub(p, com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.EXPLORER, shallow.getX() + 0.5, 60, shallow.getZ() + 0.5);
                p.setYRot(0);
                p.startRiding(current[0]);
                current[0].toggleLamps();
            });
            target = null;
        }, () -> {
            var mc = Minecraft.getInstance();
            mc.options.keyUp.setDown(timer > 30);
            com.jeladastudios.ftsdeepwaters.client.VehicleClient.DESCEND.setDown(timer < 70);
        }));
        SCENES.add(new Scene("v_screen", 40, () -> {
            Minecraft.getInstance().options.keyUp.setDown(false);
            com.jeladastudios.ftsdeepwaters.client.VehicleClient.DESCEND.setDown(false);
            server(p -> current[0].openCustomInventoryScreen(p));
        }, null));
        if (abyss != null) {
            SCENES.add(new Scene("v_bathyscaphe", 200, () -> {
                Minecraft.getInstance().setScreen(null);
                server(p -> {
                    p.stopRiding();
                    current[0].discard();
                    p.teleportTo(p.serverLevel(), abyss.getX() + 0.5, abyss.getY() + 8, abyss.getZ() + 0.5, 0, 0);
                    current[0] = sub(p, com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.BATHYSCAPHE, abyss.getX() + 0.5, abyss.getY() + 6, abyss.getZ() + 0.5);
                    p.startRiding(current[0]);
                    current[0].toggleLamps();
                });
                camera(CameraType.THIRD_PERSON_BACK);
                target = new net.minecraft.world.phys.Vec3(abyss.getX() + 0.5, abyss.getY() + 6, abyss.getZ() + 0.5);
            }, () -> Minecraft.getInstance().options.keyUp.setDown(timer > 60)));
            // The cabin from the pilot's seat, at the bottom with the lamps on: the column leaning ahead and to the left.
            SCENES.add(new Scene("v_cockpit_abyss", 60, () -> camera(CameraType.FIRST_PERSON), () -> {
                Minecraft.getInstance().options.keyUp.setDown(true);
                Minecraft.getInstance().options.keyLeft.setDown(timer > 20);
            }));
        }
        SCENES.add(new Scene("v_cockpit_shallow", 80, () -> {
            Minecraft.getInstance().options.keyLeft.setDown(false);
            Minecraft.getInstance().options.keyUp.setDown(false);
            server(p -> {
                p.stopRiding();
                if (current[0] != null) current[0].discard();
                p.teleportTo(p.serverLevel(), shallow.getX() + 0.5, shallow.getY() + 4, shallow.getZ() + 0.5, 0, 0);
                current[0] = sub(p, com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.EXPLORER, shallow.getX() + 0.5, shallow.getY() + 3, shallow.getZ() + 0.5);
                p.setYRot(0);
                p.setXRot(15);
                p.startRiding(current[0]);
            });
            camera(CameraType.FIRST_PERSON);
            target = null;
        }, () -> Minecraft.getInstance().options.keyRight.setDown(timer > 40)));
        // Afloat: the cabin's floor below the surface, which must not run through it.
        SCENES.add(new Scene("v_cockpit_surface", 80, () -> {
            Minecraft.getInstance().options.keyRight.setDown(false);
            server(p -> {
                p.stopRiding();
                if (current[0] != null) current[0].discard();
                p.teleportTo(p.serverLevel(), shallow.getX() + 0.5, 64, shallow.getZ() + 0.5, 0, 0);
                current[0] = sub(p, com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.EXPLORER, shallow.getX() + 0.5, 62.3, shallow.getZ() + 0.5);
                p.setYRot(0);
                p.setXRot(35);
                p.startRiding(current[0]);
            });
            camera(CameraType.FIRST_PERSON);
            target = null;
        }, null));
        SCENES.add(new Scene("v_bell", 120, () -> {
            Minecraft.getInstance().options.keyRight.setDown(false);
            Minecraft.getInstance().setScreen(null);
            Minecraft.getInstance().options.keyUp.setDown(false);
            server(p -> {
                p.stopRiding();
                if (current[0] != null) current[0].discard();
                p.teleportTo(p.serverLevel(), shallow.getX() + 0.5, 63, shallow.getZ() + 0.5, 0, 0);
                var bell = ModEntities.DIVING_BELL.get().create(p.serverLevel());
                bell.moveTo(shallow.getX() + 0.5, 61, shallow.getZ() + 0.5, 0, 0);
                bell.hang(null, new BlockPos(shallow.getX(), 64, shallow.getZ()));
                p.serverLevel().addFreshEntity(bell);
                p.startRiding(bell);
            });
            camera(CameraType.THIRD_PERSON_FRONT);
            target = null;
        }, () -> com.jeladastudios.ftsdeepwaters.client.VehicleClient.DESCEND.setDown(timer < 50)));
        if (mid != null) {
            SCENES.add(new Scene("v_hard_suit", 120, () -> {
                com.jeladastudios.ftsdeepwaters.client.VehicleClient.DESCEND.setDown(false);
                server(p -> {
                    p.stopRiding();
                    var suit = new ItemStack(ModItems.HARD_SUIT.get());
                    ScubaSetItem.fill(suit, Gas.AIR, 200);
                    p.setItemSlot(EquipmentSlot.CHEST, suit);
                    p.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                    p.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
                    p.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
                    p.setNoGravity(false);
                });
                at(mid, 1, 200, 10);
                camera(CameraType.THIRD_PERSON_FRONT);
            }, null));
        }
    }

    /** Daylight at depth: what a diver sees at 150, 400 and 800 m by day, without lamps. */
    private static void addDepthScenes() {
        String only = System.getenv("DEEPWATERS_SHOTS_ONLY");
        if (only == null || !only.contains("d_")) return;
        for (int m : new int[]{450, 700, 1100}) {
            final int metres = m;
            SCENES.add(new Scene("d_" + m, 60, () -> {
                Minecraft.getInstance().options.hideGui = false;
                command("time set 6000");
                command("weather clear");
                server(p -> {
                    int[] spot = Probe.find(-metres);
                    if (spot == null) return;
                    ServerLevel level = p.serverLevel();
                    for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) level.getChunk((spot[0] >> 4) + i, (spot[1] >> 4) + j);
                    double y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, spot[0], spot[1]) + 3;
                    var suit = new ItemStack(ModItems.HARD_SUIT.get());
                    ScubaSetItem.fill(suit, Gas.AIR, 200);
                    p.setItemSlot(EquipmentSlot.CHEST, suit);
                    p.removeEffect(MobEffects.NIGHT_VISION);
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1000000, 10, false, false));
                    p.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 1000000, 0, false, false));
                    p.teleportTo(level, spot[0] + 0.5, y, spot[1] + 0.5, 0, 15);
                    target = new net.minecraft.world.phys.Vec3(spot[0] + 0.5, y, spot[1] + 0.5);
                });
                camera(CameraType.FIRST_PERSON);
            }, null));
        }
    }

    /** Each mythic creature in its fight, with the boss bar over it. */
    private static void addBossScenes() {
        String only = System.getenv("DEEPWATERS_SHOTS_ONLY");
        if (only == null || !only.contains("b_") || mid == null) return;
        final com.jeladastudios.ftsdeepwaters.vehicle.Submarine[] current = new com.jeladastudios.ftsdeepwaters.vehicle.Submarine[1];
        bossScene("b_00", 20, new BlockPos(mid.getX() + 200, 56, mid.getZ()), "siren", 10, 0, 14, null, current);
        bossScene("b_kraken", 30, new BlockPos(mid.getX(), 58, mid.getZ()), "kraken", 12, -8, 20, null, current);
        bossScene("b_megalodon", 25, new BlockPos(mid.getX() + 40, 52, mid.getZ()), "megalodon", 5, -1, 26, null, current);
        bossScene("b_siren", 46, new BlockPos(mid.getX() - 40, 52, mid.getZ()), "siren", 5, -1, 4, null, current);
        bossScene("b_sea_serpent", 30, new BlockPos(mid.getX() + 80, 63, mid.getZ()), "sea_serpent", 5, -2, 20, "boat", current);
        if (shallow != null) bossScene("b_charybdis", 120, new BlockPos(shallow.getX(), 62, shallow.getZ()), "charybdis", 40, shallow.getY() - 62, 8, null, current);
        if (abyss != null) {
            bossScene("b_leviathan", 30, abyss.above(8), "leviathan", 5, -1, 26, "lamp", current);
            bossScene("b_trench_crawler", 30, abyss.offset(40, 4, 0), "trench_crawler", 30, -3, 5, "lamp", current);
        }
    }

    private static void bossScene(String name, int ticks, BlockPos at, String id, float pitch, double bossDy, double ahead, String ride,
                                  com.jeladastudios.ftsdeepwaters.vehicle.Submarine[] current) {
        SCENES.add(new Scene(name, ticks, () -> {
            Minecraft.getInstance().options.hideGui = false;
            command(id.equals("sea_serpent") ? "weather thunder" : "weather clear");
            command("time set 6000");
            server(p -> {
                p.stopRiding();
                if (current[0] != null) current[0].discard();
                for (var b : com.google.common.collect.Lists.newArrayList(p.serverLevel().getAllEntities())) if (b instanceof com.jeladastudios.ftsdeepwaters.boss.BossCreature || b instanceof net.minecraft.world.entity.vehicle.Boat) b.discard();
                p.removeEffect(MobEffects.CONFUSION);
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1000000, 0, false, false));
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1000000, 10, false, false));
                // Eyes used to the water at once: a teleported diver would otherwise see a few blocks for half a minute.
                p.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 1000000, 0, false, false));
                p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.HARPOON_GUN.get()));
                // Deep scenes stand a few blocks over whatever the floor is right here.
                int floor = p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, at.getX(), at.getZ());
                int y = at.getY() < 0 ? Math.max(at.getY(), floor + 4) : at.getY();
                p.teleportTo(p.serverLevel(), at.getX() + 0.5, y, at.getZ() + 0.5, 0, pitch);
                if ("boat".equals(ride)) {
                    var boat = new net.minecraft.world.entity.vehicle.Boat(p.serverLevel(), at.getX() + 0.5, 62.5, at.getZ() + 0.5);
                    p.serverLevel().addFreshEntity(boat);
                    p.startRiding(boat, true);
                } else if ("lamp".equals(ride)) {
                    // Four kilometres down a diver needs the one-atmosphere suit, or the oxygen in plain air poisons him.
                    var suit = new ItemStack(ModItems.HARD_SUIT.get());
                    ScubaSetItem.fill(suit, Gas.AIR, 200);
                    p.setItemSlot(EquipmentSlot.CHEST, suit);
                    p.getPersistentData().remove("fts_deepwaters:dive");
                    // A lit submarine behind the diver: the deep is black without it.
                    current[0] = sub(p, com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.EXPLORER, at.getX() + 0.5, y - 1, at.getZ() - 2.5);
                    current[0].toggleLamps();
                } else if ("sub".equals(ride)) {
                    current[0] = sub(p, com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType.BATHYSCAPHE, at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                    p.startRiding(current[0]);
                    current[0].toggleLamps();
                }
                var b = ModEntities.BY_ID.get(id).get().create(p.serverLevel());
                int bossFloor = p.serverLevel().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR, at.getX(), (int) (at.getZ() + ahead));
                b.moveTo(at.getX() + 0.5, Math.max(y + bossDy, bossFloor + 0.1), at.getZ() + 0.5 + ahead, 180, 0);
                b.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(b.blockPosition()), net.minecraft.world.entity.MobSpawnType.COMMAND, null);
                p.serverLevel().addFreshEntity(b);
            });
            target = new net.minecraft.world.phys.Vec3(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
            camera(CameraType.FIRST_PERSON);
        }, null));
    }

    private static void plan(Minecraft mc) {
        MinecraftServer server = mc.getSingleplayerServer();
        ServerLevel level = server.overworld();
        server.executeBlocking(() -> {
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
            level.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
            land = level.getSharedSpawnPos();
            land = new BlockPos(land.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, land.getX(), land.getZ()), land.getZ());
            for (int r = 32; r < 6000 && (shallow == null || mid == null); r += 48) {
                for (int a = 0; a < 24 && (shallow == null || mid == null); a++) {
                    int x = land.getX() + (int) (r * Math.cos(a * Math.PI / 12)), z = land.getZ() + (int) (r * Math.sin(a * Math.PI / 12));
                    // Read the planned ground without making the chunk: a new world would otherwise have thousands made here.
                    int floor = com.jeladastudios.ftsgeology.worldgen.relief.ReliefChunkGenerator.top(x, z);
                    if (floor >= 60) continue;
                    if (shallow == null && floor >= 50 && floor <= 56) {
                        level.getChunk(x >> 4, z >> 4);
                        shallow = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
                    }
                    if (mid == null && floor <= 44 && floor >= 30) {
                        level.getChunk(x >> 4, z >> 4);
                        mid = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z), z);
                    }
                }
            }
            int[] deep = Probe.find(-4200);
            if (deep != null) {
                level.getChunk(deep[0] >> 4, deep[1] >> 4);
                abyss = new BlockPos(deep[0], level.getHeight(Heightmap.Types.OCEAN_FLOOR, deep[0], deep[1]), deep[1]);
            }
        });
        server.executeBlocking(() -> {
            prepare(level, land);
            prepare(level, shallow);
            prepare(level, mid);
            prepare(level, abyss);
        });
        FtsDeepWaters.LOG.info("SHOTS land {} shallow {} mid {} abyss {}", land, shallow, mid, abyss);
        BlockPos stage = new BlockPos(land.getX(), 160, land.getZ());
        server(p -> {
            p.getPersistentData().remove("fts_deepwaters:dive");
            p.removeAllEffects();
            p.setNoGravity(true);
            p.serverLevel().setBlockAndUpdate(stage.below(), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState());
            p.serverLevel().setBlockAndUpdate(stage.below().south(2), ModBlocks.COMPRESSOR.get().defaultBlockState());
            p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1000000, 10, false, false));
            p.addEffect(new MobEffectInstance(MobEffects.SATURATION, 1000000, 10, false, false));
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.MASK.get()));
            p.setItemSlot(EquipmentSlot.CHEST, ScubaSetItem.filled(new ItemStack(ModItems.SCUBA.get()), Gas.AIR));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.WETSUIT.get()));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.FINS.get()));
            p.getInventory().add(new ItemStack(ModItems.DIVE_COMPUTER.get()));
        });
        command("time set 6000");
        command("weather clear");
        addCreatureScenes(stage);
        addFeatureScenes();
        addVehicleScenes();
        addBossScenes();
        addDepthScenes();
        Cinema.add(level);
        String onlyShots = System.getenv("DEEPWATERS_SHOTS_ONLY");
        if (onlyShots != null && onlyShots.contains("g_")) {
            SCENES.add(new Scene("g_compressor", 70, () -> {
                Minecraft.getInstance().options.hideGui = false;
                // Stand by it first: a menu opened from afar is closed on the next tick, as a player walking away closes it.
                at(stage, 0, 0, 30);
                server(p -> {
                    BlockPos at = stage.below().south(2);
                    if (p.serverLevel().getBlockEntity(at) instanceof com.jeladastudios.ftsdeepwaters.block.CompressorBlockEntity be) {
                        ItemStack set = new ItemStack(ModItems.SCUBA.get());
                        ScubaSetItem.fill(set, Gas.AIR, 0);
                        be.items.setItem(0, set);
                        be.items.setItem(1, new ItemStack(net.minecraft.world.item.Items.COAL, 5));
                        var opened = p.openMenu(be, at);
                        com.jeladastudios.ftsdeepwaters.FtsDeepWaters.LOG.info("SHOT compressor menu opened {} -> {}", opened, p.containerMenu);
                    } else com.jeladastudios.ftsdeepwaters.FtsDeepWaters.LOG.info("SHOT no compressor at {}: {}", at, p.serverLevel().getBlockState(at));
                });
                camera(CameraType.FIRST_PERSON);
            }, () -> com.jeladastudios.ftsdeepwaters.FtsDeepWaters.LOG.info("SHOT screen {} menu {}", Minecraft.getInstance().screen,
                    Minecraft.getInstance().player.containerMenu)));
        }
        SCENES.add(new Scene("01_gear_front", 120, () -> {
            at(stage, 0, 180, 5);
            camera(CameraType.THIRD_PERSON_FRONT);
        }, null));
        SCENES.add(new Scene("02_gear_back", 60, () -> {
            at(stage, 0, 0, 15);
            camera(CameraType.THIRD_PERSON_BACK);
        }, null));
        SCENES.add(new Scene("03_compressor", 80, () -> {
            camera(CameraType.FIRST_PERSON);
            at(stage, 0, 0, 40);
        }, null));
        if (shallow != null) {
            SCENES.add(new Scene("04_shallow", 200, () -> at(shallow, 6.5, 30, 10), null));
            SCENES.add(new Scene("05_shallow_side", 120, () -> {
                at(shallow, 3.0, 90, 0);
                camera(CameraType.THIRD_PERSON_BACK);
            }, null));
            SCENES.add(new Scene("06_silt", 50, () -> {
                camera(CameraType.THIRD_PERSON_BACK);
                at(shallow, 0.2, 180, 35);
            }, () -> {
                var p = Minecraft.getInstance().player;
                p.setDeltaMovement(0, -0.03, -0.14);
            }));
            SCENES.add(new Scene("07_night_plankton", 50, () -> {
                command("time set 18000");
                camera(CameraType.THIRD_PERSON_BACK);
                at(shallow, 0.8, 180, 15);
            }, () -> Minecraft.getInstance().player.setDeltaMovement(0.0, -0.01, -0.16)));
        }
        if (shallow != null) {
            SCENES.add(new Scene("12_particles", 60, () -> {
                command("time set 6000");
                camera(CameraType.FIRST_PERSON);
                at(shallow, 2.0, 0, 0);
            }, ClientShots::particleWall));
        }
        if (mid != null) {
            SCENES.add(new Scene("08_mid", 160, () -> {
                command("time set 6000");
                camera(CameraType.FIRST_PERSON);
                at(mid, 3.0, 45, 20);
            }, null));
        }
        if (abyss != null) {
            SCENES.add(new Scene("09_abyss_dark", 200, () -> at(abyss, 3.0, 45, 30), null));
            SCENES.add(new Scene("10_abyss_lit", 120, () -> server(p -> p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100000, 0, false, false))), null));
            SCENES.add(new Scene("11_abyss_lit_wide", 160, () -> at(abyss, 12.0, 120, 25), null));
        }
    }
}
