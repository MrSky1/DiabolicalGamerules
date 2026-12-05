package com.diabolical.defaultgamerules;

import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

@Mod(DiabolicalDefaultGamerules.MOD_ID)
public class DiabolicalDefaultGamerules {
    public static final String MOD_ID = "diabolical_default_gamerules";

    public DiabolicalDefaultGamerules(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.addListener(this::onCreateSpawnPosition);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(this::onPlayerLoggedOut);
        NeoForge.EVENT_BUS.addListener(this::onLevelLoad);
        NeoForge.EVENT_BUS.addListener(this::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(this::onServerStopped);
        modEventBus.addListener(NetworkHandler::register);
        GameruleDefaults.initialize();
    }

    private void onCreateSpawnPosition(LevelEvent.CreateSpawnPosition event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        GameruleDefaults.apply(level);
        DefaultGameruleWorldData.get(level).setSynced(true);
    }

    private void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player)) return;
        GameruleDefaults.beginWorldSession(player.getServer());
        if (!GameruleDefaults.shouldPromptOldWorlds()) return;
        DefaultGameruleWorldData data = DefaultGameruleWorldData.get(player.getServer().overworld());
        if (!data.isSynced()) NetworkHandler.openPrompt(player, true, false);
    }

    private void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player
                && player.getServer().getPlayerList().getPlayers().isEmpty()) {
            GameruleDefaults.endWorldSession();
        }
    }

    private void onLevelLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level) GameruleDefaults.captureWorldLevel(level);
    }

    private void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) GameruleDefaults.removeWorldLevel(level);
    }

    private void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        GameruleDefaults.endWorldSession();
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("diabolical_gamerules")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> showHelp(context.getSource()))
                        .then(Commands.literal("help")
                                .executes(context -> showHelp(context.getSource())))
                        .then(Commands.literal("save_defaults")
                                .executes(context -> {
                                    int count = GameruleDefaults.saveDefaults(context.getSource().getServer());
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("Saved default gamerules to the config."),
                                            true
                                    );
                                    return count;
                                }))
                        .then(Commands.literal("remove_defaults")
                                .executes(context -> {
                                    int removed = GameruleDefaults.resetDefaults();
                                    if (removed < 0) {
                                        context.getSource().sendFailure(Component.literal(
                                                "Failed to remove default gamerules from the config. Check the server log for details."
                                        ));
                                        return 0;
                                    }
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("Removed default gamerules from the config."),
                                            true
                                    );
                                    return 1;
                                }))
                        .then(Commands.literal("sync_gamerules")
                                .executes(context -> {
                                    int count = GameruleDefaults.apply(context.getSource().getLevel());
                                    if (count == 0) {
                                        context.getSource().sendFailure(Component.literal(
                                                "No gamerules synced. Check the config contains gamerules that actually changed."
                                        ));
                                        return 0;
                                    }
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("Applied default gamerules to this world."),
                                            true
                                    );
                                    return count;
                                }))
                        .then(Commands.literal("open_editor")
                                .executes(context -> {
                                    NetworkHandler.openEditor(context.getSource().getPlayerOrException());
                                    return 1;
                                }))
                        .then(Commands.literal("open_sync_prompt")
                                .executes(context -> {
                                    NetworkHandler.openPrompt(context.getSource().getPlayerOrException(), true, true);
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("Opened gamerule sync prompt."),
                                            false
                                    );
                                    return 1;
                                }))
                        .then(Commands.literal("open_debug_prompt")
                                .executes(context -> {
                                    NetworkHandler.openPrompt(context.getSource().getPlayerOrException(), false, true);
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("Opened debug prompt."),
                                            false
                                    );
                                    return 1;
                                }))
        );
    }

    private static int showHelp(CommandSourceStack source) {
        source.sendSuccess(() -> Component.translatable(
                "commands.diabolical_default_gamerules.help.header"
        ).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.translatable(
                "commands.diabolical_default_gamerules.help.help"
        ).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.translatable(
                "commands.diabolical_default_gamerules.help.save_defaults"
        ).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.translatable(
                "commands.diabolical_default_gamerules.help.remove_defaults"
        ).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.translatable(
                "commands.diabolical_default_gamerules.help.sync_gamerules"
        ).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.translatable(
                "commands.diabolical_default_gamerules.help.open_editor"
        ).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.translatable(
                "commands.diabolical_default_gamerules.help.open_sync_prompt"
        ).withStyle(ChatFormatting.GREEN), false);
        source.sendSuccess(() -> Component.translatable(
                "commands.diabolical_default_gamerules.help.open_debug_prompt"
        ).withStyle(ChatFormatting.GREEN), false);
        return 1;
    }
}
