package com.parkease.parkinglot.exception;

public class LotNotFoundException extends RuntimeException {
    public LotNotFoundException(String message) { super(message); }
}
