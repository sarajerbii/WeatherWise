package com.weatherwise.weatheralertservice.repository;

import com.weatherwise.weatheralertservice.model.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}
