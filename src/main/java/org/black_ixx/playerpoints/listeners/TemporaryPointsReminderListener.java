package org.black_ixx.playerpoints.listeners;

import dev.rosewood.rosegarden.utils.StringPlaceholders;
import java.util.List;
import org.black_ixx.playerpoints.PlayerPoints;
import org.black_ixx.playerpoints.manager.DataManager;
import org.black_ixx.playerpoints.manager.LocaleManager;
import org.black_ixx.playerpoints.models.TemporaryPoints;
import org.black_ixx.playerpoints.util.PointsUtils;
import org.black_ixx.playerpoints.util.TimeUtils;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public class TemporaryPointsReminderListener implements Listener {

    private static final long MILLIS_PER_DAY = 86_400_000L;

    private final PlayerPoints plugin;
    private final DataManager dataManager;
    private final LocaleManager localeManager;

    public TemporaryPointsReminderListener(PlayerPoints plugin) {
        this.plugin = plugin;
        this.dataManager = plugin.getManager(DataManager.class);
        this.localeManager = plugin.getManager(LocaleManager.class);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        this.plugin.getScheduler().runTaskAsync(() -> {
            List<TemporaryPoints> entries = this.dataManager.getTemporaryPointEntries(player.getUniqueId());
            if (entries.isEmpty())
                return;

            long total = 0;
            for (TemporaryPoints entry : entries)
                total += entry.getAmount();

            long expiresAt = entries.get(0).getExpiresAt();
            long remaining = Math.max(0, expiresAt - System.currentTimeMillis());
            long days = remaining / MILLIS_PER_DAY;
            if (remaining % MILLIS_PER_DAY != 0)
                days++;

            int amount = (int) Math.min(Integer.MAX_VALUE, total);
            StringPlaceholders placeholders = StringPlaceholders.builder("amount", PointsUtils.formatPoints(amount))
                    .add("days", days)
                    .add("expiration", TimeUtils.formatTimestamp(expiresAt))
                    .build();

            this.plugin.getScheduler().runTask(() -> {
                if (player.isOnline())
                    this.localeManager.sendMessage(player, "temporary-points-login-reminder", placeholders);
            });
        });
    }

}
