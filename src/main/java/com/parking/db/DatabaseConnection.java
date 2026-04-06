package com.parking.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConnection {

    private static final String URL = "jdbc:sqlite:parking.db";
    private static Connection connection = null;

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            connection = DriverManager.getConnection(URL);
        }
        return connection;
    }

    public static void initializeDatabase() {
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {

            // Create parking_slots table
            String createSlotsTable = "CREATE TABLE IF NOT EXISTS parking_slots (" +
                    "slot_id INTEGER PRIMARY KEY, " +
                    "floor_number INTEGER NOT NULL, " +
                    "is_occupied BOOLEAN NOT NULL DEFAULT 0)";
            stmt.execute(createSlotsTable);

            // Create vehicles table
            String createVehiclesTable = "CREATE TABLE IF NOT EXISTS vehicles (" +
                    "vehicle_number TEXT PRIMARY KEY, " +
                    "slot_id INTEGER NOT NULL, " +
                    "entry_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (slot_id) REFERENCES parking_slots(slot_id))";
            stmt.execute(createVehiclesTable);

            // Seed parking slots if empty
            String checkSlots = "SELECT COUNT(*) AS count FROM parking_slots";
            ResultSet rs = stmt.executeQuery(checkSlots);
            if (rs.next() && rs.getInt("count") == 0) {
                String insertSlot = "INSERT INTO parking_slots (slot_id, floor_number, is_occupied) VALUES (?, ?, 0)";
                try (PreparedStatement pstmt = conn.prepareStatement(insertSlot)) {
                    // Floor 1 (slots 1 to 30)
                    for (int i = 1; i <= 30; i++) {
                        pstmt.setInt(1, i);
                        pstmt.setInt(2, 1);
                        pstmt.addBatch();
                    }
                    // Floor 2 (slots 31 to 60)
                    for (int i = 31; i <= 60; i++) {
                        pstmt.setInt(1, i);
                        pstmt.setInt(2, 2);
                        pstmt.addBatch();
                    }
                    pstmt.executeBatch();
                }
                System.out.println("System Initialized: Created 60 parking slots across 2 floors.");
            }

        } catch (SQLException e) {
            System.err.println("Database initialization failed: " + e.getMessage());
        }
    }
}
