package com.jeladastudios.ftsdeepwaters.debug;

import com.jeladastudios.ftsdeepwaters.FtsDeepWaters;
import com.jeladastudios.ftsdeepwaters.block.CompressorBlockEntity;
import com.jeladastudios.ftsdeepwaters.boss.BossCreature;
import com.jeladastudios.ftsdeepwaters.dive.Gas;
import com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
import com.jeladastudios.ftsdeepwaters.registry.ModBlocks;
import com.jeladastudios.ftsdeepwaters.registry.ModEntities;
import com.jeladastudios.ftsdeepwaters.registry.ModItems;
import com.jeladastudios.ftsdeepwaters.vehicle.DockBlockEntity;
import com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
import com.jeladastudios.ftsdeepwaters.vehicle.SubmarineType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** The review's fixes, on a running server: blending, the dock's generator, submarine drain, boss parts, data. */
final class ReviewProbe {
    private static int ticks;
    private static CompressorBlockEntity nitrox, trimix;
    private static DockBlockEntity dock;
    private static Submarine docked, idle;
    private static int idleStart;

    private ReviewProbe() {
    }

    static void start(MinecraftServer s) {
        ServerLevel level = s.overworld();
        BlockPos base = new BlockPos(0, 200, 0);
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) level.setChunkForced(i, j, true);
        nitrox = compressor(level, base, 1, ModItems.OXYGEN_CARTRIDGE.get());
        trimix = compressor(level, base.east(4), 2, ModItems.HELIUM_CARTRIDGE.get());
        level.setBlockAndUpdate(base.south(8), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(base.south(8).above(), ModBlocks.DOCK.get().defaultBlockState());
        dock = (DockBlockEntity) level.getBlockEntity(base.south(8).above());
        dock.fuel.setItem(0, new ItemStack(Items.COAL, 4));
        docked = sub(level, base.south(8).above(2).east(1), false);
        idle = sub(level, base.west(30), true);
        FakePlayer crew = FakePlayerFactory.get(level, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes("rev".getBytes()), "rev"));
        crew.moveTo(idle.getX(), idle.getY(), idle.getZ());
        Mount.ride(crew, idle);
        idle.toggleLamps();
        idleStart = idle.energy();
        log("docked sub starts at {} FE, idle sub at {} FE", docked.energy(), idleStart);
        arm(level, base.east(40));

        // Data: the new recipes and advancements load.
        var recipes = s.getRecipeManager();
        for (String r : new String[]{"storm_trident", "hard_suit_deep", "kraken_torpedoes", "oxygen_cartridge", "helium_cartridge", "hard_suit"}) {
            var rec = recipes.byKey(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, r));
            log("recipe {}: {}", r, rec.map(x -> x.value().getResultItem(level.registryAccess()).toString() + " " + x.value().getResultItem(level.registryAccess()).getComponentsPatch()).orElse("MISSING"));
        }
        for (String a : new String[]{"diving/root", "diving/hadal", "diving/shelf_edge", "bosses/root", "bosses/kraken", "bosses/all"}) {
            var adv = s.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(FtsDeepWaters.ID, a));
            log("advancement {}: {}", a, adv == null ? "MISSING" : "ok, parent " + adv.value().parent().map(Object::toString).orElse("-"));
        }
        ItemStack book = com.jeladastudios.ftsdeepwaters.progress.Progress.handbook();
        log("handbook: {} pages", book.get(net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT).pages().size());
        ItemStack deep = new ItemStack(ModItems.HARD_SUIT.get());
        com.jeladastudios.ftsdeepwaters.item.ItemData.edit(deep, t -> t.putBoolean("Deep", true));
        log("hard suit rating {} / upgraded {}", com.jeladastudios.ftsdeepwaters.item.HardSuitItem.rating(new ItemStack(ModItems.HARD_SUIT.get())),
                com.jeladastudios.ftsdeepwaters.item.HardSuitItem.rating(deep));

        // Boss parts: a blow to the tail reaches the megalodon.
        BossCreature meg = (BossCreature) ModEntities.BY_ID.get("megalodon").get().create(level);
        meg.moveTo(0.5, 150, 40.5, 0, 0);
        meg.finalizeSpawn(level, level.getCurrentDifficultyAt(meg.blockPosition()), MobSpawnType.COMMAND, null);
        level.addFreshEntity(meg);
        meg.tick();
        var parts = meg.getParts();
        log("megalodon box {}x{}, {} parts, first at {}, last at {}", meg.getBbWidth(), meg.getBbHeight(), parts == null ? 0 : parts.length,
                parts == null || parts.length == 0 ? "-" : parts[0].position(), parts == null || parts.length == 0 ? "-" : parts[parts.length - 1].position());
        if (parts != null && parts.length > 0) {
            float before = meg.getHealth();
            parts[parts.length - 1].hurt(level.damageSources().playerAttack(crew), 10);
            log("tail blow: health {} -> {}", before, meg.getHealth());
            var found = level.getEntities(crew, new net.minecraft.world.phys.AABB(parts[parts.length - 1].blockPosition()).inflate(1));
            log("entities found at the tail: {}", found.stream().map(e -> e.getClass().getSimpleName()).toList());
        }
        NeoForge.EVENT_BUS.addListener(ReviewProbe::tick);
    }

    private static CompressorBlockEntity compressor(ServerLevel level, BlockPos at, int presses, net.minecraft.world.item.Item cartridge) {
        level.setBlockAndUpdate(at, ModBlocks.COMPRESSOR.get().defaultBlockState());
        CompressorBlockEntity be = (CompressorBlockEntity) level.getBlockEntity(at);
        ItemStack set = new ItemStack(ModItems.SCUBA.get());
        ScubaSetItem.fill(set, Gas.AIR, 0);
        be.items.setItem(CompressorBlockEntity.CYLINDER, set);
        be.items.setItem(CompressorBlockEntity.FUEL, new ItemStack(Items.COAL, 4));
        be.items.setItem(CompressorBlockEntity.CARTRIDGE, new ItemStack(cartridge, 3));
        for (int i = 0; i < presses; i++) be.button(0);
        return be;
    }

    /** A work submarine's arm on stone: presses of its key until the block gives, with no bit and with each bit. */
    private static void arm(ServerLevel level, BlockPos at) {
        for (ItemStack bit : new ItemStack[]{ItemStack.EMPTY, new ItemStack(ModItems.IRON_DRILL.get()), new ItemStack(ModItems.DIAMOND_DRILL.get())}) {
            Submarine w = ModEntities.SUBMARINE_TYPES.get(SubmarineType.WORKER).get().create(level);
            w.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
            level.addFreshEntity(w);
            w.charge(w.capacity());
            w.inventory.setItem(w.drillSlot(), bit.copy());
            BlockPos ahead = BlockPos.containing(w.position().add(0, 0.3, w.kind.width * 0.5 + 1.0));
            level.setBlockAndUpdate(ahead, Blocks.STONE.defaultBlockState());
            int presses = 0;
            while (level.getBlockState(ahead).is(Blocks.STONE) && presses < 200) {
                w.arm();
                presses++;
            }
            int held = 0;
            for (int i = Submarine.PARTS; i < w.drillSlot(); i++) held += w.inventory.getItem(i).getCount();
            log("arm on stone with {}: {} presses ({} ticks held), {} items in the hold, hull slot empty {}, bit damage {}",
                    bit.isEmpty() ? "no bit" : bit.getHoverName().getString(), presses, presses * 2, held,
                    w.inventory.getItem(Submarine.HULL0).isEmpty(), w.inventory.getItem(w.drillSlot()).getDamageValue());
            w.discard();
            at = at.east(8);
        }
    }

    private static Submarine sub(ServerLevel level, BlockPos at, boolean charged) {
        Submarine s = ModEntities.SUBMARINE_TYPES.get(SubmarineType.EXPLORER).get().create(level);
        s.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        s.inventory.setItem(Submarine.LIGHTS, new ItemStack(ModItems.FLOODLIGHT.get()));
        level.addFreshEntity(s);
        if (charged) s.charge(s.capacity() / 2);
        return s;
    }

    private static void tick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post e) {
        ticks++;
        if (ticks == 200 || ticks == 1200) {
            for (var be : new CompressorBlockEntity[]{nitrox, trimix}) {
                ItemStack c = be.items.getItem(CompressorBlockEntity.CYLINDER);
                log("t{} compressor {}: {} at {} bar, cartridges left {}", ticks, be.blend().label(), ScubaSetItem.gas(c).label(), String.format("%.0f", ScubaSetItem.bar(c)),
                        be.items.getItem(CompressorBlockEntity.CARTRIDGE).getCount());
            }
            log("t{} idle sub: passengers {}, lamps {}, removed {}", ticks, idle.getPassengers().size(), idle.lamps(), idle.isRemoved());
            log("t{} docked sub {} FE, dock fuel {}; idle sub with lamps used {} FE in {} s", ticks, docked.energy(), dock.fuel.getItem(0).getCount(),
                    idleStart - idle.energy(), ticks / 20);
        }
        if (ticks >= 1200) e.getServer().halt(false);
    }

    private static void log(String m, Object... a) {
        FtsDeepWaters.LOG.info("REVIEW " + m, a);
    }
}
