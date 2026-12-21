package com.weatherwise.weatheralertservice.repository;

import com.weatherwise.weatheralertservice.model.UserPreferenceCache;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPreferenceCacheRepository extends JpaRepository<UserPreferenceCache, String> {
}
