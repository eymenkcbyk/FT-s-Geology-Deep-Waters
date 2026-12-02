package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.dive.Gas;
import com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
import com.jeladastudios.ftsdeepwaters.registry.ModBlocks;
import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;

/**
 * The submarines' rules, on a server: a hull below its rating strains and gives way; plates raise the rating; a dock
 * charges and mends; a hard suit holds to its depth and no further.
 */
final class VehicleProbe {
    private static Submarine bare, plated, docked;
    private static FakePlayer crew, suited;
    private static int ticks;
    private static MinecraftServer server;
    private static float dockStartEnergy;
    private static BlockPos dockPos;

    private VehicleProbe() {
    }

    static void start(MinecraftServer s) {
        server = s;
        ServerLevel level = s.overworld();
        int[] spot = Probe.find(-4200);
        ChunkPos c = new ChunkPos(spot[0] >> 4, spot[1] >> 4);
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) level.setChunkForced(c.x + i, c.z + j, true);
        int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, spot[0], spot[1]);
        // An explorer, rated 300 m as built, at 1500 m; a bathyscaphe with two deep plates at the same depth.
        double y = -60;
        bare = make(level, SubmarineType.EXPLORER, spot[0] + 0.5, y, spot[1] + 0.5, false);
        plated = make(level, SubmarineType.BATHYSCAPHE, spot[0] + 8.5, y, spot[1] + 0.5, true);
        crew = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("crew".getBytes()), "crew"));
        crew.moveTo(bare.getX(), bare.getY(), bare.getZ());
        crew.startRiding(bare, true);
        // A dock by a damaged, empty submarine near the surface.
        BlockPos dockAt = new BlockPos(spot[0] + 20, 63, spot[1]);
        level.setBlockAndUpdate(dockAt, ModBlocks.DOCK.get().defaultBlockState());
        dockPos = dockAt;
        // Cables feed a dock 2000 FE a tick at most: fill it as they would.
        level.getBlockEntity(dockAt).getCapability(ForgeCapabilities.ENERGY).ifPresent(e -> {
            for (int i = 0; i < 100; i++) e.receiveEnergy(2000, false);
        });
        docked = make(level, SubmarineType.EXPLORER, dockAt.getX() + 1.5, dockAt.getY() - 1.0, dockAt.getZ() + 0.5, false);
        docked.hurt(level.damageSources().generic(), 60);
        dockStartEnergy = docked.energy();
        suited = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("suit".getBytes()), "suit"));
        ItemStack suit = new ItemStack(ModItems.HARD_SUIT.get());
        ScubaSetItem.fill(suit, Gas.AIR, 200);
        suited.setItemSlot(EquipmentSlot.CHEST, suit);
        log("floor Y {}; explorer and bathyscaphe at Y {}; dock at {}", floor, y, dockAt);
        MinecraftForge.EVENT_BUS.addListener(VehicleProbe::tick);
    }

    private static Submarine make(ServerLevel level, SubmarineType kind, double x, double y, double z, boolean plates) {
        Submarine s = ModEntities.SUBMARINE_TYPES.get(kind).get().create(level);
        s.moveTo(x, y, z, 0, 0);
        if (plates) {
            s.inventory.setItem(Submarine.HULL0, new ItemStack(ModItems.DEEP_PRESSURE_PLATE.get()));
            s.inventory.setItem(Submarine.HULL1, new ItemStack(ModItems.DEEP_PRESSURE_PLATE.get()));
        }
        level.addFreshEntity(s);
        s.charge(s.capacity() / 4);
        return s;
    }

    private static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        ticks++;
        // The suit at 350 m, then at 1500 m.
        if (ticks % 20 == 0) {
            suited.moveTo(plated.getX() + 4, ticks < 200 ? 30 : -60, plated.getZ());
            suited.baseTick();
            suited.getItemBySlot(EquipmentSlot.CHEST).onArmorTick(suited.level(), suited);
        }
        if (ticks % 40 == 0) {
            log("t={}s explorer: {} depth {} m rating {} hull {}; bathyscaphe depth {} m rating {} hull {}; dock sub energy {} hull {}; suit hurt {}",
                    ticks / 20, bare.isAlive() ? "afloat" : "IMPLODED", f(bare.depth()), bare.rating(), f(bare.integrity()),
                    f(plated.depth()), plated.rating(), f(plated.integrity()), docked.energy(), f(docked.integrity()), suited.getLastDamageSource() == null ? "-" : suited.getLastDamageSource().getMsgId());
        }
        if (ticks % 40 == 0) log("  dock sub at {} (dock {}), alive {}, in water {}, dock energy {}", docked.position(), dockPos, docked.isAlive(), docked.isInWater(),
                docked.level().getBlockEntity(dockPos) == null ? -1 : docked.level().getBlockEntity(dockPos).getCapability(ForgeCapabilities.ENERGY).map(e -> e.getEnergyStored()).orElse(-2));
        if (ticks == 200) log("suit at 350 m, last damage: {}", suited.getLastDamageSource() == null ? "none" : suited.getLastDamageSource().getMsgId());
        if (ticks >= 400) {
            log("RESULT explorer imploded: {}, crew left riding: {}, bathyscaphe hull {}, dock charged {} FE and mended to {}", !bare.isAlive(),
                    crew.getVehicle() != null, f(plated.integrity()), docked.energy() - dockStartEnergy, f(docked.integrity()));
            server.halt(false);
        }
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.0f", v);
    }

    private static void log(String message, Object... args) {
        FtsDeepWaters.LOG.info("VEHICLES " + message, args);
    }
}
