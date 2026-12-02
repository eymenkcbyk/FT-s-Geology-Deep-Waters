package com.jeladastudios.ftsdeepwaters.boss;

import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** How one mythic creature fights: what it does each tick, what hurts it, what it leaves behind. */
public interface BossBrain {
    static BossBrain of(String id) {
        return switch (id) {
            case "kraken" -> new Kraken();
            case "megalodon" -> new Megalodon();
            case "leviathan" -> new Leviathan();
            case "charybdis" -> new Charybdis();
            case "sea_serpent" -> new SeaSerpent();
            case "siren" -> new Siren();
            default -> new TrenchCrawler();
        };
    }

    BossEvent.BossBarColor colour();

    default boolean darkens() {
        return false;
    }

    void tick(BossCreature b);

    /** Health has fallen past a third (phase 1) or two thirds (phase 2). */
    default void phase(BossCreature b, int phase) {
    }

    default float damageTaken(BossCreature b, DamageSource source, float amount) {
        return amount;
    }

    /** Nobody has come near it for a while and it goes back where it came from. */
    default void leave(BossCreature b) {
    }

    List<ItemStack> trophies(BossCreature b, int looting);

    // ---------------------------------------------------------------- shared moves

    /** A harpoon or a torpedo: weapons made for the deep. */
    static boolean deepWeapon(DamageSource source) {
        Entity e = source.getDirectEntity();
        return e instanceof Harpoon || e instanceof Torpedo || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);
    }

    /** Pulls (positive) or throws (negative) an entity towards a point, as a current would. */
    static void pull(Entity e, Vec3 to, double strength) {
        Vec3 d = to.subtract(e.position());
        double len = Math.max(1.0, d.length());
        e.setDeltaMovement(e.getDeltaMovement().add(d.scale(strength / len)));
        e.hurtMarked = true;
    }

    static void burst(BossCreature b, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        b.server().sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    /** A line of particles from a to b: a jet, a tentacle's sweep. */
    static void line(BossCreature b, ParticleOptions particle, Vec3 from, Vec3 to, double step) {
        Vec3 d = to.subtract(from);
        int n = (int) Math.max(1, d.length() / step);
        for (int i = 0; i <= n; i++) {
            Vec3 p = from.add(d.scale((double) i / n));
            b.server().sendParticles(particle, p.x, p.y, p.z, 1, 0.05, 0.05, 0.05, 0.0);
        }
    }

    static Vec3 around(Vec3 centre, double angle, double radius, double dy) {
        return centre.add(Math.cos(angle) * radius, dy, Math.sin(angle) * radius);
    }

    static boolean sealedIn(Player p) {
        return p.getVehicle() instanceof com.jeladastudios.ftsdeepwaters.vehicle.Submarine;
    }
}
