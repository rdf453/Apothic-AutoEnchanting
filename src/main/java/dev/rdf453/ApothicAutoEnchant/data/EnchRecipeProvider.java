package dev.rdf453.ApothicAutoEnchant.data;

import dev.rdf453.ApothicAutoEnchant.ApothicAutoEnchanting;
import dev.rdf453.ApothicAutoEnchant.table.AutoEnchantingTableBlock;
import dev.shadowsoffire.apothic_enchanting.table.EnchantingStatRegistry.Stats;
import dev.shadowsoffire.apothic_enchanting.table.infusion.InfusionRecipe;
import dev.shadowsoffire.placebo.datagen.LegacyRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.extensions.IHolderLookupProviderExtension;

import java.util.concurrent.CompletableFuture;

public class EnchRecipeProvider extends LegacyRecipeProvider {
    public EnchRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registry) {
        super(output,registry, ApothicAutoEnchanting.MODID);
    }

    @Override
    public String getName() {
        return "Apothesis : Auto Enchanting Recipes";
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void genRecipes(RecipeOutput recipeOutput, HolderLookup.Provider registry ) {
        addInfusion("infusion/auto_enchanting_table",
                new ItemStackTemplate(AutoEnchantingTableBlock.BLOCK_ITEM.get()),
                Items.ENCHANTING_TABLE,
                req(50, 70, 90),
                max(-1, 85.0f, -1));
    }




    private static Stats req(float eterna, float quanta, float arcana) {
        return new Stats(30F, eterna, quanta, arcana, 0);
    }

    private static Stats max(float maxEterna, float maxQuanta, float maxArcana) {
        return new Stats(30F, maxEterna, maxQuanta, maxArcana, 0);
    }

    private void addInfusion(String path, ItemStackTemplate output, Object input, Stats requirements) {
        addInfusion(path, output, input, requirements, InfusionRecipe.NO_MAX);
    }

    private void addInfusion(String path, ItemStackTemplate output, Object input, Stats requirements, Stats maxRequirements) {
        Ingredient ingredient = createInput(false, input).get(0);
        InfusionRecipe recipe = new InfusionRecipe(output, ingredient, requirements, maxRequirements);
        emitRecipe(path, recipe);
    }

    private void emitRecipe(String path, Recipe<?> recipe) {
        Identifier id = Identifier.fromNamespaceAndPath(ApothicAutoEnchanting.MODID, path);
        this.recipeOutput.accept(ResourceKey.create(Registries.RECIPE, id), recipe, null);
    }
}
