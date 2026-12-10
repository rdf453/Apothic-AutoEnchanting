package dev.rdf453.ApothicAutoEnchant.table;

import dev.rdf453.ApothicAutoEnchant.util.XpTransfer;
import dev.shadowsoffire.apotheosis.ench.library.EnchLibraryTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;

public final class AutomationUtils {
    private static final int IO_SLOT = EnchantmentItemHandler.IO_SLOT;
    private static final int FUEL_SLOT = EnchantmentItemHandler.FUEL_SLOT;

    private AutomationUtils() {
    }

    public static void costSetter(TableBlockEntity table, int id) {
        table.toggleCost = id;
        table.setChanged();
    }

    public static void toggleAutoEnabled(TableBlockEntity table, Player player) {
        table.setAutoEnabled = !table.setAutoEnabled;
        table.creativeAutomation = table.setAutoEnabled && player.getAbilities().instabuild;
        table.setChanged();
    }

    public static void inject10Lv(TableBlockEntity table, Player player) {
        int levelsToTransfer = Math.min(10, Math.max(0, player.experienceLevel));
        if (levelsToTransfer == 0) {
            return;
        }
        int currentXp = XpTransfer.getTotalExperience(player);
        int remainingXp = XpTransfer.getXpForLevelWithProgress(
                player, player.experienceLevel - levelsToTransfer);
        int transferred = currentXp - remainingXp;
        if (transferred > 0) {
            table.xpTank += transferred;
            player.giveExperiencePoints(-transferred);
            table.setChanged();
        }
    }

    public static void injectAllLv(TableBlockEntity table, Player player) {
        int transferred = XpTransfer.getTotalExperience(player);
        if (transferred > 0) {
            table.xpTank += transferred;
            player.giveExperiencePoints(-transferred);
            table.setChanged();
        }
    }

    public static void eject10Lv(TableBlockEntity table, Player player) {
        if (table.xpTank <= 0) {
            return;
        }
        int currentXp = XpTransfer.getTotalExperience(player);
        int targetXp = XpTransfer.getXpForLevelWithProgress(player, player.experienceLevel + 10);
        int needed = targetXp - currentXp;
        if (needed > 0 && table.xpTank >= needed) {
            table.xpTank -= needed;
            player.giveExperiencePoints(needed);
            table.setChanged();
        }
    }

    public static void ejectAllLv(TableBlockEntity table, Player player) {
        int transferred = Math.max(0, table.xpTank);
        player.giveExperiencePoints(transferred);
        table.xpTank = 0;
        table.setChanged();
    }

    public static void doTransfer(TableBlockEntity table, EnchantMenu menu) {
        if (table.libraryPos.isEmpty() || table.tableLevel() == null) {
            return;
        }
        BlockEntity blockEntity = table.tableLevel().getBlockEntity(table.libraryPos.get());
        if (blockEntity instanceof EnchLibraryTile library) {
            ItemStack result = menu.getEnchantmentItemResult();
            if (result.is(Items.ENCHANTED_BOOK)) {
                library.depositBook(result);
                menu.getSlot(IO_SLOT).set(ItemStack.EMPTY);
            }
        }
    }

    public static boolean bringFuel(TableBlockEntity table, EnchantMenu menu) {
        return transferFromChest(table, FUEL_SLOT, Items.LAPIS_LAZULI, 64);
    }

    public static boolean bringBook(TableBlockEntity table, EnchantMenu menu) {
        return transferFromChest(table, IO_SLOT, Items.BOOK, 1);
    }

    private static boolean transferFromChest(TableBlockEntity table, int targetSlot,
            net.minecraft.world.item.Item item, int requested) {
        if (table.chestPos.isEmpty() || table.tableLevel() == null) {
            return false;
        }
        Level level = table.tableLevel();
        BlockEntity chestEntity = level.getBlockEntity(table.chestPos.get());
        IItemHandler chest = chestEntity == null ? null
                : chestEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.DOWN).orElse(null);
        if (chest == null) {
            return false;
        }

        EnchantmentItemHandler target = table.getInventory();
        for (int slot = 0; slot < chest.getSlots(); slot++) {
            ItemStack available = chest.getStackInSlot(slot);
            if (available.isEmpty() || !available.is(item)) {
                continue;
            }

            int amount = Math.min(requested, available.getCount());
            ItemStack candidate = available.copy();
            candidate.setCount(amount);
            ItemStack simulatedRemainder = target.insertItem(targetSlot, candidate, true);
            int insertable = amount - simulatedRemainder.getCount();
            if (insertable <= 0) {
                continue;
            }

            ItemStack extracted = chest.extractItem(slot, insertable, false);
            ItemStack remainder = target.insertItem(targetSlot, extracted, false);
            if (!remainder.isEmpty()) {
                ItemStack returned = chest.insertItem(slot, remainder, false);
                if (!returned.isEmpty()) {
                    BlockPos tablePos = table.getBlockPos();
                    net.minecraft.world.level.block.Block.popResource(level, tablePos, returned);
                }
            }
            if (extracted.getCount() > remainder.getCount()) {
                table.setChanged();
                return true;
            }
        }
        return false;
    }
}
