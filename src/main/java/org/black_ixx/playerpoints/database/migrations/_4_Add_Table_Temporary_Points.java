package org.black_ixx.playerpoints.database.migrations;

import dev.rosewood.rosegarden.database.DataMigration;
import dev.rosewood.rosegarden.database.DatabaseConnector;
import dev.rosewood.rosegarden.database.MySQLConnector;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

public class _4_Add_Table_Temporary_Points extends DataMigration {

    public _4_Add_Table_Temporary_Points() {
        super(4);
    }

    @Override
    public void migrate(DatabaseConnector connector, Connection connection, String tablePrefix) throws SQLException {
        String autoIncrement = connector instanceof MySQLConnector ? " AUTO_INCREMENT" : " AUTOINCREMENT";
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE " + tablePrefix + "temporary_points (" +
                    "id INTEGER PRIMARY KEY" + autoIncrement + ", " +
                    "uuid VARCHAR(36) NOT NULL, " +
                    "points INTEGER NOT NULL, " +
                    "expires_at BIGINT NOT NULL" +
                    ")");
            statement.executeUpdate("CREATE INDEX " + tablePrefix + "temporary_points_uuid_expiry " +
                    "ON " + tablePrefix + "temporary_points (uuid, expires_at)");
        }
    }

}
