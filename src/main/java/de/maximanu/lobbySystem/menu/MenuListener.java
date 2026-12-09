package de.maximanu.lobbySystem.menu;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

public final class MenuListener implements Listener {

   @EventHandler(priority = EventPriority.LOW)
   public void onClick(InventoryClickEvent event) {
      Inventory top = event.getView().getTopInventory();
      if (!(top.getHolder(false) instanceof Menu menu)) {
         return;
      }

      event.setCancelled(true);
      if (event.getWhoClicked() instanceof Player player && event.getRawSlot() >= 0 && event.getRawSlot() < top.getSize()) {
         menu.click(player, event.getRawSlot());
      }
   }

   @EventHandler(priority = EventPriority.LOW)
   public void onDrag(InventoryDragEvent event) {
      if (event.getView().getTopInventory().getHolder(false) instanceof Menu) {
         event.setCancelled(true);
      }
   }
}
