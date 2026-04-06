package com.parking.model;

public class ParkingSlot {
    private int slotId;
    private int floorNumber;
    private boolean isOccupied;

    public ParkingSlot(int slotId, int floorNumber, boolean isOccupied) {
        this.slotId = slotId;
        this.floorNumber = floorNumber;
        this.isOccupied = isOccupied;
    }

    public int getSlotId() {
        return slotId;
    }

    public void setSlotId(int slotId) {
        this.slotId = slotId;
    }

    public int getFloorNumber() {
        return floorNumber;
    }

    public void setFloorNumber(int floorNumber) {
        this.floorNumber = floorNumber;
    }

    public boolean isOccupied() {
        return isOccupied;
    }

    public void setOccupied(boolean isOccupied) {
        this.isOccupied = isOccupied;
    }

    @Override
    public String toString() {
        return "Slot " + slotId + " (Floor " + floorNumber + ")";
    }
}
