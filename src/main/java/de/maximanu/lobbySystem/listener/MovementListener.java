package de.maximanu.lobbySystem.listener;

import de.maximanu.lobbySystem.LobbySystem;
import de.maximanu.lobbySystem.config.LobbyConfig;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.util.Vector;

// Double jump (pressing jump in mid-air) and launchpads (pressure plates that fling players forward).
// Double jump works through flight: players on the ground may "fly", and the attempt to start flying
// is turned into a jump. Flight is given back once they touch the ground again. Players who got
// flight from somewhere else (e.g. a /fly command) are left alone.
public final class MovementListener implements Listener {

   private final LobbySystem plugin;
   private final Set<UUID> grantedFlight = ConcurrentHashMap.newKeySet();

   public MovementListener(LobbySystem plugin) {
      this.plugin = plugin;
   }

   private boolean canDoubleJump(Player player) {
      LobbyConfig.DoubleJump doubleJump = this.plugin.settings().doubleJump();
      GameMode mode = player.getGameMode();
      return doubleJump.enabled()
            && (mode == GameMode.ADVENTURE || mode == GameMode.SURVIVAL)
            && !this.plugin.build().isBuilding(player)
            && !(doubleJump.disableInPvp() && this.plugin.pvp().isActive(player));
   }

   @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
   public void onToggleFlight(PlayerToggleFlightEvent event) {
      Player player = event.getPlayer();
      GameMode mode = player.getGameMode();
      if (!event.isFlying() || mode == GameMode.CREATIVE || mode == GameMode.SPECTATOR || !this.grantedFlight.remove(player.getUniqueId())) {
         return;
      }

      event.setCancelled(true);
      player.setFlying(false);
      player.setAllowFlight(false);
      if (!this.canDoubleJump(player)) {
         return;
      }

      LobbyConfig.DoubleJump doubleJump = this.plugin.settings().doubleJump();
      launch(player, doubleJump.power(), doubleJump.height());
      this.plugin.settings().sounds().doubleJump().play(player);
   }

   @EventHandler(ignoreCancelled = true)
   public void onMove(PlayerMoveEvent event) {
      Player player = event.getPlayer();
      if (!player.getAllowFlight() && isOnGround(event.getTo()) && this.canDoubleJump(player)) {
         player.setAllowFlight(true);
         this.grantedFlight.add(player.getUniqueId());
      }
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent event) {
      this.grantedFlight.remove(event.getPlayer().getUniqueId());
   }

   @EventHandler(priority = EventPriority.HIGH)
   public void onLaunchpad(PlayerInteractEvent event) {
      LobbyConfig.Launchpads launchpads = this.plugin.settings().launchpads();
      Block plate = event.getClickedBlock();
      if (event.getAction() != Action.PHYSICAL || !launchpads.enabled() || plate == null || plate.getType() != launchpads.plate()) {
         return;
      }
      if (launchpads.blockBelow() != null && plate.getRelative(0, -1, 0).getType() != launchpads.blockBelow()) {
         return;
      }

      Player player = event.getPlayer();
      event.setCancelled(true);
      launch(player, launchpads.power(), launchpads.height());
      this.plugin.settings().sounds().launchpad().play(player);
   }

   private static void launch(Player player, double power, double height) {
      Vector direction = player.getLocation().getDirection().setY(0);
      Vector velocity = direction.lengthSquared() > 0 ? direction.normalize().multiply(power) : new Vector();
      player.setVelocity(velocity.setY(height));
      player.getWorld().spawnParticle(Particle.CLOUD, player.getLocation(), 12, 0.3D, 0.1D, 0.3D, 0.02D);
   }

   private static boolean isOnGround(Location location) {
      return !location.clone().subtract(0.0D, 0.1D, 0.0D).getBlock().isPassable();
   }
}
