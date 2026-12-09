package de.maximanu.lobbySystem.config;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;
import org.bukkit.inventory.EquipmentSlot;

// Immutable snapshot of config.yml. Replaced as a whole on reload, so it can be read from any
// (Folia region) thread without locking.
public record LobbyConfig(
      Join join,
      int voidY,
      List<HotbarItem> hotbar,
      long proxyRefreshTicks,
      ServerSelector serverSelector,
      LobbySelector lobbySelector,
      List<String> information,
      int visibilityCooldownSeconds,
      Pvp pvp,
      DoubleJump doubleJump,
      Launchpads launchpads,
      Protection protection,
      Sounds sounds) {

   public record Join(boolean silentMessages, boolean teleportToSpawn, int heldSlot, JoinTitle title) {
   }

   // title is null when disabled
   public record JoinTitle(String title, String subtitle, int fadeIn, int stay, int fadeOut) {
   }

   // alternateItem is the "hidden" variant of PLAYER_VISIBILITY items, otherwise null
   public record HotbarItem(String id, int slot, HotbarAction action, ItemSpec item, ItemSpec alternateItem, String command) {
   }

   // displayName is what players see in messages ("Survival"), server the proxy name ("survival").
   public record GameServer(String id, String server, String displayName, List<String> countServers, int slot, ItemSpec item) {
   }

   public record ServerSelector(String title, int rows, ItemSpec filler, List<GameServer> servers) {
   }

   public record LobbySelector(String title, int rows, ItemSpec filler, String currentServer, Map<String, Integer> servers, ItemSpec currentItem, ItemSpec otherItem) {
   }

   public record Pvp(int countdownSeconds, boolean healKiller, boolean fallDamage, Map<EquipmentSlot, ItemSpec> armor) {
   }

   public record DoubleJump(boolean enabled, double power, double height, boolean disableInPvp) {
   }

   // blockBelow is null when any block under the plate works
   public record Launchpads(boolean enabled, Material plate, Material blockBelow, double power, double height) {
   }

   // Every flag: true = allowed, false = blocked (players in /build are never blocked).
   public record Protection(
         boolean blockInteraction,
         boolean entityInteraction,
         boolean vehicles,
         boolean portals,
         boolean leafDecay,
         boolean melting,
         boolean forming,
         boolean spreading,
         boolean growing,
         boolean liquidFlow) {
   }

   public record Sounds(SoundSpec menuOpen, SoundSpec menuClick, SoundSpec error, SoundSpec visibilityToggle, SoundSpec pvpCountdown, SoundSpec pvpActivate, SoundSpec pvpDeactivate, SoundSpec kill, SoundSpec teleport, SoundSpec doubleJump, SoundSpec launchpad) {
   }

   // Every proxy server whose player count is shown somewhere.
   public Set<String> trackedServers() {
      Set<String> servers = new LinkedHashSet<>();
      this.serverSelector.servers().forEach((entry) -> servers.addAll(entry.countServers()));
      servers.addAll(this.lobbySelector.servers().keySet());
      return servers;
   }

   public static LobbyConfig load(ConfigurationSection root, Logger logger) {
      return new LobbyConfig(
            loadJoin(section(root, "join")),
            root.getInt("void-y", 0),
            loadHotbar(section(root, "hotbar"), logger),
            Math.max(20L, root.getLong("proxy.refresh-interval", 40L)),
            loadServerSelector(section(root, "server-selector"), logger),
            loadLobbySelector(section(root, "lobby-selector"), logger),
            List.copyOf(root.getStringList("information")),
            Math.max(0, root.getInt("player-visibility.cooldown-seconds", 3)),
            loadPvp(section(root, "pvp"), logger),
            loadDoubleJump(section(root, "double-jump")),
            loadLaunchpads(section(root, "launchpads"), logger),
            loadProtection(section(root, "protection")),
            loadSounds(section(root, "sounds"), logger));
   }

   private static Join loadJoin(ConfigurationSection section) {
      JoinTitle title = null;
      ConfigurationSection titleSection = section.getConfigurationSection("title");
      if (titleSection != null && titleSection.getBoolean("enabled", true)) {
         title = new JoinTitle(
               titleSection.getString("title", ""),
               titleSection.getString("subtitle", ""),
               titleSection.getInt("fade-in", 10),
               titleSection.getInt("stay", 70),
               titleSection.getInt("fade-out", 20));
      }
      return new Join(
            section.getBoolean("silent-join-quit-messages", true),
            section.getBoolean("teleport-to-spawn", true),
            Math.clamp(section.getInt("held-slot", 0), 0, 8),
            title);
   }

   private static List<HotbarItem> loadHotbar(ConfigurationSection section, Logger logger) {
      List<HotbarItem> items = new ArrayList<>();
      for (String id : section.getKeys(false)) {
         ConfigurationSection itemSection = section.getConfigurationSection(id);
         if (itemSection == null) {
            continue;
         }

         int slot = itemSection.getInt("slot", -1);
         if (slot < 0 || slot > 8) {
            logger.warning("Hotbar item '" + id + "' has an invalid slot (must be 0-8), skipping it");
            continue;
         }

         HotbarAction action = parseAction(itemSection.getString("action", "NONE"), id, logger);
         ItemSpec item = ItemSpec.parse(itemSection.getConfigurationSection("item"), logger);
         ItemSpec alternateItem = action == HotbarAction.PLAYER_VISIBILITY
               ? ItemSpec.parseOptional(itemSection.getConfigurationSection("hidden-item"), logger)
               : null;
         items.add(new HotbarItem(id, slot, action, item, alternateItem, itemSection.getString("command", "")));
      }
      return List.copyOf(items);
   }

   private static HotbarAction parseAction(String input, String id, Logger logger) {
      try {
         return HotbarAction.valueOf(input.toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException exception) {
         logger.warning("Hotbar item '" + id + "' has an unknown action '" + input + "', using NONE");
         return HotbarAction.NONE;
      }
   }

   private static ServerSelector loadServerSelector(ConfigurationSection section, Logger logger) {
      List<GameServer> servers = new ArrayList<>();
      ConfigurationSection serversSection = section(section, "servers");
      for (String id : serversSection.getKeys(false)) {
         ConfigurationSection serverSection = serversSection.getConfigurationSection(id);
         if (serverSection == null) {
            continue;
         }

         String server = serverSection.getString("server", id);
         List<String> countServers = serverSection.getStringList("count-servers");
         servers.add(new GameServer(
               id,
               server,
               serverSection.getString("display-name", server),
               countServers.isEmpty() ? List.of(server) : List.copyOf(countServers),
               serverSection.getInt("slot", 0),
               ItemSpec.parse(serverSection.getConfigurationSection("item"), logger)));
      }
      return new ServerSelector(
            section.getString("title", "Server Selector"),
            rows(section),
            ItemSpec.parseOptional(section.getConfigurationSection("filler"), logger),
            List.copyOf(servers));
   }

   private static LobbySelector loadLobbySelector(ConfigurationSection section, Logger logger) {
      Map<String, Integer> servers = new LinkedHashMap<>();
      ConfigurationSection serversSection = section(section, "servers");
      for (String server : serversSection.getKeys(false)) {
         servers.put(server, serversSection.getInt(server));
      }
      return new LobbySelector(
            section.getString("title", "Lobby Selector"),
            rows(section),
            ItemSpec.parseOptional(section.getConfigurationSection("filler"), logger),
            section.getString("current-server", "").trim(),
            Map.copyOf(servers),
            ItemSpec.parse(section.getConfigurationSection("current-item"), logger),
            ItemSpec.parse(section.getConfigurationSection("other-item"), logger));
   }

   private static Pvp loadPvp(ConfigurationSection section, Logger logger) {
      Map<EquipmentSlot, ItemSpec> armor = new EnumMap<>(EquipmentSlot.class);
      ConfigurationSection armorSection = section(section, "armor");
      Map<String, EquipmentSlot> slots = Map.of(
            "helmet", EquipmentSlot.HEAD,
            "chestplate", EquipmentSlot.CHEST,
            "leggings", EquipmentSlot.LEGS,
            "boots", EquipmentSlot.FEET);
      slots.forEach((key, slot) -> {
         ItemSpec item = ItemSpec.parseOptional(armorSection.getConfigurationSection(key), logger);
         if (item != null) {
            armor.put(slot, item);
         }
      });
      return new Pvp(
            Math.max(0, section.getInt("countdown-seconds", 5)),
            section.getBoolean("heal-killer", true),
            section.getBoolean("fall-damage", false),
            Map.copyOf(armor));
   }

   private static DoubleJump loadDoubleJump(ConfigurationSection section) {
      return new DoubleJump(
            section.getBoolean("enabled", true),
            section.getDouble("power", 1.0D),
            section.getDouble("height", 0.8D),
            section.getBoolean("disable-in-pvp", true));
   }

   private static Launchpads loadLaunchpads(ConfigurationSection section, Logger logger) {
      Material plate = material(section.getString("plate", "LIGHT_WEIGHTED_PRESSURE_PLATE"), "launchpads.plate", logger);
      String blockBelowName = section.getString("block-below", "");
      Material blockBelow = blockBelowName.isBlank() ? null : material(blockBelowName, "launchpads.block-below", logger);
      return new Launchpads(
            section.getBoolean("enabled", true) && plate != null,
            plate,
            blockBelow,
            section.getDouble("power", 2.5D),
            section.getDouble("height", 1.0D));
   }

   private static Material material(String name, String path, Logger logger) {
      Material material = Material.matchMaterial(name);
      if (material == null || !material.isBlock()) {
         logger.warning("Unknown block '" + name + "' at " + path);
         return null;
      }
      return material;
   }

   private static Protection loadProtection(ConfigurationSection section) {
      return new Protection(
            section.getBoolean("block-interaction", false),
            section.getBoolean("entity-interaction", false),
            section.getBoolean("vehicles", false),
            section.getBoolean("portals", false),
            section.getBoolean("world.leaf-decay", false),
            section.getBoolean("world.melting", false),
            section.getBoolean("world.forming", false),
            section.getBoolean("world.spreading", false),
            section.getBoolean("world.growing", false),
            section.getBoolean("world.liquid-flow", false));
   }

   private static Sounds loadSounds(ConfigurationSection section, Logger logger) {
      return new Sounds(
            sound(section, "menu-open", logger),
            sound(section, "menu-click", logger),
            sound(section, "error", logger),
            sound(section, "visibility-toggle", logger),
            sound(section, "pvp-countdown", logger),
            sound(section, "pvp-activate", logger),
            sound(section, "pvp-deactivate", logger),
            sound(section, "kill", logger),
            sound(section, "teleport", logger),
            sound(section, "double-jump", logger),
            sound(section, "launchpad", logger));
   }

   private static SoundSpec sound(ConfigurationSection section, String key, Logger logger) {
      return SoundSpec.parse(section.getString(key, ""), "sounds." + key, logger);
   }

   private static int rows(ConfigurationSection section) {
      return Math.clamp(section.getInt("rows", 3), 1, 6);
   }

   private static ConfigurationSection section(ConfigurationSection parent, String path) {
      ConfigurationSection section = parent.getConfigurationSection(path);
      return section != null ? section : new MemoryConfiguration();
   }
}
