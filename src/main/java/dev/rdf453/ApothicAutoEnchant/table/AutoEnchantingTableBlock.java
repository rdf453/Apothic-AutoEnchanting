package dev.rdf453.ApothicAutoEnchant.table;

import javax.annotation.Nullable;

import dev.shadowsoffire.apotheosis.ench.table.ApothEnchantBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.EnchantmentTableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class AutoEnchantingTableBlock extends ApothEnchantBlock {
    public AutoEnchantingTableBlock() {
        super();
    }

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, "apothic_auto_enchanting");
    public static final DeferredRegister<net.minecraft.world.item.Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "apothic_auto_enchanting");

    public static final RegistryObject<AutoEnchantingTableBlock> BLOCK_HOLDER =
            BLOCKS.register("auto_enchanting_table", AutoEnchantingTableBlock::new);
    public static final RegistryObject<BlockItem> BLOCK_ITEM = ITEMS.register("auto_enchanting_table",
            () -> new BlockItem(BLOCK_HOLDER.get(), new net.minecraft.world.item.Item.Properties()));

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TableBlockEntity(pos, state);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (state.getBlock() != newState.getBlock()) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof TableBlockEntity table) {
                if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
                    IItemHandler inventory = table.getInventory();
                    for (int slot = 0; slot < inventory.getSlots(); slot++) {
                        net.minecraft.world.item.ItemStack stack = inventory.getStackInSlot(slot);
                        if (!stack.isEmpty()) {
                            Block.popResource(level, pos, stack);
                        }
                    }
                    if (table.getxpTank() > 0) {
                        ExperienceOrb.award(serverLevel, Vec3.atCenterOf(pos), table.getxpTank());
                    }
                }
                level.removeBlockEntity(pos);
            }
        }
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) {
            return createTickerHelper(type, TableBlockEntity.BLOCK_ENTITY_TYPE_HOLDER.get(),
                    (tickerLevel, tickerPos, tickerState, tickerBlockEntity) ->
                            EnchantmentTableBlockEntity.bookAnimationTick(
                                    tickerLevel, tickerPos, tickerState, tickerBlockEntity));
        }
        return createTickerHelper(type, TableBlockEntity.BLOCK_ENTITY_TYPE_HOLDER.get(),
                TableBlockEntity::serverTick);
    }

    public static IItemHandler getItemHandler(TableBlockEntity blockEntity, Direction direction) {
        return blockEntity.getInventory();
    }
}
