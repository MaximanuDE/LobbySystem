package de.maximanu.lobbySystem.service;

import de.maximanu.lobbySystem.LobbySystem;
import de.maximanu.lobbySystem.config.HotbarAction;
import de.maximanu.lobbySystem.config.ItemSpec;
import de.maximanu.lobbySystem.config.LobbyConfig.HotbarItem;
import de.maximanu.lobbySystem.util.Text;
import java.util.Optional;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class HotbarService {

   private final LobbySystem plugin;
   private final NamespacedKey itemKey;

   public HotbarService(LobbySystem plugin) {
      this.plugin = plugin;
      this.itemKey = new NamespacedKey(plugin, "hotbar_item");
   }

   public void give(Player player) {
      boolean hidden = this.plugin.visibility().isHidden(player);
      for (HotbarItem item : this.plugin.settings().hotbar()) {
         player.getInventory().setItem(item.slot(), this.create(item, player, hidden));
      }
   }

   public void updateVisibilityItem(Player player, boolean hidden) {
      for (HotbarItem item : this.plugin.settings().hotbar()) {
         if (item.action() == HotbarAction.PLAYER_VISIBILITY) {
            player.getInventory().setItem(item.slot(), this.create(item, player, hidden));
         }
      }
   }

   public Optional<HotbarItem> identify(ItemStack stack) {
      if (stack == null || !stack.hasItemMeta()) {
         return Optional.empty();
      }

      String id = stack.getItemMeta().getPersistentDataContainer().get(this.itemKey, PersistentDataType.STRING);
      if (id == null) {
         return Optional.empty();
      }
      return this.plugin.settings().hotbar().stream().filter((item) -> item.id().equals(id)).findFirst();
   }

   public boolean isPvpSword(ItemStack stack) {
      return this.identify(stack).map((item) -> item.action() == HotbarAction.PVP_SWORD).orElse(false);
   }

   private ItemStack create(HotbarItem item, Player player, boolean hidden) {
      ItemSpec spec = hidden && item.alternateItem() != null ? item.alternateItem() : item.item();
      ItemStack stack = spec.build(Text.player("player", player));
      stack.editMeta((meta) -> meta.getPersistentDataContainer().set(this.itemKey, PersistentDataType.STRING, item.id()));
      return stack;
   }
}
