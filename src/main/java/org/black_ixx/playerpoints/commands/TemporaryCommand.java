package org.black_ixx.playerpoints.commands;

import dev.rosewood.rosegarden.command.argument.ArgumentHandlers;
import dev.rosewood.rosegarden.command.framework.ArgumentsDefinition;
import dev.rosewood.rosegarden.command.framework.CommandContext;
import dev.rosewood.rosegarden.command.framework.CommandInfo;
import dev.rosewood.rosegarden.command.framework.annotation.RoseExecutable;
import dev.rosewood.rosegarden.utils.StringPlaceholders;
import java.util.List;
import java.util.function.Consumer;
import org.black_ixx.playerpoints.PlayerPoints;
import org.black_ixx.playerpoints.commands.arguments.StringSuggestingArgumentHandler;
import org.black_ixx.playerpoints.manager.DataManager;
import org.black_ixx.playerpoints.models.TemporaryPoints;
import org.black_ixx.playerpoints.models.Tuple;
import org.black_ixx.playerpoints.util.PointsUtils;
import org.black_ixx.playerpoints.util.TimeUtils;
import org.bukkit.command.CommandSender;

public class TemporaryCommand extends BasePointsCommand {

    public TemporaryCommand(PlayerPoints playerPoints) {
        super(playerPoints);
    }

    private abstract static class TemporaryOperation extends BasePointsCommand {

        protected TemporaryOperation(PlayerPoints playerPoints) {
            super(playerPoints);
        }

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

        protected long expiration(CommandSender sender, String duration) {
            long durationMillis = TimeUtils.parseDurationMillis(duration);
            if (durationMillis < 0 || Long.MAX_VALUE - System.currentTimeMillis() < durationMillis) {
                this.localeManager.sendCommandMessage(sender, "command-temporary-invalid-duration");
                return -1;
            }
            return System.currentTimeMillis() + durationMillis;
        }

        protected StringSuggestingArgumentHandler targets() {
            return new StringSuggestingArgumentHandler(PointsUtils::getPlayerTabComplete);
        }

    }

    public static class Give extends TemporaryOperation {
        public Give(PlayerPoints plugin) { super(plugin); }

        @RoseExecutable
        public void execute(CommandContext context, String target, Integer amount, String duration) {
            CommandSender sender = context.getSender();
            if (amount <= 0) { this.localeManager.sendCommandMessage(sender, "invalid-amount"); return; }
            long expiresAt = this.expiration(sender, duration);
            if (expiresAt < 0) return;
            this.resolve(sender, target, player -> {
                if (this.api.giveTemporary(player.getFirst(), PointsUtils.getSenderUUID(sender), amount, expiresAt))
                    this.localeManager.sendCommandMessage(sender, "command-temporary-give-success", placeholders(this.playerPoints, player, expiresAt));
            });
        }

        @Override protected CommandInfo createCommandInfo() {
            return CommandInfo.builder("give").arguments(ArgumentsDefinition.builder()
                    .required("target", this.targets()).required("amount", ArgumentHandlers.INTEGER)
                    .required("duration", ArgumentHandlers.STRING).build()).build();
        }
    }

    public static class Take extends TemporaryOperation {
        public Take(PlayerPoints plugin) { super(plugin); }

        @RoseExecutable
        public void execute(CommandContext context, String target, Integer amount) {
            CommandSender sender = context.getSender();
            if (amount <= 0) { this.localeManager.sendCommandMessage(sender, "invalid-amount"); return; }
            this.resolve(sender, target, player -> {
                if (this.api.takeTemporary(player.getFirst(), PointsUtils.getSenderUUID(sender), amount))
                    this.localeManager.sendCommandMessage(sender, "command-temporary-take-success", placeholders(this.playerPoints, player, -1));
                else
                    this.localeManager.sendCommandMessage(sender, "command-temporary-not-enough", StringPlaceholders.of("player", player.getSecond()));
            });
        }

        @Override protected CommandInfo createCommandInfo() {
            return CommandInfo.builder("take").arguments(ArgumentsDefinition.builder()
                    .required("target", this.targets()).required("amount", ArgumentHandlers.INTEGER).build()).build();
        }
    }

    public static class Set extends TemporaryOperation {
        public Set(PlayerPoints plugin) { super(plugin); }

        @RoseExecutable
        public void execute(CommandContext context, String target, Integer amount, String duration) {
            CommandSender sender = context.getSender();
            if (amount < 0) { this.localeManager.sendCommandMessage(sender, "invalid-amount"); return; }
            long expiresAt = amount == 0 ? System.currentTimeMillis() + 1000L : this.expiration(sender, duration);
            if (expiresAt < 0) return;
            this.resolve(sender, target, player -> {
                if (this.api.setTemporary(player.getFirst(), PointsUtils.getSenderUUID(sender), amount, expiresAt))
                    this.localeManager.sendCommandMessage(sender, "command-temporary-set-success", placeholders(this.playerPoints, player, expiresAt));
            });
        }

        @Override protected CommandInfo createCommandInfo() {
            return CommandInfo.builder("set").arguments(ArgumentsDefinition.builder()
                    .required("target", this.targets()).required("amount", ArgumentHandlers.INTEGER)
                    .required("duration", ArgumentHandlers.STRING).build()).build();
        }
    }

    public static class Reset extends TemporaryOperation {
        public Reset(PlayerPoints plugin) { super(plugin); }

        @RoseExecutable
        public void execute(CommandContext context, String target) {
            CommandSender sender = context.getSender();
            this.resolve(sender, target, player -> {
                if (this.api.resetTemporary(player.getFirst()))
                    this.localeManager.sendCommandMessage(sender, "command-temporary-reset-success", placeholders(this.playerPoints, player, -1));
            });
        }

        @Override protected CommandInfo createCommandInfo() {
            return CommandInfo.builder("reset").arguments(ArgumentsDefinition.builder().required("target", this.targets()).build()).build();
        }
    }

    public static class Look extends TemporaryOperation {
        public Look(PlayerPoints plugin) { super(plugin); }

        @RoseExecutable
        public void execute(CommandContext context, String target) {
            this.resolve(context.getSender(), target, player -> this.localeManager.sendCommandMessage(context.getSender(),
                    "command-temporary-look-success", placeholders(this.playerPoints, player, -1)));
        }

        @Override protected CommandInfo createCommandInfo() {
            return CommandInfo.builder("look").arguments(ArgumentsDefinition.builder().required("target", this.targets()).build()).build();
        }
    }

    public static StringPlaceholders placeholders(PlayerPoints plugin, Tuple<java.util.UUID, String> player, long explicitExpiration) {
        DataManager dataManager = plugin.getManager(DataManager.class);
        int temporary = dataManager.getTemporaryPoints(player.getFirst());
        int permanent = dataManager.getEffectivePermanentPoints(player.getFirst());
        StringBuilder expirations = new StringBuilder();
        List<TemporaryPoints> entries = dataManager.getTemporaryPointEntries(player.getFirst());
        for (TemporaryPoints entry : entries) {
            if (expirations.length() > 0) expirations.append(", ");
            expirations.append(PointsUtils.formatPoints(entry.getAmount())).append(" @ ").append(TimeUtils.formatTimestamp(entry.getExpiresAt()));
        }
        if (expirations.length() == 0) expirations.append("-");
        long nextExpiration = entries.isEmpty() ? explicitExpiration : entries.get(0).getExpiresAt();
        return StringPlaceholders.builder("player", player.getSecond())
                .add("temporary", PointsUtils.formatPoints(temporary))
                .add("permanent", PointsUtils.formatPoints(permanent))
                .add("total", PointsUtils.formatPoints((int) Math.min(Integer.MAX_VALUE, (long) temporary + permanent)))
                .add("expiration", nextExpiration > 0 ? TimeUtils.formatTimestamp(nextExpiration) : "-")
                .add("expirations", expirations.toString()).build();
    }

    @Override
    protected CommandInfo createCommandInfo() {
        return CommandInfo.builder("temporary").aliases("temp")
                .descriptionKey("command-temporary-description").permission("playerpoints.temporary")
                .arguments(ArgumentsDefinition.builder().requiredSub("operation",
                        new Give(this.playerPoints), new Take(this.playerPoints), new Set(this.playerPoints),
                        new Reset(this.playerPoints), new Look(this.playerPoints))).build();
    }
}
