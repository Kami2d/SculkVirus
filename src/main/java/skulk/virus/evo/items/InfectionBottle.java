package skulk.virus.evo.items;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.List;

public class InfectionBottle {

    private static final String BOTTLE_NAME = "§5Frasco do SculkVirus";

    public static ItemStack createBottle() {
        ItemStack item = new ItemStack(Material.POTION);
        PotionMeta meta = (PotionMeta) item.getItemMeta();
        meta.setDisplayName(BOTTLE_NAME);
        meta.setColor(Color.fromRGB(0, 20, 20));
        meta.addCustomEffect(new PotionEffect(PotionEffectType.LUCK, 1, 0, false, false, false), true);
        meta.addItemFlags(org.bukkit.inventory.ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        List<String> lore = new ArrayList<>();
        lore.add("§7Uma poção escura e densa");
        lore.add("§7emanando energia do sculk...");
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isBottle(ItemStack item) {
        if (item == null || item.getType() != Material.POTION) return false;
        if (!item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        return meta.hasDisplayName() && meta.getDisplayName().equals(BOTTLE_NAME);
    }

    public static Recipe getRecipe(NamespacedKey key) {
        ItemStack result = createBottle();
        ShapelessRecipe recipe = new ShapelessRecipe(key, result);
        recipe.addIngredient(Material.ECHO_SHARD);
        recipe.addIngredient(Material.GLASS_BOTTLE);
        return recipe;
    }
}
