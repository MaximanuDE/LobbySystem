package de.maximanu.lobbySystem.service;

import de.maximanu.lobbySystem.LobbySystem;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

// /build: creative mode with an empty inventory; the only way to place or break blocks in the lobby.
public final class BuildService {

   private final LobbySystem plugin;
   private final Set<UUID> builders = ConcurrentHashMap.newKeySet();

   public BuildService(LobbySystem plugin) {
      this.plugin = plugin;
   }

   public boolean isBuilding(Player player) {
      return this.builders.contains(player.getUniqueId());
   }

   public void toggle(Player player) {
      if (this.builders.remove(player.getUniqueId())) {
         this.plugin.lobbyPlayers().reset(player);
         this.plugin.messages().send(player, "build-disabled");
         return;
      }

      this.plugin.pvp().disable(player);
      this.builders.add(player.getUniqueId());
      player.getInventory().clear();
      player.setGameMode(GameMode.CREATIVE);
      this.plugin.messages().send(player, "build-enabled");
   }

   public void handleQuit(Player player) {
      this.builders.remove(player.getUniqueId());
   }
}
