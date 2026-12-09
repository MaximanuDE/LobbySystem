package de.maximanu.lobbySystem.menu;

import de.maximanu.lobbySystem.LobbySystem;
import de.maximanu.lobbySystem.config.ItemSpec;
import de.maximanu.lobbySystem.util.Text;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

// A chest menu that redraws itself every second while open, so online counts stay live.
public abstract class Menu implements InventoryHolder {

   private static final long REFRESH_TICKS = 20L;

   protected final LobbySystem plugin;
   private final Inventory inventory;
   private final ItemSpec filler;
   private final Map<Integer, Consumer<Player>> actions = new HashMap<>();
   private ItemStack[] contents;

   protected Menu(LobbySystem plugin, String title, int rows, ItemSpec filler) {
      this.plugin = plugin;
      this.filler = filler;
      this.inventory = plugin.getServer().createInventory(this, rows * 9, Text.parse(title));
   }

   protected abstract void render();

   protected final void set(int slot, ItemStack item, Consumer<Player> action) {
      if (slot < 0 || slot >= this.contents.length) {
         this.plugin.getLogger().warning("Menu slot " + slot + " is outside the menu (size " + this.contents.length + ")");
         return;
      }
      this.contents[slot] = item;
      this.actions.put(slot, action);
   }

   public final void open(Player player) {
      this.redraw();
      player.openInventory(this.inventory);
      this.plugin.settings().sounds().menuOpen().play(player);

      player.getScheduler().runAtFixedRate(this.plugin, (task) -> {
         if (player.getOpenInventory().getTopInventory().getHolder(false) != this) {
            task.cancel();
            return;
         }
         this.redraw();
      }, null, REFRESH_TICKS, REFRESH_TICKS);
   }

   final void click(Player player, int slot) {
      Consumer<Player> action = this.actions.get(slot);
      if (action != null) {
         action.accept(player);
      }
   }

   private void redraw() {
      this.actions.clear();
      this.contents = new ItemStack[this.inventory.getSize()];
      if (this.filler != null) {
         ItemStack fillerItem = this.filler.build();
         for (int slot = 0; slot < this.contents.length; slot++) {
            this.contents[slot] = fillerItem;
         }
      }
      this.render();
      this.inventory.setContents(this.contents);
   }

   @Override
   public final Inventory getInventory() {
      return this.inventory;
   }
}
