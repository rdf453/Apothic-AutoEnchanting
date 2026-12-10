package dev.rdf453.ApothicAutoEnchant.data;

import java.util.function.Consumer;

import com.google.gson.JsonObject;

import dev.rdf453.ApothicAutoEnchant.ApothicAutoEnchanting;
import dev.rdf453.ApothicAutoEnchant.table.AutoEnchantingTableBlock;
import dev.shadowsoffire.apotheosis.ench.table.EnchantingRecipe;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public class EnchRecipeProvider extends RecipeProvider {
    public EnchRecipeProvider(PackOutput output) {
        super(output);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> consumer) {
        consumer.accept(new FinishedRecipe() {
            private final ResourceLocation id =
                    new ResourceLocation(ApothicAutoEnchanting.MODID, "infusion/auto_enchanting_table");

            @Override
            public void serializeRecipeData(JsonObject json) {
                JsonObject input = new JsonObject();
                input.addProperty("item", ForgeRegistries.ITEMS.getKey(Items.ENCHANTING_TABLE).toString());
                json.add("input", input);

                JsonObject requirements = new JsonObject();
                requirements.addProperty("eterna", 50.0F);
                requirements.addProperty("quanta", 70.0F);
                requirements.addProperty("arcana", 90.0F);
                json.add("requirements", requirements);

                JsonObject maxRequirements = new JsonObject();
                maxRequirements.addProperty("eterna", 100.0F);
                maxRequirements.addProperty("quanta", 85.0F);
                maxRequirements.addProperty("arcana", 100.0F);
                json.add("max_requirements", maxRequirements);

                JsonObject result = new JsonObject();
                result.addProperty("item",
                        ForgeRegistries.ITEMS.getKey(AutoEnchantingTableBlock.BLOCK_ITEM.get()).toString());
                json.add("result", result);
            }

            @Override
            public ResourceLocation getId() {
                return this.id;
            }

            @Override
            public net.minecraft.world.item.crafting.RecipeSerializer<?> getType() {
                return EnchantingRecipe.SERIALIZER;
            }

            @Override
            public JsonObject serializeAdvancement() {
                return null;
            }

            @Override
            public ResourceLocation getAdvancementId() {
                return null;
            }
        });
    }
}
