package com.weatherwise.weatheralertservice.event;

/** Evenement interne : une alerte ACTIVE vient d'etre cloturee (RESOLVED ou EXPIRED). */
public record AlertResolvedEvent(Long alertId) {}
