package tn.esprit.cityfavoritesservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CityRequest(
        @Schema(example = "Bizerte") @NotBlank @Size(max = 120) String name,
        @Schema(example = "Tunisie") @NotBlank @Size(max = 120) String country,
        @Schema(example = "37.2744") @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @Schema(example = "9.8739") @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @Schema(example = "Africa/Tunis") @Size(max = 60) String timezone) {
}
