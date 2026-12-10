package dev.rdf453.ApothicAutoEnchant.table;

import java.util.Optional;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import dev.rdf453.ApothicAutoEnchant.util.FindBlock;
import dev.rdf453.ApothicAutoEnchant.util.XpTransfer;
import dev.shadowsoffire.apotheosis.ench.table.ApothEnchantTile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class TableBlockEntity extends ApothEnchantTile {
    private static final GameProfile GAME_PROFILE = new GameProfile(
            UUID.fromString("eab7b8eb-83a5-eb85-b8ec-9888ec9e8400"), "Chunsik");

    private final EnchantmentItemHandler inventory = new EnchantmentItemHandler(this::onInventoryChanged);
    private LazyOptional<IItemHandler> inventoryCapability = LazyOptional.of(() -> this.inventory);
    private EnchantMenu menu;

    boolean setAutoEnabled;
    boolean creativeAutomation;
    int toggleCost = -1;
    int xpTank;
    Optional<BlockPos> libraryPos = Optional.empty();
    Optional<BlockPos> chestPos = Optional.empty();

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "apothic_auto_enchanting");
    public static final RegistryObject<BlockEntityType<TableBlockEntity>> BLOCK_ENTITY_TYPE_HOLDER =
            BLOCK_ENTITIES.register("table_block_entity", () ->
                    BlockEntityType.Builder.of(TableBlockEntity::new, AutoEnchantingTableBlock.BLOCK_HOLDER.get())
                            .build(null));

    public TableBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    public int getxpTank() {
        return this.xpTank;
    }

    public EnchantmentItemHandler getInventory() {
        return this.inventory;
    }

    private void onInventoryChanged() {
        this.setChanged();
        if (this.menu != null) {
            this.menu.syncEnchantmentSlots(this.inventory);
        }
    }

    void setBaseFuel(ItemStack stack) {
        this.inv.setStackInSlot(0, stack);
    }

    ItemStack getBaseFuel() {
        return this.inv.getStackInSlot(0).copy();
    }

    @Override
    public void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        if (this.hasCustomName()) {
            tag.putString("CustomName", Component.Serializer.toJson(this.getCustomName()));
        }
        tag.putInt("ToggleCost", this.toggleCost);
        tag.putBoolean("SetAutoEnabled", this.setAutoEnabled);
        tag.putBoolean("CreativeAutomation", this.creativeAutomation);
        tag.putInt("XpTank", this.xpTank);
        tag.put("AutoInventory", this.inventory.serializeNBT());
        this.libraryPos.ifPresent(pos -> tag.putLong("LibraryPos", pos.asLong()));
        this.chestPos.ifPresent(pos -> tag.putLong("ChestPos", pos.asLong()));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("CustomName", 8)) {
            this.setCustomName(Component.Serializer.fromJson(tag.getString("CustomName")));
        }
        this.setAutoEnabled = tag.getBoolean("SetAutoEnabled");
        this.creativeAutomation = tag.getBoolean("CreativeAutomation");
        this.toggleCost = tag.contains("ToggleCost") ? tag.getInt("ToggleCost") : -1;
        this.xpTank = Math.max(0, tag.getInt("XpTank"));
        if (tag.contains("AutoInventory", 10)) {
            this.inventory.deserializeNBT(tag.getCompound("AutoInventory"));
        }
        this.libraryPos = tag.contains("LibraryPos", 4)
                ? Optional.of(BlockPos.of(tag.getLong("LibraryPos"))) : Optional.empty();
        this.chestPos = tag.contains("ChestPos", 4)
                ? Optional.of(BlockPos.of(tag.getLong("ChestPos"))) : Optional.empty();
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, net.minecraft.core.Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER) {
            return this.inventoryCapability.cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        this.inventoryCapability.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        this.inventoryCapability = LazyOptional.of(() -> this.inventory);
    }

    public void costSetter(int id) {
        AutomationUtils.costSetter(this, id);
    }

    public void toggleAutoEnabled(Player player) {
        AutomationUtils.toggleAutoEnabled(this, player);
    }

    public void inject10Lv(Player player) {
        AutomationUtils.inject10Lv(this, player);
    }

    public void injectAllLv(Player player) {
        AutomationUtils.injectAllLv(this, player);
    }

    public void eject10Lv(Player player) {
        AutomationUtils.eject10Lv(this, player);
    }

    public void ejectAllLv(Player player) {
        AutomationUtils.ejectAllLv(this, player);
    }

    public Level tableLevel() {
        return this.getLevel();
    }

    private void finder() {
        Level level = this.getLevel();
        if (level == null) {
            return;
        }
        if (this.libraryPos.filter(pos -> level.getBlockEntity(pos) instanceof dev.shadowsoffire.apotheosis.ench.library.EnchLibraryTile).isEmpty()) {
            this.libraryPos = FindBlock.findLibraryPos(this.getBlockPos(), level);
        }
        if (this.chestPos.filter(pos -> FindBlock.isStorage(level.getBlockEntity(pos))).isEmpty()) {
            this.chestPos = FindBlock.findChestPos(this.getBlockPos(), level);
        }
    }

    private FakePlayer summonChunSik(ServerLevel level) {
        return FakePlayerFactory.get(level, GAME_PROFILE);
    }

    private EnchantMenu getMenu(ServerLevel level, FakePlayer player) {
        if (this.menu == null) {
            this.menu = new EnchantMenu(
                    0,
                    player.getInventory(),
                    this.getBlockPos(),
                    this);
        }
        return this.menu;
    }

    private boolean bring(EnchantMenu menu) {
        if (menu.getSlot(1).getItem().getCount() < 3 && !AutomationUtils.bringFuel(this, menu)) {
            this.setAutoEnabled = false;
            this.setChanged();
            return false;
        }
        if (!menu.getSlot(0).hasItem() && !AutomationUtils.bringBook(this, menu)) {
            this.setAutoEnabled = false;
            this.setChanged();
            return false;
        }
        menu.syncEnchantmentSlots(this.inventory);
        return true;
    }

    private void doEnchant() {
        if (!this.setAutoEnabled || this.toggleCost == -1) {
            return;
        }
        this.finder();

        if (this.getLevel() instanceof ServerLevel serverLevel) {
            FakePlayer player = this.summonChunSik(serverLevel);
            player.setPosRaw(this.worldPosition.getX(), this.worldPosition.getY(), this.worldPosition.getZ());
            EnchantMenu menu = this.getMenu(serverLevel, player);
            player.getAbilities().instabuild = this.creativeAutomation;

            if (!this.bring(menu)) {
                return;
            }

            int storedXp = Math.max(0, this.xpTank);
            int fakePlayerXp = XpTransfer.getTotalExperience(player);
            player.giveExperiencePoints(storedXp - fakePlayerXp);
            boolean success = menu.clickMenuButton(player, this.toggleCost);
            menu.syncStorageFromEnchantmentSlots();

            this.xpTank = this.creativeAutomation ? storedXp : XpTransfer.getTotalExperience(player);
            if (success) {
                AutomationUtils.doTransfer(this, menu);
            }
            this.setChanged();
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        if (blockEntity instanceof TableBlockEntity table) {
            table.doEnchant();
        }
    }
}
