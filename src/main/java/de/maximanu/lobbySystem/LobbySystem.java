package de.maximanu.lobbySystem;

import de.maximanu.lobbySystem.command.LobbyCommands;
import de.maximanu.lobbySystem.config.LobbyConfig;
import de.maximanu.lobbySystem.config.Messages;
import de.maximanu.lobbySystem.listener.CombatListener;
import de.maximanu.lobbySystem.listener.MovementListener;
import de.maximanu.lobbySystem.listener.PlayerListener;
import de.maximanu.lobbySystem.listener.ProtectionListener;
import de.maximanu.lobbySystem.menu.MenuListener;
import de.maximanu.lobbySystem.proxy.ProxyService;
import de.maximanu.lobbySystem.service.BuildService;
import de.maximanu.lobbySystem.service.HotbarService;
import de.maximanu.lobbySystem.service.LobbyPlayerService;
import de.maximanu.lobbySystem.service.PvpService;
import de.maximanu.lobbySystem.service.SpawnService;
import de.maximanu.lobbySystem.service.VisibilityService;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public final class LobbySystem extends JavaPlugin {

   // Replaced as a whole on reload; read from arbitrary Folia region threads.
   private volatile LobbyConfig settings;
   private Messages messages;
   private ProxyService proxy;
   private SpawnService spawn;
   private HotbarService hotbar;
   private VisibilityService visibility;
   private BuildService build;
   private PvpService pvp;
   private LobbyPlayerService lobbyPlayers;

   @Override
   public void onEnable() {
      this.saveDefaultConfig();
      this.settings = LobbyConfig.load(this.getConfig(), this.getLogger());
      this.messages = new Messages(this);
      this.messages.load();

      this.proxy = new ProxyService(this);
      this.spawn = new SpawnService(this);
      this.spawn.load();
      this.hotbar = new HotbarService(this);
      this.visibility = new VisibilityService(this);
      this.build = new BuildService(this);
      this.pvp = new PvpService(this);
      this.lobbyPlayers = new LobbyPlayerService(this);

      PluginManager pluginManager = this.getServer().getPluginManager();
      pluginManager.registerEvents(new PlayerListener(this), this);
      pluginManager.registerEvents(new CombatListener(this), this);
      pluginManager.registerEvents(new ProtectionListener(this), this);
      pluginManager.registerEvents(new MovementListener(this), this);
      pluginManager.registerEvents(new MenuListener(), this);

      this.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, (event) -> new LobbyCommands(this).register(event.registrar()));

      this.proxy.start();

      // Players that are already online when the plugin gets enabled (e.g. plugin reloaders).
      for (Player player : this.getServer().getOnlinePlayers()) {
         player.getScheduler().run(this, (task) -> this.lobbyPlayers.reset(player), null);
      }
   }

   @Override
   public void onDisable() {
      if (this.proxy != null) {
         this.proxy.stop();
      }
   }

   public void reload() {
      this.reloadConfig();
      this.settings = LobbyConfig.load(this.getConfig(), this.getLogger());
      this.messages.load();
      this.spawn.load();
      this.proxy.restart();

      for (Player player : this.getServer().getOnlinePlayers()) {
         player.getScheduler().run(this, (task) -> {
            if (!this.build.isBuilding(player)) {
               this.lobbyPlayers.reset(player);
            }
         }, null);
      }
   }

   public LobbyConfig settings() {
      return this.settings;
   }

   public Messages messages() {
      return this.messages;
   }

   public ProxyService proxy() {
      return this.proxy;
   }

   public SpawnService spawn() {
      return this.spawn;
   }

   public HotbarService hotbar() {
      return this.hotbar;
   }

   public VisibilityService visibility() {
      return this.visibility;
   }

   public BuildService build() {
      return this.build;
   }

   public PvpService pvp() {
      return this.pvp;
   }

   public LobbyPlayerService lobbyPlayers() {
      return this.lobbyPlayers;
   }
}
