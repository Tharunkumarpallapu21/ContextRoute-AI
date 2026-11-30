> **Superseded:** This is a historical API contract. The current, authoritative route contract is [API_CONTRACT_CURRENT.md](API_CONTRACT_CURRENT.md). It specifies Valhalla-only routing, no OSRM fallback, backend-only provider credentials, graph-versioned caching, and static non-traffic ETA. Legacy OSRM payloads below are not the current implementation.

> **Legacy contract notice (2026-11-27):** This file contains older route request/response examples and must not be used as the current routing contract. The current endpoint is `POST /api/v1/routing/routes`, accepts `origin` and `destination`, and returns the shared `ApiResponse` envelope. See [API_CONTRACT_CURRENT.md](./API_CONTRACT_CURRENT.md). The active Android route implementation is `OsrmRoutingProvider` in `app/src/main/java/com/example/data/provider/RoutingProvider.kt`.

# ContextRoute AI — Android API Contract Specification

This document defines the complete backend REST API contract for the **ContextRoute AI** Android application. It establishes explicit request and response models, authentication requirements, enum serialization rules, error handling specifications, and mappings to Android components.

---

## 1. Overview & Architectural Principles

- **Base URL:** `/api/v1` (System endpoints at `/health` and `/health/ready`).
- **Data Format:** All requests and responses use standard JSON (`Content-Type: application/json`).
- **Guest-First Security Model:** Login is **not compulsory**. The app operates seamlessly via **Guest Device Tokens** passed in the HTTP Header:
  ```http
  X-Guest-Token: <UUID-v4-token>
  ```
- **Privacy Assurance:** Sensitive user profile data (such as user full names, personal emergency contact names, and personal phone numbers) remains strictly stored **on-device** via local DataStore (`UserProfileAndSettingsStore`). No personally identifiable emergency contacts are transmitted to or stored on the backend.
- **Unification of Error Responses:** All error responses follow a standard envelope:
  ```json
  {
    "error": {
      "code": "RESOURCE_NOT_FOUND",
      "message": "The requested item was not found.",
      "details": null
    }
  }
  ```
- **Rate Limiting Envelope (`429 Too Many Requests`):**
  When rate limits are exceeded, the API returns HTTP `429` with a `Retry-After: <seconds>` header:
  ```json
  {
    "error": {
      "code": "RATE_LIMIT_EXCEEDED",
      "message": "Too many requests. Please retry after 60 seconds.",
      "details": {
        "retry_after_seconds": 60
      }
    }
  }
  ```

---

## 2. Enum Serialization Alignment Rules

To ensure exact compatibility with Moshi serialization in Kotlin:

1. **Lowercase `.id` string enums (Match Kotlin `.id`):**
   - `TravelPurpose`: `"daily_commute"`, `"tourism"`, `"pilgrimage"`, `"family_trip"`, `"work"`, `"urgent_travel"`
   - `TravellingWithOption`: `"solo"`, `"family"`, `"friends"`, `"seniors"`, `"children"`, `"group"`
   - `AssistanceRequirement`: `"accessibility"`, `"mobility_support"`, `"senior_support"`, `"child_assistance"`, `"other_support"`
   - `VehicleType`: `"two_wheeler"`, `"car"`, `"auto"`, `"taxi"`, `"bus"`, `"walking"`
   - `RoutePreferenceOption`: `"avoid_tolls"`, `"avoid_highways"`, `"better_road_quality"`, `"accessibility_support"`
   - `ExploreCategoryType`: `"tourist_places"`, `"temples_pilgrimage"`, `"hill_stations"`, `"beaches"`, `"waterfalls"`, `"historical_places"`, `"forts_heritage"`, `"nature_wildlife"`, `"lakes_parks"`, `"weekend_getaways"`, `"family_destinations"`, `"nearby_places"`
   - `HazardCategory`: `"pothole"`, `"damaged_road"`, `"road_construction"`, `"waterlogging"`, `"accident_obstruction"`, `"fallen_tree"`, `"road_blockage"`, `"other_hazard"`
   - `HazardLocalStatus`: `"SAVED_LOCALLY"`, `"PENDING_SYNC"`, `"FAILED"`

2. **Uppercase `.name` string enums (Match Kotlin `.name`):**
   - `IndiaRegion`: `"NORTH"`, `"SOUTH"`, `"WEST"`, `"EAST"`, `"CENTRAL"`
   - `NearbyFacilityCategory`: `"ALL"`, `"TOURIST_ATTRACTIONS"`, `"RESTAURANTS_FOOD"`, `"HOSPITALS"`, `"FUEL_STATIONS"`, `"PARKING"`, `"OTHER_FACILITIES"`
   - `EmergencyFacilityType`: `"HOSPITALS"`, `"EMERGENCY_MEDICAL"`, `"POLICE_STATIONS"`, `"OTHER"`
   - `SearchEntryKind`: `"START_LOCATION"`, `"DESTINATION"`, `"ROUTE_PAIR"`
   - `DataSourceProvenance`: `"ACTUAL_PROVIDER"`, `"COMMUNITY_REPORTED"`, `"LOCAL_DEMO"`, `"UNAVAILABLE"`

---

## 3. System & Health Endpoints

### 3.1 Liveness Probe
Checks whether the FastAPI application server process is alive.

- **Path:** `GET /health`
- **Authentication:** None (Public)
- **Response Body (`200 OK`):**
  ```json
  {
    "status": "healthy",
    "timestamp": "2025-02-23T10:00:00Z"
  }
  ```

---

### 3.2 Readiness Probe
Verifies database connectivity and PostGIS extension status.

- **Path:** `GET /health/ready`
- **Authentication:** None (Public)
- **Response Body (`200 OK`):**
  ```json
  {
    "status": "ready",
    "database": "connected",
    "postgis": "available",
    "timestamp": "2025-02-23T10:00:00Z"
  }
  ```
- **Error Response (`503 Service Unavailable`):**
  ```json
  {
    "error": {
      "code": "DATABASE_UNAVAILABLE",
      "message": "Database connection failed or PostGIS extension unavailable.",
      "details": null
    }
  }
  ```

---

## 4. Guest Session Management APIs

### 4.1 Create Guest Session
Generates a new guest device session, returning an active token and a persistent recovery secret.

- **Path:** `POST /api/v1/auth/guest-session`
- **Authentication:** None
- **Request Body:**
  ```json
  {
    "installation_id": "inst_9876543210_abc",
    "device_info": "Pixel 7 - Android 14",
    "app_version": "1.0.0"
  }
  ```
- **Response Body (`201 Created`):**
  ```json
  {
    "guest_token": "gt_a1b2c3d4e5f67890abcdef1234567890",
    "recovery_secret": "sec_x9y8z7w6v5u4t3s2r1q0",
    "installation_id": "inst_9876543210_abc",
    "created_at": "2025-02-23T10:00:00Z",
    "expires_at": "2026-02-23T10:00:00Z"
  }
  ```

---

### 4.2 Validate Active Guest Session
Checks token validity without modifying session state.

- **Path:** `POST /api/v1/auth/guest-session/validate`
- **Authentication:** `X-Guest-Token` required
- **Request Body:** None
- **Response Body (`200 OK`):**
  ```json
  {
    "valid": true,
    "guest_token": "gt_a1b2c3d4e5f67890abcdef1234567890",
    "last_active": "2025-02-23T10:05:00Z"
  }
  ```

---

### 4.3 Recover Guest Session
Recovers a session on reinstall or device change using the installation ID and recovery secret.

- **Path:** `POST /api/v1/auth/guest-session/recover`
- **Authentication:** None
- **Request Body:**
  ```json
  {
    "installation_id": "inst_9876543210_abc",
    "recovery_secret": "sec_x9y8z7w6v5u4t3s2r1q0"
  }
  ```
- **Response Body (`200 OK`):**
  ```json
  {
    "guest_token": "gt_new_token_1234567890abcdef",
    "recovery_secret": "sec_x9y8z7w6v5u4t3s2r1q0",
    "status": "recovered"
  }
  ```

---

### 4.4 Rotate Guest Session Token
Rotates the active session token, revoking the previous token hash.

- **Path:** `POST /api/v1/auth/guest-session/rotate`
- **Authentication:** `X-Guest-Token` required
- **Request Body:** None
- **Response Body (`200 OK`):**
  ```json
  {
    "guest_token": "gt_rotated_token_9876543210fedcba",
    "rotated_at": "2025-02-23T10:10:00Z"
  }
  ```

---

### 4.5 Revoke Guest Session
Explicitly invalidates and revokes a guest session.

- **Path:** `DELETE /api/v1/auth/guest-session`
- **Authentication:** `X-Guest-Token` required
- **Request Body:** None
- **Response Body (`200 OK`):**
  ```json
  {
    "status": "revoked"
  }
  ```

---

## 5. User Travel Preferences APIs

### 5.1 Get Travel Preferences
- **Path:** `GET /api/v1/preferences`
- **Authentication:** `X-Guest-Token` required
- **Response Body (`200 OK`):**
  ```json
  {
    "selected_purpose": "family_trip",
    "travelling_with": ["family", "children"],
    "assistance_requirements": ["child_assistance"],
    "selected_vehicle": "car",
    "route_preferences": ["avoid_tolls", "better_road_quality"],
    "updated_at": "2025-02-23T10:00:00Z"
  }
  ```

---

### 5.2 Update Travel Preferences
- **Path:** `PUT /api/v1/preferences`
- **Authentication:** `X-Guest-Token` required
- **Request Body:**
  ```json
  {
    "selected_purpose": "family_trip",
    "travelling_with": ["family", "children"],
    "assistance_requirements": ["child_assistance"],
    "selected_vehicle": "car",
    "route_preferences": ["avoid_tolls", "better_road_quality"]
  }
  ```
- **Response Body (`200 OK`):**
  ```json
  {
    "status": "success",
    "updated_at": "2025-02-23T10:02:00Z"
  }
  ```

---

## 6. Saved Places APIs

### 6.1 Get Saved Places
- **Path:** `GET /api/v1/saved-places`
- **Authentication:** `X-Guest-Token` required
- **Response Body (`200 OK`):**
  ```json
  {
    "saved_destination_ids": ["dest_taj_mahal", "dest_munnar"],
    "places": [
      {
        "destination_id": "dest_taj_mahal",
        "user_note": "Visit during early morning",
        "saved_at": "2025-02-23T10:00:00Z"
      }
    ],
    "total": 1
  }
  ```

---

### 6.2 Toggle / Save Place
- **Path:** `POST /api/v1/saved-places/toggle`
- **Authentication:** `X-Guest-Token` required
- **Request Body:**
  ```json
  {
    "destination_id": "dest_taj_mahal",
    "user_note": "Optional note"
  }
  ```
- **Response Body (`200 OK`):**
  ```json
  {
    "destination_id": "dest_taj_mahal",
    "is_saved": true
  }
  ```

---

### 6.3 Update Note on Saved Place
- **Path:** `PATCH /api/v1/saved-places/{destination_id}`
- **Authentication:** `X-Guest-Token` required
- **Request Body:**
  ```json
  {
    "user_note": "Updated travel notes for Taj Mahal"
  }
  ```
- **Response Body (`200 OK`):**
  ```json
  {
    "destination_id": "dest_taj_mahal",
    "user_note": "Updated travel notes for Taj Mahal",
    "updated_at": "2025-02-23T10:15:00Z"
  }
  ```

---

### 6.4 Single Item Removal (Idempotent)
- **Path:** `DELETE /api/v1/saved-places/{destination_id}`
- **Authentication:** `X-Guest-Token` required
- **Response Body (`200 OK`):**
  ```json
  {
    "destination_id": "dest_taj_mahal",
    "removed": true
  }
  ```

---

### 6.5 Clear All Saved Places
- **Path:** `DELETE /api/v1/saved-places`
- **Authentication:** `X-Guest-Token` required
- **Response Body (`200 OK`):**
  ```json
  {
    "status": "cleared",
    "count_removed": 2
  }
  ```

---

## 7. Recent Searches APIs

### 7.1 Get Recent Searches (Paginated)
- **Path:** `GET /api/v1/recent-searches`
- **Authentication:** `X-Guest-Token` required
- **Query Parameters:** `limit` (int, default 20, max 50), `offset` (int, default 0)
- **Response Body (`200 OK`):**
  ```json
  {
    "entries": [
      {
        "entry_id": "rs_123456",
        "kind": "ROUTE_PAIR",
        "primary_label": "Taj Mahal, Agra",
        "secondary_label": "Uttar Pradesh",
        "latitude": 27.1751,
        "longitude": 78.0421,
        "start_label": "Connaught Place, New Delhi",
        "start_lat": 28.6315,
        "start_lon": 77.2167,
        "destination_id": "dest_taj_mahal",
        "timestamp_millis": 1740304800000
      }
    ],
    "total": 1,
    "limit": 20,
    "offset": 0
  }
  ```

---

### 7.2 Record Recent Search Entry
- **Path:** `POST /api/v1/recent-searches`
- **Authentication:** `X-Guest-Token` required
- **Request Body:**
  ```json
  {
    "kind": "ROUTE_PAIR",
    "primary_label": "Taj Mahal, Agra",
    "secondary_label": "Uttar Pradesh",
    "latitude": 27.1751,
    "longitude": 78.0421,
    "start_label": "Connaught Place, New Delhi",
    "start_lat": 28.6315,
    "start_lon": 77.2167,
    "destination_id": "dest_taj_mahal"
  }
  ```
- **Response Body (`201 Created`):**
  ```json
  {
    "entry_id": "rs_123456",
    "status": "recorded"
  }
  ```

---

### 7.3 Clear Recent Searches
- **Path:** `DELETE /api/v1/recent-searches`
- **Authentication:** `X-Guest-Token` required
- **Response Body (`200 OK`):**
  ```json
  {
    "status": "cleared"
  }
  ```

---

## 8. Routing & Directions APIs

### 8.1 Calculate Route & Alternatives
Calculates up to 3 route alternatives between coordinates (`lat` in `[-90, 90]`, `lon` in `[-180, 180]`).

- **Path:** `POST /api/v1/routing/calculate`
- **Authentication:** `X-Guest-Token` optional
- **Request Body:**
  ```json
  {
    "start": { "latitude": 28.6139, "longitude": 77.2090 },
    "destination": { "latitude": 27.1751, "longitude": 78.0421 },
    "preferences": {
      "selected_purpose": "family_trip",
      "travelling_with": ["family"],
      "assistance_requirements": [],
      "selected_vehicle": "car",
      "route_preferences": ["avoid_tolls", "better_road_quality"]
    }
  }
  ```
- **Response Body (`200 OK`):**
  ```json
  {
    "status": "SUCCESS",
    "provider_name": "OpenStreetMap / OSRM via ContextRoute API",
    "profile_used": "driving",
    "routes": [
      {
        "route_id": "osrm_route_1",
        "route_label": "Route 1",
        "distance_km": 210.5,
        "duration_minutes": 215,
        "characteristics": ["Primary provider route", "Uses NH 19"],
        "highway_names": ["NH 19", "Yamuna Expressway"],
        "toll_note": "Includes national highway/expressway segments",
        "road_condition_note": "1 community hazard reported near this route",
        "suitability_reasons": [
          "Shortest estimated travel time (3h 35m)",
          "Highway corridor via NH 19"
        ],
        "preference_caveats": [
          "Public OSRM routing does not guarantee toll-free road exclusion."
        ],
        "nearby_hazards": [
          {
            "report_id": "HAZ-8921",
            "hazard_type": "pothole",
            "description": "Deep crater near Yamuna Toll plaza",
            "latitude": 27.5000,
            "longitude": 77.6000,
            "location_name": "Yamuna Expressway Km 82",
            "photo_path": null,
            "created_at_millis": 1740300000000,
            "local_status": "SAVED_LOCALLY",
            "sync_status_label": "Community-reported"
          }
        ],
        "geometry": [
          { "latitude": 28.6139, "longitude": 77.2090 },
          { "latitude": 27.1751, "longitude": 78.0421 }
        ],
        "steps": [
          {
            "instruction": "Start along Radial Road",
            "road_name": "Radial Road",
            "distance_meters": 450.0,
            "duration_seconds": 60.0,
            "maneuver_location": { "latitude": 28.6139, "longitude": 77.2090 }
          }
        ],
        "provenance": "ACTUAL_PROVIDER"
      }
    ]
  }
  ```

---

## 9. Geocoding & Search APIs

### 9.1 Search Places
- **Path:** `GET /api/v1/geocoding/search`
- **Query Parameters:** `query` (string, min_length=2)
- **Response Body (`200 OK`):**
  ```json
  {
    "status": "SUCCESS",
    "note": "OpenStreetMap Nominatim via ContextRoute API",
    "places": [
      {
        "id": "osm_1029384",
        "title": "Taj Mahal",
        "subtitle": "Agra, Uttar Pradesh",
        "coordinates": { "latitude": 27.1751, "longitude": 78.0421 },
        "provenance": "ACTUAL_PROVIDER",
        "linked_destination_id": "dest_taj_mahal"
      }
    ]
  }
  ```

---

### 9.2 Typeahead Search Suggestions
- **Path:** `GET /api/v1/geocoding/suggestions`
- **Query Parameters:** `query` (string, min_length=2), `limit` (int, default 5, max 10), `lat` (float, optional), `lon` (float, optional)
- **Response Body (`200 OK`):**
  ```json
  {
    "suggestions": [
      {
        "id": "osm_1029384",
        "title": "Taj Mahal",
        "subtitle": "Agra, Uttar Pradesh",
        "coordinates": { "latitude": 27.1751, "longitude": 78.0421 },
        "linked_destination_id": "dest_taj_mahal"
      }
    ]
  }
  ```

---

### 9.3 Reverse Geocode Coordinate
- **Path:** `GET /api/v1/geocoding/reverse`
- **Query Parameters:** `lat` (float, `[-90, 90]`), `lon` (float, `[-180, 180]`)
- **Response Body (`200 OK`):**
  ```json
  {
    "status": "SUCCESS",
    "display_name": "Taj Mahal, Agra",
    "subtitle": "Agra, Uttar Pradesh"
  }
  ```

---

## 10. Hazard Reporting & Status APIs

### 10.1 Submit Single Hazard Report (Idempotent)
Submits a hazard report. If a report with the same `client_report_id` was already received, the API returns HTTP `200 OK` with the existing `report_id` without creating a duplicate record.

- **Memory / Payload Constraint:** To preserve Render free-tier RAM limits (512 MB max memory), base64 photo strings are limited to **max 1 MB** per payload.
- **Path:** `POST /api/v1/hazards`
- **Authentication:** `X-Guest-Token` required
- **Request Body:**
  ```json
  {
    "client_report_id": "LOC-RPT-A1B2C3",
    "hazard_type": "pothole",
    "description": "Deep pothole on outer lane",
    "latitude": 28.6139,
    "longitude": 77.2090,
    "location_name": "Connaught Place, New Delhi",
    "photo_base64": null,
    "created_at_millis": 1740304800000
  }
  ```
- **Response Body (`201 Created` or `200 OK` if duplicate):**
  ```json
  {
    "report_id": "HAZ-8921",
    "client_report_id": "LOC-RPT-A1B2C3",
    "status": "SYNCED",
    "sync_status_label": "Community-reported",
    "created_at_millis": 1740304800000
  }
  ```

---

### 10.2 Get Nearby Hazards (PostGIS Radius Query)
- **Path:** `GET /api/v1/hazards/nearby`
- **Query Parameters:** `lat` (float), `lon` (float), `radius_km` (float, default 5.0, `max=50.0`), `limit` (int, default 50)
- **Response Body (`200 OK`):**
  ```json
  {
    "hazards": [
      {
        "report_id": "HAZ-8921",
        "hazard_type": "pothole",
        "description": "Deep pothole on outer lane",
        "latitude": 28.6139,
        "longitude": 77.2090,
        "location_name": "Connaught Place, New Delhi",
        "photo_path": null,
        "created_at_millis": 1740304800000,
        "local_status": "SAVED_LOCALLY",
        "sync_status_label": "Community-reported"
      }
    ]
  }
  ```

---

### 10.3 Batch Offline Hazard Sync (Idempotent)
- **Path:** `POST /api/v1/hazards/sync`
- **Authentication:** `X-Guest-Token` required
- **Request Body:**
  ```json
  {
    "reports": [
      {
        "client_report_id": "LOC-RPT-X1Y2Z3",
        "hazard_type": "waterlogging",
        "description": "Water accumulated near flyover",
        "latitude": 28.5672,
        "longitude": 77.2100,
        "location_name": "AIIMS Flyover",
        "created_at_millis": 1740301200000
      }
    ]
  }
  ```
- **Response Body (`200 OK`):**
  ```json
  {
    "synced_count": 1,
    "results": [
      {
        "client_report_id": "LOC-RPT-X1Y2Z3",
        "server_report_id": "HAZ-9012",
        "status": "SYNCED",
        "message": "Successfully synchronized"
      }
    ]
  }
  ```

---

### 10.4 Get Hazard Report Status
- **Path:** `GET /api/v1/hazards/{report_id}`
- **Authentication:** None
- **Response Body (`200 OK`):**
  ```json
  {
    "report_id": "HAZ-8921",
    "hazard_type": "pothole",
    "status": "ACTIVE",
    "location_name": "Connaught Place, New Delhi",
    "created_at_millis": 1740304800000,
    "resolved_at_millis": null
  }
  ```

---

### 10.5 Update Hazard Status (Mark Resolved by Owner)
- **Path:** `PATCH /api/v1/hazards/{report_id}/status`
- **Authentication:** `X-Guest-Token` required (must match submitting session)
- **Request Body:**
  ```json
  {
    "status": "RESOLVED"
  }
  ```
- **Response Body (`200 OK`):**
  ```json
  {
    "report_id": "HAZ-8921",
    "status": "RESOLVED",
    "updated_at": "2025-02-23T10:20:00Z"
  }
  ```

---

## 11. Explore & Catalog APIs

### 11.1 Get Explore Categories
- **Path:** `GET /api/v1/explore/categories`
- **Response Body (`200 OK`):**
  ```json
  {
    "categories": [
      {
        "id": "tourist_places",
        "title": "Tourist Places",
        "subtitle": "Explore iconic landmarks across India.",
        "banner_description": "Iconic monuments, scenic viewpoints, and celebrated cultural landmarks."
      }
    ]
  }
  ```

---

### 11.2 Get Destinations (Paginated with Category & Filter Options)
- **Path:** `GET /api/v1/explore/destinations`
- **Query Parameters:** `category_id` (optional), `featured` (bool, optional), `query` (optional), `limit` (int, default 20, max 100), `offset` (int, default 0)
- **Response Body (`200 OK`):**
  ```json
  {
    "destinations": [
      {
        "destination_id": "dest_taj_mahal",
        "destination_name": "Taj Mahal",
        "category_id": "tourist_places",
        "additional_categories": ["historical_places", "forts_heritage", "family_destinations"],
        "city": "Agra",
        "state": "Uttar Pradesh",
        "region": "NORTH",
        "short_introduction": "Iconic white marble mausoleum along the Yamuna River in Agra.",
        "description": "Built in the 17th century...",
        "highlights": ["Main Marble Mausoleum", "Charbagh Reflecting Pool"],
        "latitude": 27.1751,
        "longitude": 78.0421,
        "nearby_attractions": ["Agra Fort", "Mehtab Bagh"],
        "travel_notes": "Verify entry gate timings before departure.",
        "is_featured": true,
        "is_family_friendly": true
      }
    ],
    "total": 1,
    "limit": 20,
    "offset": 0
  }
  ```

---

### 11.3 Get Destination Details by ID
- **Path:** `GET /api/v1/explore/destinations/{id}`
- **Response Body (`200 OK`):** Single Destination object containing `additional_categories`.

---

## 12. Nearby Facilities APIs

### 12.1 Get Nearby Facilities (Paginated PostGIS Query)
- **Path:** `GET /api/v1/nearby/places`
- **Query Parameters:** `lat` (float, `[-90, 90]`), `lon` (float, `[-180, 180]`), `category` (optional enum `NearbyFacilityCategory`), `radius_km` (float, default 25.0, `max=50.0`), `limit` (int, default 20, max 100), `offset` (int, default 0)
- **Response Body (`200 OK`):**
  ```json
  {
    "places": [
      {
        "place_id": "np_agra_taj",
        "name": "Taj Mahal East Gate",
        "category": "TOURIST_ATTRACTIONS",
        "address": "Dharmapuri, Forest Colony, Tajganj",
        "city": "Agra",
        "state": "Uttar Pradesh",
        "latitude": 27.1751,
        "longitude": 78.0421,
        "linked_destination_id": "dest_taj_mahal",
        "facility_note": "Monument entry zone"
      }
    ],
    "total": 1,
    "limit": 20,
    "offset": 0
  }
  ```

---

## 13. Emergency Facilities APIs

### 13.1 Get Emergency Facilities (Paginated)
- **Path:** `GET /api/v1/emergency/facilities`
- **Query Parameters:** `city` (optional), `type` (optional enum `EmergencyFacilityType`), `limit` (int, default 20, max 100), `offset` (int, default 0)
- **Response Body (`200 OK`):**
  ```json
  {
    "facilities": [
      {
        "facility_id": "em_hosp_delhi_aiims",
        "name": "AIIMS Trauma & Emergency Block",
        "type": "HOSPITALS",
        "address": "Sri Aurobindo Marg, Ansari Nagar",
        "city": "New Delhi",
        "state": "Delhi",
        "latitude": 28.5672,
        "longitude": 77.2100,
        "phone_number": null,
        "operating_hours_note": "Verify emergency reception directly on arrival"
      }
    ],
    "total": 1,
    "limit": 20,
    "offset": 0
  }
  ```

---
*End of Updated API Contract Specification.*
