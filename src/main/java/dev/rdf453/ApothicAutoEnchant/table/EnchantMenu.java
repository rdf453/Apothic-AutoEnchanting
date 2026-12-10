package dev.rdf453.ApothicAutoEnchant.table;

import dev.rdf453.ApothicAutoEnchant.ApothicAutoEnchanting;
import dev.rdf453.ApothicAutoEnchant.util.XpTransfer;
import dev.shadowsoffire.apotheosis.ench.table.ApothEnchantmentMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.Util;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.Tags;
import net.minecraftforge.items.SlotItemHandler;
import net.minecraftforge.network.IContainerFactory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import java.lang.reflect.Field;

public class EnchantMenu extends ApothEnchantmentMenu {
    private static final int IO_SLOT = EnchantmentItemHandler.IO_SLOT;
    private static final int FUEL_SLOT = EnchantmentItemHandler.FUEL_SLOT;
    private static final int XP_LEVEL_DATA = 0;
    private static final int ACTIVATION_DATA = 1;
    private static final int COST_SETTER = 2;
    private static final int ETERNA_DATA = 3;
    private static final int QUANTA_DATA = 4;
    private static final int ARCANA_DATA = 5;

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, ApothicAutoEnchanting.MODID);
    public static final RegistryObject<MenuType<EnchantMenu>> AUTO_ENCHANT_MENU = MENUS.register(
            "auto_enchant_menu",
            () -> net.minecraftforge.common.extensions.IForgeMenuType.create(
                    (IContainerFactory<EnchantMenu>) (id, inventory, data) ->
                            new EnchantMenu(id, inventory, data.readBlockPos())));

    private final BlockPos tablePos;
    private final TableBlockEntity blockEntity;
    private final SimpleContainerData automationData = new SimpleContainerData(6);
    private final Container enchantmentContainer;
    private final boolean serverSide;

    public EnchantMenu(int id, Inventory inventory, BlockPos pos) {
        this(id, inventory, pos, requireTableBlockEntity(inventory.player, pos));
    }

    EnchantMenu(int id, Inventory inventory, BlockPos pos, TableBlockEntity blockEntity) {
        super(id, inventory, ContainerLevelAccess.create(inventory.player.level(), pos), blockEntity);
        this.tablePos = pos;
        this.blockEntity = blockEntity;
        this.enchantmentContainer = findEnchantContainer(this);
        this.serverSide = inventory.player.level() instanceof ServerLevel;
        this.slots.clear();

        this.addSecretSlot(new SlotItemHandler(blockEntity.getInventory(), IO_SLOT, 15, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return true;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public void setChanged() {
                super.setChanged();
                syncEnchantmentSlots(blockEntity.getInventory());
            }
        });
        this.addSecretSlot(new SlotItemHandler(blockEntity.getInventory(), FUEL_SLOT, 35, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Tags.Items.ENCHANTING_FUELS);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                syncEnchantmentSlots(blockEntity.getInventory());
            }
        });
        this.initCommon(inventory);
        this.addDataSlots(this.automationData);
        if (this.serverSide) {
            this.syncEnchantmentSlots(blockEntity.getInventory());
        }
    }

    private static TableBlockEntity requireTableBlockEntity(Player player, BlockPos pos) {
        BlockEntity blockEntity = player.level().getBlockEntity(pos);
        if (blockEntity instanceof TableBlockEntity table) {
            return table;
        }
        throw new IllegalStateException("Auto enchanting table block entity missing at " + pos);
    }

    private static Container findEnchantContainer(EnchantMenu menu) {
        try {
            Field field = net.minecraft.world.inventory.EnchantmentMenu.class.getDeclaredField("enchantSlots");
            field.setAccessible(true);
            return (Container) field.get(menu);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not access the vanilla enchantment container", exception);
        }
    }

    public void syncEnchantmentSlots(EnchantmentItemHandler handler) {
        if (!this.serverSide) {
            return;
        }
        this.enchantmentContainer.setItem(IO_SLOT, handler.getStackInSlot(IO_SLOT).copy());
        this.blockEntity.setBaseFuel(handler.getStackInSlot(FUEL_SLOT).copy());
        this.slotsChanged(this.enchantmentContainer);
        this.blockEntity.setChanged();
    }

    void syncStorageFromEnchantmentSlots() {
        EnchantmentItemHandler inventory = this.blockEntity.getInventory();
        inventory.setStackInSlot(IO_SLOT, this.enchantmentContainer.getItem(IO_SLOT).copy());
        inventory.setStackInSlot(FUEL_SLOT, this.blockEntity.getBaseFuel());
    }

    private void initCommon(Inventory inventory) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                this.addSecretSlot(new Slot(inventory, column + row * 9 + 9,
                        8 + column * 18, 84 + row * 18 + 31));
            }
        }
        for (int slot = 0; slot < 9; slot++) {
            this.addSecretSlot(new Slot(inventory, slot, 8 + slot * 18, 142 + 31));
        }
    }

    @Override
    public MenuType<?> getType() {
        return AUTO_ENCHANT_MENU.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < -1 || id >= 11) {
            Util.logAndPauseIfInIde(player.getName().getString() + " pressed invalid button id: " + id);
            return false;
        }

        if (id >= 0 && id <= 2) {
            if (!player.getAbilities().instabuild) {
                return super.clickMenuButton(player, id);
            }
            int experienceLevel = player.experienceLevel;
            int totalExperience = player.totalExperience;
            float experienceProgress = player.experienceProgress;
            try {
                return super.clickMenuButton(player, id);
            } finally {
                player.experienceLevel = experienceLevel;
                player.totalExperience = totalExperience;
                player.experienceProgress = experienceProgress;
            }
        }

        switch (id) {
            case -1:
                this.blockEntity.costSetter(-1);
                break;
            case 3, 4, 5:
                this.blockEntity.costSetter(id - 3);
                break;
            case 6:
                this.blockEntity.injectAllLv(player);
                break;
            case 7:
                this.blockEntity.inject10Lv(player);
                break;
            case 8:
                this.blockEntity.eject10Lv(player);
                break;
            case 9:
                this.blockEntity.ejectAllLv(player);
                break;
            case 10:
                this.blockEntity.toggleAutoEnabled(player);
                break;
            default:
                return false;
        }
        return true;
    }

    public ItemStack getEnchantmentItemResult() {
        return this.enchantmentContainer.getItem(IO_SLOT);
    }

    public int getDisplayedXpLevel() {
        return this.automationData.get(XP_LEVEL_DATA);
    }

    public boolean getDisplayedActivation() {
        return this.automationData.get(ACTIVATION_DATA) != 0;
    }

    public int getCostSetter() {
        return this.automationData.get(COST_SETTER);
    }

    public float getDisplayedEterna() {
        return this.automationData.get(ETERNA_DATA) / 100.0F;
    }

    public float getDisplayedQuanta() {
        return this.automationData.get(QUANTA_DATA) / 100.0F;
    }

    public float getDisplayedArcana() {
        return this.automationData.get(ARCANA_DATA) / 100.0F;
    }

    @Override
    public void broadcastChanges() {
        if (this.serverSide) {
            this.automationData.set(XP_LEVEL_DATA,
                    XpTransfer.getLevelForExperience(this.blockEntity.xpTank));
            this.automationData.set(ACTIVATION_DATA, this.blockEntity.setAutoEnabled ? 1 : 0);
            this.automationData.set(COST_SETTER, this.blockEntity.toggleCost);
            this.automationData.set(ETERNA_DATA, Math.round(this.stats.eterna() * 100));
            this.automationData.set(QUANTA_DATA, Math.round(this.stats.quanta() * 100));
            this.automationData.set(ARCANA_DATA, Math.round(this.stats.arcana() * 100));
        }
        super.broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        return AbstractContainerMenu.stillValid(
                ContainerLevelAccess.create(player.level(), this.tablePos),
                player,
                AutoEnchantingTableBlock.BLOCK_HOLDER.get());
    }

}
