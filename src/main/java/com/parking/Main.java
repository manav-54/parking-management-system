package com.parking;

import com.parking.db.DatabaseConnection;
import com.parking.service.ParkingService;

import java.util.Scanner;

public class Main {

    public static void main(String[] args) {
        System.out.println("Initializing Vehicle Parking Management System...");
        DatabaseConnection.initializeDatabase();

        ParkingService parkingService = new ParkingService();
        Scanner scanner = new Scanner(System.in);

        int choice = -1;

        while (true) {
            System.out.println("===== Vehicle Parking System Menu =====");
            System.out.println("1. Park Vehicle");
            System.out.println("2. Exit Vehicle");
            System.out.println("3. View Available Slots");
            System.out.println("4. View Parked Vehicles");
            System.out.println("5. Exit Application");
            System.out.print("Enter your choice: ");

            try {
                choice = Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a number between 1 and 5.\n");
                continue;
            }

            switch (choice) {
                case 1:
                    System.out.print("Enter Vehicle Number to Park: ");
                    String vehicleToPark = scanner.nextLine();
                    parkingService.parkVehicle(vehicleToPark);
                    break;
                case 2:
                    System.out.print("Enter Vehicle Number to Exit: ");
                    String vehicleToExit = scanner.nextLine();
                    parkingService.exitVehicle(vehicleToExit);
                    break;
                case 3:
                    parkingService.viewAvailableSlots();
                    break;
                case 4:
                    parkingService.viewParkedVehicles();
                    break;
                case 5:
                    System.out.println("Exiting Application. Goodbye!");
                    scanner.close();
                    System.exit(0);
                    break;
                default:
                    System.out.println("Invalid choice. Please select from 1 to 5.\n");
            }
        }
    }
}
