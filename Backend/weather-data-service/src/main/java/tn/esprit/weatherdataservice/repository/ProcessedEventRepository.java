package tn.esprit.weatherdataservice.repository;

import org.springframework.data.mongodb.repository.MongoRepository;
import tn.esprit.weatherdataservice.model.ProcessedEvent;

public interface ProcessedEventRepository extends MongoRepository<ProcessedEvent, String> {}
