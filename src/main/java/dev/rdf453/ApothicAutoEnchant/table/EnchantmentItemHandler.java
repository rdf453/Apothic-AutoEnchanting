package dev.rdf453.ApothicAutoEnchant.table;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemStackHandler;

public class EnchantmentItemHandler extends ItemStackHandler {
    public static final int IO_SLOT = 0;
    public static final int FUEL_SLOT = 1;

    private final Runnable contentsChanged;

    public EnchantmentItemHandler() {
        this(() -> {});
    }

    public EnchantmentItemHandler(Runnable contentsChanged) {
        super(2);
        this.contentsChanged = contentsChanged;
    }

    @Override
    protected void onContentsChanged(int slot) {
        this.contentsChanged.run();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return switch (slot) {
            case IO_SLOT -> stack.is(Items.BOOK) || stack.is(Items.ENCHANTED_BOOK);
            case FUEL_SLOT -> stack.is(Items.LAPIS_LAZULI);
            default -> false;
        };
    }

    @Override
    public int getSlotLimit(int slot) {
        return switch (slot) {
            case IO_SLOT -> 1;
            case FUEL_SLOT -> 64;
            default -> 0;
        };
    }
}
