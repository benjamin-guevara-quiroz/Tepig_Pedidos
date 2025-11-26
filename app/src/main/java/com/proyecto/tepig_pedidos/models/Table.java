package com.proyecto.tepig_pedidos.models;

public class Table {
    private String id;
    private int number; // Aseguramos que existe el campo number
    private int capacity;
    private boolean available;

    public Table() {}

    public Table(String id, int number, int capacity, boolean available) {
        this.id = id;
        this.number = number;
        this.capacity = capacity;
        this.available = available;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public int getNumber() { return number; } // Getter para el número de mesa
    public void setNumber(int number) { this.number = number; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public boolean isAvailable() { return available; }
    public void setAvailable(boolean available) { this.available = available; }
}