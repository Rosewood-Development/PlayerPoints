package org.black_ixx.playerpoints.commands;

import dev.rosewood.rosegarden.command.argument.ArgumentHandlers;
import dev.rosewood.rosegarden.command.framework.ArgumentsDefinition;
import dev.rosewood.rosegarden.command.framework.CommandContext;
import dev.rosewood.rosegarden.command.framework.CommandInfo;
import dev.rosewood.rosegarden.command.framework.annotation.RoseExecutable;
import dev.rosewood.rosegarden.utils.StringPlaceholders;
import org.black_ixx.playerpoints.PlayerPoints;
import org.black_ixx.playerpoints.commands.arguments.StringSuggestingArgumentHandler;
import org.black_ixx.playerpoints.models.Tuple;
import org.black_ixx.playerpoints.util.PointsUtils;
import org.bukkit.command.CommandSender;
import java.util.function.Consumer;

public class PermanentCommand extends BasePointsCommand {

    public PermanentCommand(PlayerPoints playerPoints) { super(playerPoints); }

    private abstract static class Operation extends BasePointsCommand {
        protected Operation(PlayerPoints plugin) { super(plugin); }
        protected void resolve(CommandSender sender, String target, Consumer<Tuple<java.util.UUID, String>> callback) {
            PointsUtils.getPlayerByName(target, player -> {
                if (player == null) {
                    this.localeManager.sendCommandMessage(sender, target.startsWith("*") ? "unknown-account" : "unknown-player",
                            StringPlaceholders.of(target.startsWith("*") ? "account" : "player", target));
                    return;
                }
                callback.accept(player);
            });
        }
        protected StringSuggestingArgumentHandler targets() { return new StringSuggestingArgumentHandler(PointsUtils::getPlayerTabComplete); }
        protected void success(CommandSender sender, String key, Tuple<java.util.UUID, String> player) {
            this.localeManager.sendCommandMessage(sender, key, TemporaryCommand.placeholders(this.playerPoints, player, -1));
        }
    }

    public static class Give extends Operation {
        public Give(PlayerPoints plugin) { super(plugin); }
        @RoseExecutable public void execute(CommandContext context, String target, Integer amount) {
            if (amount <= 0) { this.localeManager.sendCommandMessage(context.getSender(), "invalid-amount"); return; }
            this.resolve(context.getSender(), target, player -> { if (this.api.give(player.getFirst(), PointsUtils.getSenderUUID(context.getSender()), amount)) this.success(context.getSender(), "command-permanent-give-success", player); });
        }
        @Override protected CommandInfo createCommandInfo() { return CommandInfo.builder("give").arguments(ArgumentsDefinition.builder().required("target", this.targets()).required("amount", ArgumentHandlers.INTEGER).build()).build(); }
    }
    public static class Take extends Operation {
        public Take(PlayerPoints plugin) { super(plugin); }
        @RoseExecutable public void execute(CommandContext context, String target, Integer amount) {
            if (amount <= 0) { this.localeManager.sendCommandMessage(context.getSender(), "invalid-amount"); return; }
            this.resolve(context.getSender(), target, player -> {
                if (this.api.takePermanent(player.getFirst(), PointsUtils.getSenderUUID(context.getSender()), amount)) this.success(context.getSender(), "command-permanent-take-success", player);
                else this.localeManager.sendCommandMessage(context.getSender(), "command-permanent-not-enough", StringPlaceholders.of("player", player.getSecond()));
            });
        }
        @Override protected CommandInfo createCommandInfo() { return CommandInfo.builder("take").arguments(ArgumentsDefinition.builder().required("target", this.targets()).required("amount", ArgumentHandlers.INTEGER).build()).build(); }
    }
    public static class Set extends Operation {
        public Set(PlayerPoints plugin) { super(plugin); }
        @RoseExecutable public void execute(CommandContext context, String target, Integer amount) {
            if (amount < 0) { this.localeManager.sendCommandMessage(context.getSender(), "invalid-amount"); return; }
            this.resolve(context.getSender(), target, player -> { if (this.api.set(player.getFirst(), PointsUtils.getSenderUUID(context.getSender()), amount)) this.success(context.getSender(), "command-permanent-set-success", player); });
        }
        @Override protected CommandInfo createCommandInfo() { return CommandInfo.builder("set").arguments(ArgumentsDefinition.builder().required("target", this.targets()).required("amount", ArgumentHandlers.INTEGER).build()).build(); }
    }
    public static class Reset extends Operation {
        public Reset(PlayerPoints plugin) { super(plugin); }
        @RoseExecutable public void execute(CommandContext context, String target) {
            this.resolve(context.getSender(), target, player -> { if (this.api.reset(player.getFirst(), PointsUtils.getSenderUUID(context.getSender()))) this.success(context.getSender(), "command-permanent-reset-success", player); });
        }
        @Override protected CommandInfo createCommandInfo() { return CommandInfo.builder("reset").arguments(ArgumentsDefinition.builder().required("target", this.targets()).build()).build(); }
    }
    public static class Look extends Operation {
        public Look(PlayerPoints plugin) { super(plugin); }
        @RoseExecutable public void execute(CommandContext context, String target) {
            this.resolve(context.getSender(), target, player -> this.success(context.getSender(), "command-permanent-look-success", player));
        }
        @Override protected CommandInfo createCommandInfo() { return CommandInfo.builder("look").arguments(ArgumentsDefinition.builder().required("target", this.targets()).build()).build(); }
    }

    @Override protected CommandInfo createCommandInfo() {
        return CommandInfo.builder("permanent").aliases("perm").descriptionKey("command-permanent-description")
                .permission("playerpoints.permanent").arguments(ArgumentsDefinition.builder().requiredSub("operation",
                        new Give(this.playerPoints), new Take(this.playerPoints), new Set(this.playerPoints), new Reset(this.playerPoints), new Look(this.playerPoints))).build();
    }
}
