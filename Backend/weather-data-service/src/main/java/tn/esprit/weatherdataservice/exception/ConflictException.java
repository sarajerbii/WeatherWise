package tn.esprit.weatherdataservice.exception;

public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}