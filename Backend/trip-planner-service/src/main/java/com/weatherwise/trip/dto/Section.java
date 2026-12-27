package com.weatherwise.trip.dto;

/** Résultat d'un appel distant : distingue « aucune donnée » de « service en panne ». */
public record Section<T>(Status status, String message, T data) {

    public enum Status { OK, NO_DATA, NOT_FOUND, UNAUTHORIZED, TIMEOUT, UNAVAILABLE, BAD_RESPONSE, ERROR, SKIPPED }

    public static <T> Section<T> ok(T data) {
        return new Section<>(Status.OK, null, data);
    }

    public static <T> Section<T> of(Status status, String message) {
        return new Section<>(status, message, null);
    }

    public boolean isOk() {
        return status == Status.OK;
    }
}
