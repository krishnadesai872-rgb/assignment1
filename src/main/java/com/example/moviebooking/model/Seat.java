package com.example.moviebooking.model;

public class Seat {
    private final String id;
    private final String screenId;
    private final String row;
    private final int col;
    private SeatStatus status = SeatStatus.AVAILABLE;
    private String holdId;

    public Seat(String id, String screenId, String row, int col) {
        this.id = id; this.screenId = screenId; this.row = row; this.col = col;
    }
    public String getId() { return id; }
    public String getScreenId() { return screenId; }
    public String getRow() { return row; }
    public int getCol() { return col; }
    public SeatStatus getStatus() { return status; }
    public void setStatus(SeatStatus status) { this.status = status; }
    public String getHoldId() { return holdId; }
    public void setHoldId(String holdId) { this.holdId = holdId; }
}
