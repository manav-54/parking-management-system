package com.parking.service;

import com.parking.db.DatabaseConnection;

import java.sql.*;
import java.time.Duration;
import java.time.LocalDateTime;

public class ParkingService {

    private static final double HOURLY_RATE = 20.0;

    public void parkVehicle(String vehicleNumber) {
        if (vehicleNumber == null || vehicleNumber.trim().isEmpty()) {
            System.out.println("Invalid vehicle number.");
            return;
        }
        
        vehicleNumber = vehicleNumber.trim().toUpperCase();

        try (Connection conn = DatabaseConnection.getConnection()) {
            // Check if vehicle already parked
            String checkVehicleStr = "SELECT slot_id FROM vehicles WHERE vehicle_number = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkVehicleStr)) {
                checkStmt.setString(1, vehicleNumber);
                ResultSet rs = checkStmt.executeQuery();
                if (rs.next()) {
                    System.out.println("Error: Vehicle " + vehicleNumber + " is already parked in Slot " + rs.getInt("slot_id") + ".");
                    return;
                }
            }

            // Find nearest available slot (Ordering by slot_id gives us floor 1 then floor 2)
            String findSlotStr = "SELECT slot_id, floor_number FROM parking_slots WHERE is_occupied = 0 ORDER BY slot_id ASC LIMIT 1";
            try (Statement stmt = conn.createStatement();
                 ResultSet rs = stmt.executeQuery(findSlotStr)) {
                
                if (rs.next()) {
                    int slotId = rs.getInt("slot_id");
                    int floorNumber = rs.getInt("floor_number");

                    // Assign slot and insert vehicle
                    conn.setAutoCommit(false); // Start transaction
                    try {
                        String parkVehicleStr = "INSERT INTO vehicles (vehicle_number, slot_id, entry_time) VALUES (?, ?, ?)";
                        try (PreparedStatement parkStmt = conn.prepareStatement(parkVehicleStr)) {
                            parkStmt.setString(1, vehicleNumber);
                            parkStmt.setInt(2, slotId);
                            // Using standard JDBC setting Timestamp instead of letting DB do it to avoid timezone issues when checking
                            parkStmt.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
                            parkStmt.executeUpdate();
                        }

                        String updateSlotStr = "UPDATE parking_slots SET is_occupied = 1 WHERE slot_id = ?";
                        try (PreparedStatement updateSlotStmt = conn.prepareStatement(updateSlotStr)) {
                            updateSlotStmt.setInt(1, slotId);
                            updateSlotStmt.executeUpdate();
                        }
                        
                        conn.commit();
                        System.out.println("\nSuccess! Vehicle " + vehicleNumber + " parked at Floor " + floorNumber + ", Slot " + slotId + ".\n");
                    } catch (SQLException ex) {
                        conn.rollback();
                        throw ex;
                    } finally {
                        conn.setAutoCommit(true);
                    }
                } else {
                    System.out.println("\nSorry, the parking lot is completely full.\n");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error parking vehicle: " + e.getMessage());
        }
    }

    public void exitVehicle(String vehicleNumber) {
        if (vehicleNumber == null || vehicleNumber.trim().isEmpty()) {
            System.out.println("Invalid vehicle number.");
            return;
        }

        vehicleNumber = vehicleNumber.trim().toUpperCase();

        try (Connection conn = DatabaseConnection.getConnection()) {
            String checkVehicleStr = "SELECT slot_id, entry_time FROM vehicles WHERE vehicle_number = ?";
            try (PreparedStatement checkStmt = conn.prepareStatement(checkVehicleStr)) {
                checkStmt.setString(1, vehicleNumber);
                ResultSet rs = checkStmt.executeQuery();
                if (rs.next()) {
                    int slotId = rs.getInt("slot_id");
                    Timestamp entryTime = rs.getTimestamp("entry_time");
                    LocalDateTime entryTimeLocal = entryTime.toLocalDateTime();
                    LocalDateTime exitTimeLocal = LocalDateTime.now();
                    
                    Duration duration = Duration.between(entryTimeLocal, exitTimeLocal);
                    long hours = duration.toHours();
                    long days = duration.toDays();
                    // Minimum 1 hour charge, round up for partial hours
                    long billableHours;
                    
                    if (hours == 0 && duration.toMinutes() <= 60) { // Under an hour or exact hour 
                        billableHours = 1;
                    } else if (duration.toMinutes() % 60 > 0) {
                        billableHours = hours + 1;
                    } else {
                        billableHours = hours;
                    }
                    
                    double totalCost = billableHours * HOURLY_RATE;

                    conn.setAutoCommit(false);
                    try {
                        // Remove vehicle
                        String removeVehicleStr = "DELETE FROM vehicles WHERE vehicle_number = ?";
                        try (PreparedStatement removeStmt = conn.prepareStatement(removeVehicleStr)) {
                            removeStmt.setString(1, vehicleNumber);
                            removeStmt.executeUpdate();
                        }

                        // Free slot
                        String freeSlotStr = "UPDATE parking_slots SET is_occupied = 0 WHERE slot_id = ?";
                        try (PreparedStatement freeSlotStmt = conn.prepareStatement(freeSlotStr)) {
                            freeSlotStmt.setInt(1, slotId);
                            freeSlotStmt.executeUpdate();
                        }

                        conn.commit();
                        
                        System.out.println("\n--- Exit Receipt ---");
                        System.out.println("Vehicle Number : " + vehicleNumber);
                        System.out.println("Slot Released  : " + slotId);
                        System.out.println("Entry Time     : " + entryTimeLocal);
                        System.out.println("Exit Time      : " + exitTimeLocal);
                        System.out.println("Duration       : " + duration.toMinutes() + " minutes");
                        System.out.println("Total Cost     : Rs. " + totalCost);
                        System.out.println("--------------------\n");
                    } catch (SQLException ex) {
                        conn.rollback();
                        throw ex;
                    } finally {
                        conn.setAutoCommit(true);
                    }

                } else {
                    System.out.println("\nVehicle " + vehicleNumber + " not found in the parking lot.\n");
                }
            }

        } catch (SQLException e) {
            System.err.println("Error exiting vehicle: " + e.getMessage());
        }
    }

    public void viewAvailableSlots() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            // Query for global availability
            String queryGlobal = "SELECT COUNT(*) as total, SUM(CASE WHEN is_occupied = 1 THEN 1 ELSE 0 END) as occupied FROM parking_slots";
            ResultSet rsGlobal = stmt.executeQuery(queryGlobal);
            if (rsGlobal.next()) {
                int total = rsGlobal.getInt("total");
                int occupied = rsGlobal.getInt("occupied");
                // If the sum returns null due to empty DB sum (not possible here due to seed, but good practice)
                if (rsGlobal.wasNull()) occupied = 0;
                
                int available = total - occupied;
                System.out.println("\n--- Parking Availability ---");
                System.out.println("Total Slots     : " + total);
                System.out.println("Occupied Slots  : " + occupied);
                System.out.println("Available Slots : " + available);
            }

            // Query for floor-wise availability
            System.out.println("\n--- Floor-wise Availability ---");
            String queryFloors = "SELECT floor_number, COUNT(*) as total, SUM(CASE WHEN is_occupied = 1 THEN 1 ELSE 0 END) as occupied FROM parking_slots GROUP BY floor_number ORDER BY floor_number";
            ResultSet rsFloors = stmt.executeQuery(queryFloors);
            while (rsFloors.next()) {
                int floor = rsFloors.getInt("floor_number");
                int total = rsFloors.getInt("total");
                int occupied = rsFloors.getInt("occupied");
                int available = total - occupied;
                System.out.println("Floor " + floor + ": " + available + " slots available (Total: " + total + ", Occupied: " + occupied + ")");
            }
            System.out.println("-------------------------------\n");

        } catch (SQLException e) {
            System.err.println("Error retrieving availability: " + e.getMessage());
        }
    }

    public void viewParkedVehicles() {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {
            
            String query = "SELECT v.vehicle_number, v.entry_time, s.floor_number, s.slot_id " +
                           "FROM vehicles v " +
                           "JOIN parking_slots s ON v.slot_id = s.slot_id " +
                           "ORDER BY s.floor_number, s.slot_id";
            
            ResultSet rs = stmt.executeQuery(query);
            
            System.out.println("\n--- Parked Vehicles ---");
            System.out.printf("%-15s | %-6s | %-6s | %-25s\n", "Vehicle Number", "Floor", "Slot", "Entry Time");
            System.out.println("------------------------------------------------------------------");
            
            boolean found = false;
            while (rs.next()) {
                found = true;
                String vehicleNumber = rs.getString("vehicle_number");
                int floor = rs.getInt("floor_number");
                int slot = rs.getInt("slot_id");
                Timestamp entryTime = rs.getTimestamp("entry_time");
                
                System.out.printf("%-15s | %-6d | %-6d | %-25s\n", vehicleNumber, floor, slot, entryTime.toString());
            }
            
            if (!found) {
                System.out.println("No vehicles are currently parked.");
            }
            System.out.println("------------------------------------------------------------------\n");

        } catch (SQLException e) {
            System.err.println("Error retrieving parked vehicles: " + e.getMessage());
        }
    }
}
