package dev.rdf453.ApothicAutoEnchant;

import dev.rdf453.ApothicAutoEnchant.table.AutoEnchantingTableBlock;
import dev.rdf453.ApothicAutoEnchant.table.EnchantMenu;
import dev.rdf453.ApothicAutoEnchant.table.TableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.data.event.GatherDataEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkHooks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(ApothicAutoEnchanting.MODID)
public class ApothicAutoEnchanting {
    public static final String MODID = "apothic_auto_enchanting";
    public static final Logger LOGGER = LoggerFactory.getLogger("Apothic Auto Enchanting");

    public ApothicAutoEnchanting() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        AutoEnchantingTableBlock.BLOCKS.register(modBus);
        AutoEnchantingTableBlock.ITEMS.register(modBus);
        EnchantMenu.MENUS.register(modBus);
        TableBlockEntity.BLOCK_ENTITIES.register(modBus);
        modBus.addListener(this::buildCreativeTabContents);
        modBus.addListener(this::gatherData);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private void buildCreativeTabContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(AutoEnchantingTableBlock.BLOCK_ITEM.get());
        }
    }

    private void gatherData(GatherDataEvent event) {
        event.getGenerator().addProvider(event.includeServer(),
                new dev.rdf453.ApothicAutoEnchant.data.EnchRecipeProvider(event.getGenerator().getPackOutput()));
    }

    @SubscribeEvent
    public void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!(event.getLevel().getBlockState(event.getPos()).getBlock() instanceof AutoEnchantingTableBlock)
                || event.getEntity().isCrouching()) {
            return;
        }

        BlockPos pos = event.getPos();
        if (event.getEntity() instanceof ServerPlayer player) {
            NetworkHooks.openScreen(
                    player,
                    new SimpleMenuProvider(
                            (id, inventory, menuPlayer) -> new EnchantMenu(id, inventory, pos),
                            event.getLevel().getBlockState(pos).getBlock().getName()),
                    pos);
        }
        event.setCancellationResult(InteractionResult.CONSUME);
        event.setCanceled(true);
    }
}
