package com.weatherwise.weatheralertservice.event;

/** Evenement publie quand une alerte est creee : l'e-mail est envoye en asynchrone. */
public record AlertTriggeredEvent(Long alertId, String recipient, String subject, String content) {}
