export interface City {
  id: number;
  name: string;
  country: string;
  latitude: number;
  longitude: number;
  timezone: string;
}

export interface FavoriteCity {
  id: number;
  addedAt: string; // LocalDateTime ISO-8601
  alias?: string;
  city: City;
}

export interface AddFavoriteRequest {
  cityId: number;
  alias?: string;
}

/** Corps de POST /api/cities et PUT /api/cities/{id} */
export interface CityRequest {
  name: string;
  country: string;
  latitude: number;
  longitude: number;
  timezone?: string;
}
