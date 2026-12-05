/**
 * "North Shore, Auckland, New Zealand". The region is left out when it's
 * missing or just repeats the city ("Auckland, New Zealand").
 */
export function formatLocation(place: { city?: string | null; region?: string | null; country?: string | null }): string {
  const city = place.city?.trim();
  const region = place.region?.trim();
  const showRegion = region && region.toLowerCase() !== city?.toLowerCase();
  return [city, showRegion ? region : null, place.country?.trim()].filter(Boolean).join(", ");
}
