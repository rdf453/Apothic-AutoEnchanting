package dev.rdf453.ApothicAutoEnchant.table;

import dev.rdf453.ApothicAutoEnchant.ApothicAutoEnchanting;
import dev.rdf453.ApothicAutoEnchant.util.XpTransfer;
import dev.shadowsoffire.apothic_enchanting.table.ApothEnchantmentMenu;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableItemHandler;
import dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;

public class EnchantMenu extends ApothEnchantmentMenu  {
    private static final int IO_SLOT = 0;
    private static final int FUEL_SLOT = 1;

    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU,
            ApothicAutoEnchanting.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<EnchantMenu>> AUTO_ENCHANT_MENU = MENUS.register(
            "auto_enchant_menu",
            () -> IMenuTypeExtension.create((id, inv, data) -> new EnchantMenu(id, inv, data.readBlockPos())));

    private final BlockPos tablePos;
    private TableBlockEntity be;
    //스크린과 연결용 simpleDataContainer
    private static final int XP_LEVEL_DATA = 0;
    private static final int ACTIVATION_DATA = 1;
    private static final int COST_SETTER = 2;
    private static final int ETERNA_DATA = 3;
    private static final int QUANTA_DATA = 4;
    private static final int ARCANA_DATA = 5;
    private final SimpleContainerData automationData = new SimpleContainerData(6);
    private Container enchantmentContainer;
    private final boolean serverSide;
    public EnchantMenu(int id, Inventory inv, BlockPos pos) {
        this(id, inv, ContainerLevelAccess.create(inv.player.level(), pos), resolveHandler(inv, pos), pos);
    }
    //아오씨발 뭘 건들여야해
    public EnchantMenu(int id, Inventory inv, ContainerLevelAccess wPos, EnchantmentItemHandler teInv, BlockPos pos) {
        super(id, inv, wPos, new EnchantmentTableItemHandler(), pos);
        this.tablePos = pos;
        this.be = resolveTableBe(inv.player, pos);
        this.enchantmentContainer = resolveEnchantmentContainer();
        this.serverSide = inv.player.level() instanceof ServerLevel;
        this.slots.clear();
        this.addSecretSlot(new ResourceHandlerSlot(teInv,
                (index, resource, amount) -> setHandlerSlot(teInv, index, resource, amount), IO_SLOT, 15, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return true;
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        this.addSecretSlot(new ResourceHandlerSlot(teInv,
                (index, resource, amount) -> setHandlerSlot(teInv, index, resource, amount), FUEL_SLOT, 35, 47) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Tags.Items.ENCHANTING_FUELS);
            }
        });
        initCommon(inv);
        this.addDataSlots(this.automationData);
        if(inv.player.level() instanceof ServerLevel) {
            syncEnchantmentSlots(teInv);
        }
    }

    private Container resolveEnchantmentContainer() {
        try {
            java.lang.reflect.Field field = EnchantmentMenu.class.getDeclaredField("enchantSlots");
            field.setAccessible(true);
            return (Container) field.get(this);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not access the vanilla enchantment container", exception);
        }
    }

    public void syncEnchantmentSlots(EnchantmentItemHandler handler) {
        if(this.be == null || !(this.be.tableLevel() instanceof ServerLevel)) {
            return;
        }
        this.enchantmentContainer.setItem(IO_SLOT, this.getSlot(IO_SLOT).getItem().copy());
        this.enchantmentContainer.setItem(FUEL_SLOT, this.getSlot(FUEL_SLOT).getItem().copy());
        this.slotsChanged(this.enchantmentContainer);
    }

    private void setHandlerSlot(EnchantmentItemHandler handler, int index, ItemResource resource, int amount) {
        handler.set(index, resource, amount);

        if(!this.serverSide) {
            return;
        }


        ItemStack stack = amount == 0 ? ItemStack.EMPTY : resource.toStack(amount);
        this.enchantmentContainer.setItem(index, stack);
        this.slotsChanged(this.enchantmentContainer);

        if (this.be != null) {
            this.be.setChanged();
        }
    }

    private static EnchantmentItemHandler resolveHandler(Inventory inv, BlockPos pos) {
        TableBlockEntity table = resolveTableBe(inv.player, pos);
        return table == null ? new EnchantmentItemHandler() : table.getData(EnchantmentItemHandler.TYPE);
    }

    public ItemStack getEnchantmentItemResult() {
        return this.enchantmentContainer.getItem(IO_SLOT);
    }

    private static TableBlockEntity resolveTableBe(Player player, BlockPos pos) {
        if (player == null || player.level() == null)
            return null;

        BlockEntity blockEntity = player.level().getBlockEntity(pos);
        if (blockEntity instanceof TableBlockEntity tableBlockEntity) {
            return tableBlockEntity;
        }
        return null;
    }

    private void initCommon(Inventory inv) {
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSecretSlot(new Slot(inv, j + i * 9 + 9, 8 + j * 18, 84 + i * 18 + 31));
            }
        }
        for (int k = 0; k < 9; ++k) {
            this.addSecretSlot(new Slot(inv, k, 8 + k * 18, 142 + 31));
        }
    }

    // 메뉴타입 반환
    @Override
    public MenuType<?> getType() {
        return AUTO_ENCHANT_MENU.get();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < -1 || id >= 11) {
            Util.logAndPauseIfInIde(player.getName() + " pressed invalid button id: " + id);
            return false;
        }

        // * 버튼 id 3~5 자동부여 레벨 선택
        // id 6~9 xp 삽입 추출
        // id 10 자동화 기능 토글 */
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

        if (this.be == null) {
            Util.logAndPauseIfInIde(
                    "TableBlockEntity is null at " + this.tablePos + " for player " + player.getName().getString());
            return false;
        }

        switch (id) {
            case -1:
                this.be.costSetter(-1);
                break;
            case 3, 4, 5:
                this.be.costSetter(id - 3);
                break;
            case 6:
                this.be.injectAllLv(player);
                break;

            case 7:
                this.be.inject10Lv(player);
                break;
            case 8:
                this.be.eject10Lv(player);
                break;
            case 9:
                this.be.ejectAllLv(player);
                break;

            case 10:
                this.be.toggleAutoEnabled(player);
                break;

            default:
                this.be.costSetter(-1);
                return false;

        }
        return true;
    }

    // 현재 블럭이 소지중인 레벨 표시
    public int getLevel() {
        if (this.be == null)
            return 0;

        return XpTransfer.getLevelForExperience(be.xpTank);
    }

    public boolean getOn() {
        if (this.be == null)
            return false;

        return be.setAutoEnabled;
    }

    // [0] 레벨 [1] 활성화 여부
    @Override
    public void broadcastChanges() {
        if (this.be != null
                && this.be.tableLevel() instanceof ServerLevel) {
            this.automationData.set(
                    XP_LEVEL_DATA,
                    XpTransfer.getLevelForExperience(this.be.xpTank));
            this.automationData.set(
                    ACTIVATION_DATA,
                    be.setAutoEnabled ? 1 : 0);
            this.automationData.set(
                    COST_SETTER,
                    be.toggleCost);
            if (this.getSlot(IO_SLOT).getItem().isEmpty()) {
                this.setStats(EnchantmentTableStats.gatherStats(
                        this.player.level(), this.tablePos, 1));
            }
            this.automationData.set(ETERNA_DATA, Math.round(this.stats.eterna(this.player) * 100));
            this.automationData.set(QUANTA_DATA, Math.round(this.stats.quanta() * 100));
            this.automationData.set(ARCANA_DATA, Math.round(this.stats.arcana() * 100));
        }

        super.broadcastChanges();
    }

    // containerData로 스크린과 서버 동기화 시도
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

}
