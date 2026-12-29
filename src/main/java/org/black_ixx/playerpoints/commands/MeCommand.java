package org.black_ixx.playerpoints.commands;

import dev.rosewood.rosegarden.command.framework.CommandContext;
import dev.rosewood.rosegarden.command.framework.CommandInfo;
import dev.rosewood.rosegarden.command.framework.annotation.RoseExecutable;
import dev.rosewood.rosegarden.utils.StringPlaceholders;
import org.black_ixx.playerpoints.PlayerPoints;
import org.black_ixx.playerpoints.manager.LocaleManager;
import org.black_ixx.playerpoints.util.PointsUtils;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class MeCommand extends BasePointsCommand {

    public MeCommand(PlayerPoints playerPoints) {
        super(playerPoints);
    }

    @RoseExecutable
    public void execute(CommandContext context) {
        CommandSender sender = context.getSender();
        LocaleManager localeManager = this.rosePlugin.getManager(LocaleManager.class);
        int amount = this.api.look(((Player) sender).getUniqueId());
        localeManager.sendCommandMessage(sender, "command-me-success", StringPlaceholders.builder("amount", PointsUtils.formatPoints(amount))
                .add("permanent", PointsUtils.formatPoints(this.api.lookPermanent(((Player) sender).getUniqueId())))
                .add("temporary", PointsUtils.formatPoints(this.api.lookTemporary(((Player) sender).getUniqueId())))
                .add("expiration", this.api.getNextTemporaryExpiration(((Player) sender).getUniqueId()) > 0
                        ? org.black_ixx.playerpoints.util.TimeUtils.formatTimestamp(this.api.getNextTemporaryExpiration(((Player) sender).getUniqueId())) : "-")
                .add("currency", localeManager.getCurrencyName(amount))
                .build());
    }

    @Override
    protected CommandInfo createCommandInfo() {
        return CommandInfo.builder("me")
                .descriptionKey("command-me-description")
                .permission("playerpoints.me")
                .playerOnly()
                .build();
    }

}
