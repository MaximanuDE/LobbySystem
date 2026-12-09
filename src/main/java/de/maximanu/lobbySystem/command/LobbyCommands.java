package de.maximanu.lobbySystem.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import de.maximanu.lobbySystem.LobbySystem;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.entity.Player;

public final class LobbyCommands {

   private static final String PERMISSION_SETSPAWN = "lobbysystem.setspawn";
   private static final String PERMISSION_BUILD = "lobbysystem.build";
   private static final String PERMISSION_RELOAD = "lobbysystem.reload";

   private final LobbySystem plugin;

   public LobbyCommands(LobbySystem plugin) {
      this.plugin = plugin;
   }

   public void register(Commands commands) {
      commands.register(Commands.literal("spawn")
            .executes(this::spawn)
            .build(), "Teleport to the lobby spawn");

      commands.register(Commands.literal("setspawn")
            .requires((source) -> source.getSender().hasPermission(PERMISSION_SETSPAWN))
            .executes(this::setSpawn)
            .build(), "Set the lobby spawn at your position");

      commands.register(Commands.literal("build")
            .requires((source) -> source.getSender().hasPermission(PERMISSION_BUILD))
            .executes(this::build)
            .build(), "Toggle build mode");

      commands.register(Commands.literal("lobbysystem")
            .requires((source) -> source.getSender().hasPermission(PERMISSION_RELOAD))
            .then(Commands.literal("reload").executes(this::reload))
            .build(), "LobbySystem admin commands");
   }

   private int spawn(CommandContext<CommandSourceStack> context) {
      Player player = this.player(context);
      if (player == null) {
         return 0;
      }

      player.getScheduler().run(this.plugin, (task) -> {
         if (this.plugin.pvp().isActive(player)) {
            this.plugin.messages().send(player, "pvp-blocked");
            this.plugin.settings().sounds().error().play(player);
            return;
         }
         this.plugin.spawn().teleport(player).thenAccept((success) -> {
            if (success) {
               this.plugin.messages().send(player, "spawn-teleported");
               this.plugin.settings().sounds().teleport().play(player);
            }
         });
      }, null);
      return Command.SINGLE_SUCCESS;
   }

   private int setSpawn(CommandContext<CommandSourceStack> context) {
      Player player = this.player(context);
      if (player == null) {
         return 0;
      }

      player.getScheduler().run(this.plugin, (task) -> {
         this.plugin.spawn().setLocation(player.getLocation());
         this.plugin.messages().send(player, "spawn-set");
      }, null);
      return Command.SINGLE_SUCCESS;
   }

   private int build(CommandContext<CommandSourceStack> context) {
      Player player = this.player(context);
      if (player == null) {
         return 0;
      }

      player.getScheduler().run(this.plugin, (task) -> this.plugin.build().toggle(player), null);
      return Command.SINGLE_SUCCESS;
   }

   private int reload(CommandContext<CommandSourceStack> context) {
      this.plugin.reload();
      this.plugin.messages().send(context.getSource().getSender(), "reloaded");
      return Command.SINGLE_SUCCESS;
   }

   private Player player(CommandContext<CommandSourceStack> context) {
      if (context.getSource().getExecutor() instanceof Player player) {
         return player;
      }
      this.plugin.messages().send(context.getSource().getSender(), "player-only");
      return null;
   }
}
