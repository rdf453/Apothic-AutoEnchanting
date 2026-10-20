package dev.rdf453.ApothicAutoEnchant.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import com.llamalad7.mixinextras.sugar.Local;

import dev.rdf453.ApothicAutoEnchant.table.AutoEnchantingTableBlock;
import dev.rdf453.ApothicAutoEnchant.table.TableBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.EnchantingTableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;


@Mixin (EnchantingTableBlockEntity.class)
public class EnchantingTableBlockEntityMixin  {
    
    @ModifyArg(
        method ="<init>",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/entity/BlockEntity;<init>(Lnet/minecraft/world/level/block/entity/BlockEntityType;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"

        ),
        index = 0
    )
    private static BlockEntityType<?> useCustumType(
        BlockEntityType<?> origin,
        @Local (argsOnly = true) BlockState state
    ) {
        if (state.is(AutoEnchantingTableBlock.BLOCK_HOLDER.get())) {
            return  TableBlockEntity.BLOCK_ENTITY_TYPE_HOLDER.get();
        } 
        else return origin;
    }
}
