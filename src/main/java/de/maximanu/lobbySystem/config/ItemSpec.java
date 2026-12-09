package de.maximanu.lobbySystem.config;

import de.maximanu.lobbySystem.util.Text;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public record ItemSpec(
      Material material,
      String name,
      List<String> lore,
      boolean glint,
      boolean unbreakable,
      Map<Enchantment, Integer> enchantments,
      NamespacedKey itemModel) {

   public ItemStack build(TagResolver... resolvers) {
      ItemStack stack = new ItemStack(this.material);
      ItemMeta meta = stack.getItemMeta();
      if (meta == null) {
         return stack;
      }

      if (!this.name.isEmpty()) {
         meta.displayName(Text.item(this.name, resolvers));
      }
      if (!this.lore.isEmpty()) {
         meta.lore(this.lore.stream().map((line) -> Text.item(line, resolvers)).toList());
      }
      if (this.glint) {
         meta.setEnchantmentGlintOverride(true);
      }
      meta.setUnbreakable(this.unbreakable);
      this.enchantments.forEach((enchantment, level) -> meta.addEnchant(enchantment, level, true));
      if (this.itemModel != null) {
         meta.setItemModel(this.itemModel);
      }
      meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_UNBREAKABLE);
      stack.setItemMeta(meta);
      return stack;
   }

   // Returns null when the section is missing or has no material (used for optional items).
   public static ItemSpec parseOptional(ConfigurationSection section, Logger logger) {
      if (section == null || !section.contains("material")) {
         return null;
      }
      return parse(section, logger);
   }

   public static ItemSpec parse(ConfigurationSection section, Logger logger) {
      if (section == null) {
         return new ItemSpec(Material.BARRIER, "<red>Missing item", List.of(), false, false, Map.of(), null);
      }

      String path = section.getCurrentPath();
      String materialName = section.getString("material", "STONE");
      Material material = Material.matchMaterial(materialName);
      if (material == null || !material.isItem()) {
         logger.warning("Unknown item material '" + materialName + "' at " + path + ", using BARRIER");
         material = Material.BARRIER;
      }

      Map<Enchantment, Integer> enchantments = new LinkedHashMap<>();
      ConfigurationSection enchantSection = section.getConfigurationSection("enchantments");
      if (enchantSection != null) {
         Registry<Enchantment> registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
         for (String key : enchantSection.getKeys(false)) {
            NamespacedKey enchantmentKey = NamespacedKey.fromString(key.toLowerCase());
            Enchantment enchantment = enchantmentKey == null ? null : registry.get(enchantmentKey);
            if (enchantment == null) {
               logger.warning("Unknown enchantment '" + key + "' at " + path);
               continue;
            }
            enchantments.put(enchantment, enchantSection.getInt(key, 1));
         }
      }

      NamespacedKey itemModel = null;
      String itemModelName = section.getString("item-model", "");
      if (!itemModelName.isBlank()) {
         itemModel = NamespacedKey.fromString(itemModelName);
         if (itemModel == null) {
            logger.warning("Invalid item-model '" + itemModelName + "' at " + path);
         }
      }

      return new ItemSpec(
            material,
            section.getString("name", ""),
            List.copyOf(section.getStringList("lore")),
            section.getBoolean("glint", false),
            section.getBoolean("unbreakable", false),
            Map.copyOf(enchantments),
            itemModel);
   }
}
