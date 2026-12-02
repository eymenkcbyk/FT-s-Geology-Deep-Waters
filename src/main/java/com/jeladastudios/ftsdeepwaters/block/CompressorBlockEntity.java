package com.jeladastudios.ftsdeepwaters.block;

import com.jeladastudios.ftsdeepwaters.dive.Gas;
import com.jeladastudios.ftsdeepwaters.item.Cylinder;
import com.jeladastudios.ftsdeepwaters.item.ScubaSetItem;
import com.jeladastudios.ftsdeepwaters.registry.ModBlockEntities;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.items.wrapper.InvWrapper;

/**
 * A breathing-gas compressor: a cylinder on the filling whip, a small engine that burns furnace fuel or takes Forge
 * Energy from cables. Fills a 12 litre cylinder from empty in about eight seconds: with air, or blended to nitrox
 * (EAN32) with oxygen cartridges, or to trimix 18/45 with helium cartridges.
 */
public final class CompressorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int CYLINDER = 0, FUEL = 1, CARTRIDGE = 2;
    /** Bar of a mix one cartridge makes: two cartridges a full cylinder. */
    private static final double BAR_PER_CARTRIDGE = 100.0;
    /** Forge Energy a tick while filling; the engine makes the same while it burns. */
    private static final int DRAW = 40;
    /** Litres of free air a tick: 12 litres to 200 bar is 2400 litres, so 160 ticks. */
    private static final double LITRES_PER_TICK = 15.0;
    /** Ticks of burning a furnace's tick of fuel gives: an engine is hungrier than a furnace. */
    private static final double BURN_RATE = 0.5;

    private final Battery energy = new Battery();
    private final LazyOptional<EnergyStorage> energyCap = LazyOptional.of(() -> energy);
    public final SimpleContainer items = new SimpleContainer(3) {
        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return switch (slot) {
                case CYLINDER -> accepts(stack, blend());
                case FUEL -> ForgeHooks.getBurnTime(stack, null) > 0;
                default -> isCartridge(stack);
            };
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            CompressorBlockEntity.this.setChanged();
        }
    };
    private final LazyOptional<InvWrapper> itemCap = LazyOptional.of(() -> new InvWrapper(items));
    private int burn, burnTotal;
    /** Which of {@link Gas#BLENDS} the compressor makes, and bar blended since the last cartridge went in. */
    private int mix;
    private double credit;
    private boolean intake = true;

    /** What the screen shows: energy, burn left, burn total, tenths of a bar, intake clear. */
    public final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> energy.getEnergyStored();
                case 1 -> burn;
                case 2 -> burnTotal;
                case 3 -> (int) Math.round(ScubaSetItem.bar(items.getItem(CYLINDER)) * 10);
                case 4 -> intake ? 1 : 0;
                case 5 -> mix;
                case 6 -> (int) Math.round(credit);
                default -> 0;
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return 7;
        }
    };

    /** Takes power in from any side and gives none back out. */
    private static final class Battery extends EnergyStorage {
        Battery() {
            super(20000, 400, 0);
        }

        void use(int amount) {
            energy = Math.max(0, energy - amount);
        }

        void add(int amount) {
            energy = Math.min(capacity, energy + amount);
        }
    }

    public CompressorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPRESSOR.get(), pos, state);
    }

    public Gas blend() {
        return Gas.BLENDS[Math.floorMod(mix, Gas.BLENDS.length)];
    }

    /** The cartridge a blend takes: oxygen for nitrox, helium for trimix; none for air. */
    @Nullable
    private net.minecraft.world.item.Item cartridgeFor(Gas gas) {
        if (gas.isAir()) return null;
        return gas.helium() > 0.0 ? com.jeladastudios.ftsdeepwaters.registry.ModItems.HELIUM_CARTRIDGE.get() : com.jeladastudios.ftsdeepwaters.registry.ModItems.OXYGEN_CARTRIDGE.get();
    }

    public static boolean isCartridge(ItemStack s) {
        return s.is(com.jeladastudios.ftsdeepwaters.registry.ModItems.OXYGEN_CARTRIDGE.get()) || s.is(com.jeladastudios.ftsdeepwaters.registry.ModItems.HELIUM_CARTRIDGE.get());
    }

    /** The screen's buttons: 0 steps the blend, 1 vents the cylinder. */
    public void button(int id) {
        if (id == 0) {
            mix = Math.floorMod(mix + 1, Gas.BLENDS.length);
            credit = 0;
        } else if (id == 1) {
            ItemStack c = items.getItem(CYLINDER);
            if (c.getItem() instanceof Cylinder) ScubaSetItem.fill(c, ScubaSetItem.gas(c), 0);
            if (level != null) level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6F, 0.7F);
        }
        setChanged();
    }

    public static void tick(Level level, BlockPos pos, BlockState state, CompressorBlockEntity be) {
        ItemStack cylinder = be.items.getItem(CYLINDER);
        Gas gas = be.blend();
        boolean sameGas = cylinder.getItem() instanceof Cylinder && (ScubaSetItem.bar(cylinder) <= 1.0 || ScubaSetItem.gas(cylinder).same(gas));
        boolean wants = sameGas && ScubaSetItem.bar(cylinder) < ScubaSetItem.WORKING - 0.01;
        // A blend needs its gas on hand: one cartridge buys a hundred bar of it.
        net.minecraft.world.item.Item needs = be.cartridgeFor(gas);
        if (wants && needs != null && be.credit <= 0.0) {
            ItemStack cart = be.items.getItem(CARTRIDGE);
            if (cart.is(needs)) {
                cart.shrink(1);
                be.credit += BAR_PER_CARTRIDGE;
                be.setChanged();
            } else {
                wants = false;
            }
        }
        if (level.getGameTime() % 20 == 0) be.intake = be.intakeClear();
        // The engine: burns only when there is work and the battery cannot pay for it.
        if (be.burn > 0) {
            be.burn--;
            be.energy.add(DRAW);
        } else if (wants && be.energy.getEnergyStored() < DRAW) {
            ItemStack fuel = be.items.getItem(FUEL);
            int t = (int) (ForgeHooks.getBurnTime(fuel, null) * BURN_RATE);
            if (t > 0) {
                be.burn = be.burnTotal = t;
                ItemStack rest = fuel.getCraftingRemainingItem();
                fuel.shrink(1);
                if (fuel.isEmpty() && !rest.isEmpty()) be.items.setItem(FUEL, rest);
                be.setChanged();
            }
        }
        boolean running = false;
        if (wants && be.intake && be.energy.getEnergyStored() >= DRAW && cylinder.getItem() instanceof Cylinder set) {
            be.energy.use(DRAW);
            double before = ScubaSetItem.bar(cylinder);
            double after = Math.min(ScubaSetItem.WORKING, before + LITRES_PER_TICK / set.litres());
            ScubaSetItem.fill(cylinder, gas, after);
            if (needs != null) be.credit -= after - before;
            running = true;
            if (level.getGameTime() % 30 == 0) level.playSound(null, pos, SoundEvents.BEEHIVE_WORK, SoundSource.BLOCKS, 0.5F, 0.6F);
            if (after >= ScubaSetItem.WORKING - 0.01) level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1.6F);
        }
        boolean lit = running || be.burn > 0;
        if (state.getValue(CompressorBlock.RUNNING) != lit) level.setBlock(pos, state.setValue(CompressorBlock.RUNNING, lit), 3);
        if (running) be.setChanged();
    }

    /** Air for a diver's cylinder comes from open air: an intake under water would fill it with water. */
    private boolean intakeClear() {
        for (Direction d : Direction.values()) {
            if (d == Direction.DOWN) continue;
            if (level.getBlockState(worldPosition.relative(d)).isAir()) return !level.getFluidState(worldPosition.above()).isSource();
        }
        return false;
    }

    /** Any cylinder goes on the whip; one holding another mix must be vented before it is filled. */
    public static boolean accepts(ItemStack stack, Gas blend) {
        return stack.getItem() instanceof Cylinder;
    }

    /** The cylinder holds another mix than the one selected, and is not empty. */
    public boolean wrongGas() {
        ItemStack c = items.getItem(CYLINDER);
        return c.getItem() instanceof Cylinder && ScubaSetItem.bar(c) > 1.0 && !ScubaSetItem.gas(c).same(blend());
    }

    public void drop() {
        if (level != null) Containers.dropContents(level, worldPosition, items);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.fts_deepwaters.compressor");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new CompressorMenu(id, inv, items, data, worldPosition);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("energy", energy.serializeNBT());
        tag.putInt("burn", burn);
        tag.putInt("burnTotal", burnTotal);
        tag.putInt("mix", mix);
        tag.putDouble("credit", credit);
        net.minecraft.core.NonNullList<ItemStack> list = net.minecraft.core.NonNullList.withSize(3, ItemStack.EMPTY);
        for (int i = 0; i < 3; i++) list.set(i, items.getItem(i));
        ContainerHelper.saveAllItems(tag, list);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("energy")) energy.deserializeNBT(tag.get("energy"));
        burn = tag.getInt("burn");
        burnTotal = tag.getInt("burnTotal");
        mix = tag.getInt("mix");
        credit = tag.getDouble("credit");
        net.minecraft.core.NonNullList<ItemStack> list = net.minecraft.core.NonNullList.withSize(3, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, list);
        for (int i = 0; i < 3; i++) items.setItem(i, list.get(i));
        // Worlds from before the screen kept the cylinder on its own.
        if (tag.contains("cylinder") && items.getItem(CYLINDER).isEmpty()) items.setItem(CYLINDER, ItemStack.of(tag.getCompound("cylinder")));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ENERGY) return energyCap.cast();
        if (cap == ForgeCapabilities.ITEM_HANDLER) return itemCap.cast();
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        energyCap.invalidate();
        itemCap.invalidate();
    }
}
