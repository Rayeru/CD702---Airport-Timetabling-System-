package com.example.airporttimetable.services;

public class SlotConflictException extends Exception {
    public SlotConflictException(String message) { super(message); }
}