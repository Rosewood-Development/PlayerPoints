package org.black_ixx.playerpoints.hook;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.black_ixx.playerpoints.PlayerPoints;
import org.black_ixx.playerpoints.manager.DataManager;
import org.black_ixx.playerpoints.manager.LeaderboardManager;
import org.black_ixx.playerpoints.manager.LocaleManager;
import org.black_ixx.playerpoints.models.SortedPlayer;
import org.black_ixx.playerpoints.models.Tuple;
import org.black_ixx.playerpoints.util.PointsUtils;
import org.black_ixx.playerpoints.util.TimeUtils;
import org.bukkit.OfflinePlayer;

public class PointsPlaceholderExpansion extends PlaceholderExpansion {

    private final PlayerPoints playerPoints;
    private final DataManager dataManager;
    private final LeaderboardManager leaderboardManager;
    private final LocaleManager localeManager;

    private final Cache<String, Tuple<UUID, String>> playerCache;

    public PointsPlaceholderExpansion(PlayerPoints playerPoints) {
        this.playerPoints = playerPoints;
        this.dataManager = playerPoints.getManager(DataManager.class);
        this.leaderboardManager = playerPoints.getManager(LeaderboardManager.class);
        this.localeManager = playerPoints.getManager(LocaleManager.class);

        this.playerCache = CacheBuilder.newBuilder()
                .expireAfterWrite(30, TimeUnit.MINUTES)
                .expireAfterAccess(1, TimeUnit.MINUTES)
                .build();
    }

    @Override
    public String onRequest(OfflinePlayer player, String placeholder) {
        if (player != null) {
            switch (placeholder.toLowerCase()) {
                case "points":
                    return String.valueOf(this.dataManager.getEffectivePoints(player.getUniqueId()));
                case "points_formatted":
                    return PointsUtils.formatPoints(this.dataManager.getEffectivePoints(player.getUniqueId()));
                case "points_shorthand":
                    return PointsUtils.formatPointsShorthand(this.dataManager.getEffectivePoints(player.getUniqueId()));
                case "permanent_points":
                    return String.valueOf(this.dataManager.getEffectivePermanentPoints(player.getUniqueId()));
                case "permanent_points_formatted":
                    return PointsUtils.formatPoints(this.dataManager.getEffectivePermanentPoints(player.getUniqueId()));
                case "permanent_points_shorthand":
                    return PointsUtils.formatPointsShorthand(this.dataManager.getEffectivePermanentPoints(player.getUniqueId()));
                case "temporary_points":
                case "temp_points":
                    return String.valueOf(this.dataManager.getTemporaryPoints(player.getUniqueId()));
                case "temporary_points_formatted":
                case "temp_points_formatted":
                    return PointsUtils.formatPoints(this.dataManager.getTemporaryPoints(player.getUniqueId()));
                case "temporary_points_shorthand":
                case "temp_points_shorthand":
                    return PointsUtils.formatPointsShorthand(this.dataManager.getTemporaryPoints(player.getUniqueId()));
                case "temporary_expiration":
                case "temp_expiration":
                    long expiration = this.dataManager.getNextTemporaryPointsExpiration(player.getUniqueId());
                    return String.valueOf(expiration > 0 ? expiration / 1000L : 0);
                case "temporary_expiration_formatted":
                case "temp_expiration_formatted":
                    long formattedExpiration = this.dataManager.getNextTemporaryPointsExpiration(player.getUniqueId());
                    return formattedExpiration > 0 ? TimeUtils.formatTimestamp(formattedExpiration) : "-";
                case "leaderboard_position":
                    Long position = this.leaderboardManager.getPlayerLeaderboardPosition(player.getUniqueId());
                    return String.valueOf(position != null ? position : -1);
                case "leaderboard_position_formatted":
                    try {
                        Long position1 = this.leaderboardManager.getPlayerLeaderboardPosition(player.getUniqueId());
                        return PointsUtils.formatPoints(position1 != null ? position1 : -1);
                    } catch (Exception e) {
                        return null;
                    }
            }
        }

        if (placeholder.toLowerCase().startsWith("points_for_")) {
            String suffix = placeholder.substring("points_for_".length());
            return this.getPointsByName(suffix, String::valueOf);
        } else if (placeholder.toLowerCase().startsWith("points_formatted_for_")) {
            String suffix = placeholder.substring("points_formatted_for_".length());
            return this.getPointsByName(suffix, PointsUtils::formatPoints);
        } else if (placeholder.toLowerCase().startsWith("points_shorthand_for_")) {
            String suffix = placeholder.substring("points_shorthand_for_".length());
            return this.getPointsByName(suffix, PointsUtils::formatPointsShorthand);
        } else if (placeholder.toLowerCase().startsWith("permanent_points_for_")) {
            String suffix = placeholder.substring("permanent_points_for_".length());
            return this.getPointsByName(suffix, String::valueOf, BalanceType.PERMANENT);
        } else if (placeholder.toLowerCase().startsWith("temporary_points_for_")) {
            String suffix = placeholder.substring("temporary_points_for_".length());
            return this.getPointsByName(suffix, String::valueOf, BalanceType.TEMPORARY);
        }

        if (placeholder.toLowerCase().startsWith("leaderboard_")) {
            try {
                String suffix = placeholder.substring("leaderboard_".length());
                int underscoreIndex = suffix.indexOf('_');
                int position;
                if (underscoreIndex != -1) {
                    String positionValue = suffix.substring(0, underscoreIndex);
                    suffix = suffix.substring(underscoreIndex + 1);
                    position = Integer.parseInt(positionValue);

                } else {
                    position = Integer.parseInt(suffix);
                    suffix = "";
                }

                List<SortedPlayer> leaderboard = this.leaderboardManager.getLeaderboard();
                if (position > leaderboard.size())
                    return this.localeManager.getLocaleMessage("leaderboard-empty-entry");

                SortedPlayer leader = leaderboard.get(position - 1);

                // Display the player's name
                if (suffix.isEmpty())
                    return leader.getUsername();

                switch (suffix.toLowerCase()) {
                    case "amount":
                        return String.valueOf(leader.getPoints());
                    case "amount_formatted":
                        return PointsUtils.formatPoints(leader.getPoints());
                    case "amount_shorthand":
                        return PointsUtils.formatPointsShorthand(leader.getPoints());
                }
            } catch (Exception e) {
                return null;
            }
        }

        return null;
    }

    private String getPointsByName(String username, Function<Integer, String> formatter) {
        return this.getPointsByName(username, formatter, BalanceType.TOTAL);
    }

    private String getPointsByName(String username, Function<Integer, String> formatter, BalanceType balanceType) {
        try {
            Tuple<UUID, String> target = this.playerCache.get(username, () -> {
                Tuple<UUID, String> byName = PointsUtils.getPlayerByName(username);
                if (byName == null)
                    throw new Exception("Player not found");
                return byName;
            });
            int points;
            switch (balanceType) {
                case PERMANENT:
                    points = this.dataManager.getEffectivePermanentPoints(target.getFirst());
                    break;
                case TEMPORARY:
                    points = this.dataManager.getTemporaryPoints(target.getFirst());
                    break;
                default:
                    points = this.dataManager.getEffectivePoints(target.getFirst());
                    break;
            }
            return formatter.apply(points);
        } catch (Exception e) {
            return null;
        }
    }

    private enum BalanceType {
        TOTAL,
        PERMANENT,
        TEMPORARY
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String getIdentifier() {
        return this.playerPoints.getDescription().getName().toLowerCase();
    }

    @Override
    public String getAuthor() {
        return this.playerPoints.getDescription().getAuthors().get(0);
    }

    @Override
    public String getVersion() {
        return this.playerPoints.getDescription().getVersion();
    }

}
