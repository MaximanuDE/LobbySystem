package de.maximanu.lobbySystem.listener;

import de.maximanu.lobbySystem.LobbySystem;
import de.maximanu.lobbySystem.config.LobbyConfig;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockFadeEvent;
import org.bukkit.event.block.BlockFormEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockSpreadEvent;
import org.bukkit.event.block.LeavesDecayEvent;
import org.bukkit.event.block.MoistureChangeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.event.vehicle.VehicleEnterEvent;
import org.bukkit.event.world.StructureGrowEvent;

// Everything that changes the lobby or the lobby inventory is blocked unless the player is in /build.
// What exactly is blocked can be relaxed in the "protection" section of config.yml.
public final class ProtectionListener implements Listener {

   private final LobbySystem plugin;

   public ProtectionListener(LobbySystem plugin) {
      this.plugin = plugin;
   }

   private boolean isProtected(HumanEntity entity) {
      return entity instanceof Player player && !this.plugin.build().isBuilding(player);
   }

   // A change caused by something other than a player in /build (another player, a mob, an explosion, ...).
   private boolean isProtectedSource(Entity source) {
      return !(source instanceof Player player) || this.isProtected(player);
   }

   private LobbyConfig.Protection protection() {
      return this.plugin.settings().protection();
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onBreak(BlockBreakEvent event) {
      if (this.isProtected(event.getPlayer())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onPlace(BlockPlaceEvent event) {
      if (this.isProtected(event.getPlayer())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW)
   public void onInteract(PlayerInteractEvent event) {
      if (!this.isProtected(event.getPlayer())) {
         return;
      }

      Block block = event.getClickedBlock();
      if (event.getAction() == Action.PHYSICAL) {
         // Trampling; pressure plates and tripwires keep working.
         if (block != null && (block.getType() == Material.FARMLAND || block.getType() == Material.TURTLE_EGG)) {
            event.setCancelled(true);
         }
      } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK && !this.protection().blockInteraction()) {
         event.setUseInteractedBlock(Event.Result.DENY);
      }
   }

   // Also covers trading, mounting and unleashing. Entities other plugins mark as NPC (Citizens and
   // others set the "NPC" metadata) stay clickable so their click actions keep working.
   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onInteractEntity(PlayerInteractEntityEvent event) {
      if (!this.protection().entityInteraction() && this.isProtected(event.getPlayer()) && !event.getRightClicked().hasMetadata("NPC")) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onArmorStand(PlayerArmorStandManipulateEvent event) {
      if (this.isProtected(event.getPlayer())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onHangingBreak(HangingBreakByEntityEvent event) {
      if (this.isProtectedSource(event.getRemover())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onVehicleEnter(VehicleEnterEvent event) {
      if (!this.protection().vehicles() && event.getEntered() instanceof Player player && this.isProtected(player)) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onVehicleDamage(VehicleDamageEvent event) {
      if (!this.protection().vehicles() && this.isProtectedSource(event.getAttacker())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onVehicleDestroy(VehicleDestroyEvent event) {
      if (!this.protection().vehicles() && this.isProtectedSource(event.getAttacker())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onPortal(PlayerPortalEvent event) {
      if (!this.protection().portals() && this.isProtected(event.getPlayer())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onDrop(PlayerDropItemEvent event) {
      if (this.isProtected(event.getPlayer())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onPickup(EntityPickupItemEvent event) {
      if (event.getEntity() instanceof Player player && this.isProtected(player)) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onInventoryClick(InventoryClickEvent event) {
      if (this.isProtected(event.getWhoClicked())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onInventoryDrag(InventoryDragEvent event) {
      if (this.isProtected(event.getWhoClicked())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onSwapHands(PlayerSwapHandItemsEvent event) {
      if (this.isProtected(event.getPlayer())) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onHunger(FoodLevelChangeEvent event) {
      if (this.isProtected(event.getEntity())) {
         event.setCancelled(true);
         event.getEntity().setFoodLevel(20);
      }
   }

   // --- Natural changes to the map (not tied to a player, so /build doesn't matter here) ---

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onLeavesDecay(LeavesDecayEvent event) {
      if (!this.protection().leafDecay()) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onFade(BlockFadeEvent event) {
      // Fire burning out is a fade too; blocking it would leave fires burning forever.
      Material type = event.getBlock().getType();
      if (!this.protection().melting() && type != Material.FIRE && type != Material.SOUL_FIRE) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onMoistureChange(MoistureChangeEvent event) {
      if (!this.protection().melting()) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onForm(BlockFormEvent event) {
      // BlockSpreadEvent is a subclass with its own handler list; skip it in case it ever arrives here.
      if (!(event instanceof BlockSpreadEvent) && !this.protection().forming()) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onSpread(BlockSpreadEvent event) {
      if (!this.protection().spreading()) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onGrow(BlockGrowEvent event) {
      if (!this.protection().growing()) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onStructureGrow(StructureGrowEvent event) {
      // Bone meal used by a builder still works.
      Player player = event.getPlayer();
      if (!this.protection().growing() && (player == null || this.isProtected(player))) {
         event.setCancelled(true);
      }
   }

   @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
   public void onLiquidFlow(BlockFromToEvent event) {
      // Also covers waterlogged blocks; dragon eggs (the only other source of this event) stop teleporting too.
      if (!this.protection().liquidFlow()) {
         event.setCancelled(true);
      }
   }
}
