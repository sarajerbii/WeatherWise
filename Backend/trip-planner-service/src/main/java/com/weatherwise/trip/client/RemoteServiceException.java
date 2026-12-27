package com.weatherwise.trip.client;

import org.springframework.web.client.RestClientException;

/** Sous-type de RestClientException : les gestions d'erreur existantes restent valables. */
public class RemoteServiceException extends RestClientException {
    public RemoteServiceException(String message) {
        super(message);
    }
}
