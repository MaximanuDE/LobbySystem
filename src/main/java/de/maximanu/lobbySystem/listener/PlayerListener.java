package de.maximanu.lobbySystem.listener;

import de.maximanu.lobbySystem.LobbySystem;
import de.maximanu.lobbySystem.config.LobbyConfig.HotbarItem;
import de.maximanu.lobbySystem.menu.LobbySelectorMenu;
import de.maximanu.lobbySystem.menu.ServerSelectorMenu;
import de.maximanu.lobbySystem.util.Text;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.EquipmentSlot;

public final class PlayerListener implements Listener {

   // Right-clicking a block can fire the interact event twice in quick succession.
   private static final long USE_DEBOUNCE_MILLIS = 200L;

   private final LobbySystem plugin;
   private final Map<UUID, Long> lastItemUse = new ConcurrentHashMap<>();
   private final Set<UUID> voidTeleports = ConcurrentHashMap.newKeySet();

   public PlayerListener(LobbySystem plugin) {
      this.plugin = plugin;
   }

   @EventHandler(priority = EventPriority.LOW)
   public void onJoin(PlayerJoinEvent event) {
      if (this.plugin.settings().join().silentMessages()) {
         event.joinMessage(null);
      }
      this.plugin.lobbyPlayers().join(event.getPlayer());
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent event) {
      Player player = event.getPlayer();
      if (this.plugin.settings().join().silentMessages()) {
         event.quitMessage(null);
      }
      this.plugin.pvp().handleQuit(player);
      this.plugin.build().handleQuit(player);
      this.plugin.visibility().handleQuit(player);
      this.lastItemUse.remove(player.getUniqueId());
      this.voidTeleports.remove(player.getUniqueId());
   }

   // Real deaths (e.g. /kill) - PvP deaths never get here, see CombatListener.
   @EventHandler
   public void onDeath(PlayerDeathEvent event) {
      event.deathMessage(null);
      event.setKeepInventory(true);
      event.setKeepLevel(true);
      event.getDrops().clear();
      event.setDroppedExp(0);
      this.plugin.pvp().disable(event.getPlayer());
   }

   @EventHandler
   public void onRespawn(PlayerRespawnEvent event) {
      Player player = event.getPlayer();
      event.setRespawnLocation(this.plugin.spawn().location());
      player.getScheduler().runDelayed(this.plugin, (task) -> {
         if (!this.plugin.build().isBuilding(player)) {
            this.plugin.lobbyPlayers().reset(player);
         }
      }, null, 1L);
   }

   @EventHandler(ignoreCancelled = true)
   public void onHeldItem(PlayerItemHeldEvent event) {
      Player player = event.getPlayer();
      if (!this.plugin.build().isBuilding(player)) {
         boolean holdingSword = this.plugin.hotbar().isPvpSword(player.getInventory().getItem(event.getNewSlot()));
         this.plugin.pvp().handleHeldItem(player, holdingSword);
      }
   }

   @EventHandler(priority = EventPriority.HIGH)
   public void onInteract(PlayerInteractEvent event) {
      if (event.getHand() != EquipmentSlot.HAND || (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK)) {
         return;
      }

      Player player = event.getPlayer();
      if (this.plugin.build().isBuilding(player)) {
         return;
      }
      Optional<HotbarItem> hotbarItem = this.plugin.hotbar().identify(event.getItem());
      if (hotbarItem.isEmpty()) {
         return;
      }

      event.setUseItemInHand(Event.Result.DENY);
      event.setUseInteractedBlock(Event.Result.DENY);

      long now = System.currentTimeMillis();
      Long last = this.lastItemUse.put(player.getUniqueId(), now);
      if (last != null && now - last < USE_DEBOUNCE_MILLIS) {
         return;
      }

      HotbarItem item = hotbarItem.get();
      switch (item.action()) {
         case SERVER_SELECTOR -> new ServerSelectorMenu(this.plugin).open(player);
         case LOBBY_SELECTOR -> new LobbySelectorMenu(this.plugin).open(player);
         case INFORMATION -> {
            for (String line : this.plugin.settings().information()) {
               player.sendMessage(Text.parse(line, Text.player("player", player)));
            }
            this.plugin.settings().sounds().menuClick().play(player);
         }
         case PLAYER_VISIBILITY -> this.plugin.visibility().toggle(player);
         case COMMAND -> {
            if (!item.command().isBlank()) {
               player.performCommand(item.command());
            }
         }
         case PVP_SWORD, NONE -> {
         }
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void onMove(PlayerMoveEvent event) {
      if (!event.hasChangedBlock() || event.getTo().getY() >= this.plugin.settings().voidY()) {
         return;
      }

      Player player = event.getPlayer();
      if (!this.voidTeleports.add(player.getUniqueId())) {
         return;
      }

      // Falling out of the lobby during a fight counts as a kill for whoever hit last.
      CompletableFuture<Boolean> teleport = this.plugin.pvp().isActive(player)
            ? this.plugin.pvp().handleDeath(player, this.plugin.pvp().lastAttacker(player))
            : this.plugin.spawn().teleport(player);
      teleport.whenComplete((success, error) -> this.voidTeleports.remove(player.getUniqueId()));
   }
}
