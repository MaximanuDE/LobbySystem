package de.maximanu.lobbySystem.service;

import de.maximanu.lobbySystem.LobbySystem;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerTeleportEvent;

public final class SpawnService {

   private final LobbySystem plugin;
   private final File file;
   // Replaced as a whole; read from arbitrary Folia region threads.
   private volatile Location spawn;

   public SpawnService(LobbySystem plugin) {
      this.plugin = plugin;
      this.file = new File(plugin.getDataFolder(), "spawn.yml");
   }

   public void load() {
      this.spawn = null;
      if (!this.file.exists()) {
         return;
      }

      YamlConfiguration yaml = YamlConfiguration.loadConfiguration(this.file);
      String worldName = yaml.getString("world", "");
      World world = this.plugin.getServer().getWorld(worldName);
      if (world == null) {
         this.plugin.getLogger().warning("Spawn world '" + worldName + "' is not loaded, using the default world spawn");
         return;
      }
      this.spawn = new Location(world, yaml.getDouble("x"), yaml.getDouble("y"), yaml.getDouble("z"), (float) yaml.getDouble("yaw"), (float) yaml.getDouble("pitch"));
   }

   public Location location() {
      Location location = this.spawn;
      return location != null ? location.clone() : this.plugin.getServer().getWorlds().getFirst().getSpawnLocation().toCenterLocation();
   }

   public void setLocation(Location location) {
      Location copy = location.clone();
      this.spawn = copy;

      YamlConfiguration yaml = new YamlConfiguration();
      yaml.set("world", copy.getWorld().getName());
      yaml.set("x", copy.getX());
      yaml.set("y", copy.getY());
      yaml.set("z", copy.getZ());
      yaml.set("yaw", copy.getYaw());
      yaml.set("pitch", copy.getPitch());
      this.plugin.getServer().getAsyncScheduler().runNow(this.plugin, (task) -> {
         try {
            yaml.save(this.file);
         } catch (IOException exception) {
            this.plugin.getLogger().log(Level.SEVERE, "Could not save spawn.yml", exception);
         }
      });
   }

   public CompletableFuture<Boolean> teleport(Player player) {
      return player.teleportAsync(this.location(), PlayerTeleportEvent.TeleportCause.PLUGIN);
   }
}
