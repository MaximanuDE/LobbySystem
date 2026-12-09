package de.maximanu.lobbySystem.service;

import de.maximanu.lobbySystem.LobbySystem;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

// "Players -> Shown/Hidden". The choice is stored on the player, so it survives rejoins.
// On Folia every hide/show call runs on the viewer's own region thread.
public final class VisibilityService {

   private final LobbySystem plugin;
   private final NamespacedKey hiddenKey;
   private final Map<UUID, Long> lastToggle = new ConcurrentHashMap<>();

   public VisibilityService(LobbySystem plugin) {
      this.plugin = plugin;
      this.hiddenKey = new NamespacedKey(plugin, "players_hidden");
   }

   public boolean isHidden(Player viewer) {
      return viewer.getPersistentDataContainer().getOrDefault(this.hiddenKey, PersistentDataType.BOOLEAN, false);
   }

   public void toggle(Player viewer) {
      long cooldownMillis = this.plugin.settings().visibilityCooldownSeconds() * 1000L;
      long now = System.currentTimeMillis();
      Long last = this.lastToggle.get(viewer.getUniqueId());
      if (last != null && now - last < cooldownMillis) {
         long remaining = (cooldownMillis - (now - last) + 999L) / 1000L;
         this.plugin.messages().send(viewer, "cooldown", Placeholder.unparsed("seconds", Long.toString(remaining)));
         this.plugin.settings().sounds().error().play(viewer);
         return;
      }
      this.lastToggle.put(viewer.getUniqueId(), now);

      boolean hidden = !this.isHidden(viewer);
      viewer.getPersistentDataContainer().set(this.hiddenKey, PersistentDataType.BOOLEAN, hidden);
      this.apply(viewer);
      this.plugin.hotbar().updateVisibilityItem(viewer, hidden);
      this.plugin.messages().send(viewer, hidden ? "visibility-disabled" : "visibility-enabled");
      this.plugin.settings().sounds().visibilityToggle().play(viewer);
   }

   // Shows or hides everyone else for this viewer according to their setting.
   public void apply(Player viewer) {
      boolean hidden = this.isHidden(viewer);
      for (Player other : this.plugin.getServer().getOnlinePlayers()) {
         if (other.equals(viewer)) {
            continue;
         }
         if (hidden) {
            viewer.hidePlayer(this.plugin, other);
         } else {
            viewer.showPlayer(this.plugin, other);
         }
      }
   }

   public void handleJoin(Player joined) {
      this.apply(joined);
      for (Player viewer : this.plugin.getServer().getOnlinePlayers()) {
         if (!viewer.equals(joined)) {
            viewer.getScheduler().run(this.plugin, (task) -> {
               if (this.isHidden(viewer)) {
                  viewer.hidePlayer(this.plugin, joined);
               }
            }, null);
         }
      }
   }

   public void handleQuit(Player player) {
      this.lastToggle.remove(player.getUniqueId());
   }
}
