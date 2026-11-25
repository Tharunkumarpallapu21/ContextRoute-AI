import logging
from typing import List, Optional
from sqlalchemy import func, select
from sqlalchemy.orm import Session

from app.core.exceptions import NotFoundError
from app.models.catalog import Destination, EmergencyFacility, NearbyPlace
from app.models.utils import utc_now
from app.repositories.catalog_repository import CatalogRepository
from app.schemas.catalog import (
    DestinationSchema,
    DestinationsListResponse,
    EmergencyFacilitiesListResponse,
    EmergencyFacilitySchema,
    ExploreCategoriesResponse,
    ExploreCategorySchema,
    NearbyPlaceSchema,
    NearbyPlacesListResponse,
)

logger = logging.getLogger(__name__)

# The 12 Explore Categories matching Kotlin model definitions
STATIC_CATEGORIES = [
    ExploreCategorySchema(
        id="tourist_places",
        title="Tourist Places",
        subtitle="Explore iconic landmarks across India.",
        banner_description="Iconic monuments, scenic viewpoints, and celebrated cultural landmarks.",
    ),
    ExploreCategorySchema(
        id="temples_pilgrimage",
        title="Temples & Pilgrimage",
        subtitle="Explore spiritual destinations across India.",
        banner_description="Historic temples, sacred river ghats, and revered pilgrimage towns.",
    ),
    ExploreCategorySchema(
        id="hill_stations",
        title="Hill Stations",
        subtitle="Cool mountain retreats and misty valleys.",
        banner_description="Scenic Himalayan, Western Ghats, and Eastern Ghats hill towns.",
    ),
    ExploreCategorySchema(
        id="beaches",
        title="Beaches",
        subtitle="Coastal stretches and island shores.",
        banner_description="Sandy shorelines, coastal bays, and calm island beaches across India.",
    ),
    ExploreCategorySchema(
        id="waterfalls",
        title="Waterfalls",
        subtitle="Cascading falls and forested valleys.",
        banner_description="Natural waterfalls nestled in lush hills and monsoon forests.",
    ),
    ExploreCategorySchema(
        id="historical_places",
        title="Historical Places",
        subtitle="Centuries-old monuments and ancient sites.",
        banner_description="Archaeological complexes, ancient carvings, and architectural landmarks.",
    ),
    ExploreCategorySchema(
        id="forts_heritage",
        title="Forts & Heritage",
        subtitle="Royal citadels, palaces, and heritage sites.",
        banner_description="Hilltop forts, royal palaces, and living heritage precincts.",
    ),
    ExploreCategorySchema(
        id="nature_wildlife",
        title="Nature & Wildlife",
        subtitle="National parks, reserves, and forests.",
        banner_description="Protected forests, wildlife sanctuaries, and scenic biodiversity reserves.",
    ),
    ExploreCategorySchema(
        id="lakes_parks",
        title="Lakes & Parks",
        subtitle="Peaceful waterfronts and green gardens.",
        banner_description="Scenic lakes, botanical gardens, and serene public waterfront parks.",
    ),
    ExploreCategorySchema(
        id="weekend_getaways",
        title="Weekend Getaways",
        subtitle="Short refreshing escapes from major cities.",
        banner_description="Accessible scenic drives, hillside retreats, and short-break towns.",
    ),
    ExploreCategorySchema(
        id="family_destinations",
        title="Family Destinations",
        subtitle="Welcoming spots suited for all age groups.",
        banner_description="Clean parks, heritage promenades, and easy-to-visit family places.",
    ),
    ExploreCategorySchema(
        id="nearby_places",
        title="Nearby Places",
        subtitle="Explore attractions and essential stops nearby.",
        banner_description="Local landmarks, food stops, hospitals, fuel, and parking around your location.",
    ),
]

class CatalogService:
    @staticmethod
    def get_categories() -> ExploreCategoriesResponse:
        return ExploreCategoriesResponse(categories=STATIC_CATEGORIES)

    @staticmethod
    def get_destinations(
        db: Session,
        category_id: Optional[str] = None,
        featured: Optional[bool] = None,
        query: Optional[str] = None,
        limit: int = 20,
        offset: int = 0,
    ) -> DestinationsListResponse:
        CatalogService.seed_initial_catalog_data(db)
        items, total = CatalogRepository.get_destinations(
            db=db, category_id=category_id, featured=featured, query=query, limit=limit, offset=offset
        )
        dest_schemas = [
            DestinationSchema(
                destination_id=d.destination_id,
                destination_name=d.destination_name,
                category_id=d.category_id,
                additional_categories=d.additional_categories or [],
                city=d.city,
                state=d.state,
                region=d.region,
                short_introduction=d.short_introduction,
                description=d.description,
                highlights=d.highlights or [],
                latitude=d.latitude,
                longitude=d.longitude,
                nearby_attractions=d.nearby_attractions or [],
                travel_notes=d.travel_notes,
                is_featured=d.is_featured,
                is_family_friendly=d.is_family_friendly,
            )
            for d in items
        ]
        return DestinationsListResponse(destinations=dest_schemas, total=total, limit=limit, offset=offset)

    @staticmethod
    def get_destination_by_id(db: Session, destination_id: str) -> DestinationSchema:
        CatalogService.seed_initial_catalog_data(db)
        d = CatalogRepository.get_destination_by_id(db, destination_id)
        if not d:
            raise NotFoundError(f"Destination '{destination_id}' not found.")

        return DestinationSchema(
            destination_id=d.destination_id,
            destination_name=d.destination_name,
            category_id=d.category_id,
            additional_categories=d.additional_categories or [],
            city=d.city,
            state=d.state,
            region=d.region,
            short_introduction=d.short_introduction,
            description=d.description,
            highlights=d.highlights or [],
            latitude=d.latitude,
            longitude=d.longitude,
            nearby_attractions=d.nearby_attractions or [],
            travel_notes=d.travel_notes,
            is_featured=d.is_featured,
            is_family_friendly=d.is_family_friendly,
        )

    @staticmethod
    def get_nearby_places(
        db: Session,
        lat: float,
        lon: float,
        category: Optional[str] = None,
        radius_km: float = 25.0,
        limit: int = 20,
        offset: int = 0,
    ) -> NearbyPlacesListResponse:
        CatalogService.seed_initial_catalog_data(db)
        items, total = CatalogRepository.get_nearby_places(
            db=db, lat=lat, lon=lon, category=category, radius_km=radius_km, limit=limit, offset=offset
        )
        place_schemas = [
            NearbyPlaceSchema(
                place_id=p.place_id,
                name=p.name,
                category=p.category,
                address=p.address,
                city=p.city,
                state=p.state,
                latitude=p.latitude,
                longitude=p.longitude,
                linked_destination_id=p.linked_destination_id,
                facility_note=p.facility_note,
            )
            for p in items
        ]
        return NearbyPlacesListResponse(places=place_schemas, total=total, limit=limit, offset=offset)

    @staticmethod
    def get_emergency_facilities(
        db: Session,
        city: Optional[str] = None,
        facility_type: Optional[str] = None,
        limit: int = 20,
        offset: int = 0,
    ) -> EmergencyFacilitiesListResponse:
        CatalogService.seed_initial_catalog_data(db)
        items, total = CatalogRepository.get_emergency_facilities(
            db=db, city=city, facility_type=facility_type, limit=limit, offset=offset
        )
        fac_schemas = [
            EmergencyFacilitySchema(
                facility_id=f.facility_id,
                name=f.name,
                type=f.type,
                address=f.address,
                city=f.city,
                state=f.state,
                latitude=f.latitude,
                longitude=f.longitude,
                phone_number=f.phone_number,
                operating_hours_note=f.operating_hours_note,
            )
            for f in items
        ]
        return EmergencyFacilitiesListResponse(facilities=fac_schemas, total=total, limit=limit, offset=offset)

    @staticmethod
    def seed_initial_catalog_data(db: Session) -> None:
        """Seeds initial Indian landmark catalog data if database tables are empty."""
        is_postgres = db.bind is not None and "postgresql" in db.bind.dialect.name
        has_dests = db.execute(select(Destination.id).limit(1)).scalar_one_or_none()
        if not has_dests:
            now = utc_now()
            demo_dests = [
                Destination(
                    destination_id="dest_taj_mahal",
                    destination_name="Taj Mahal",
                    category_id="tourist_places",
                    additional_categories=["historical_places", "forts_heritage", "family_destinations"],
                    city="Agra",
                    state="Uttar Pradesh",
                    region="NORTH",
                    short_introduction="Iconic white marble mausoleum along Yamuna River in Agra.",
                    description="Built in the 17th century, the Taj Mahal stands amidst symmetrical Mughal gardens.",
                    highlights=["Main Marble Mausoleum", "Charbagh Reflecting Pool", "Yamuna Riverfront View"],
                    latitude=27.1751,
                    longitude=78.0421,
                    geom=func.ST_MakePoint(78.0421, 27.1751) if is_postgres else None,
                    nearby_attractions=["Agra Fort", "Mehtab Bagh"],
                    travel_notes="Verify entry gate timings before departure.",
                    is_featured=True,
                    is_family_friendly=True,
                    created_at=now,
                    updated_at=now,
                ),
                Destination(
                    destination_id="dest_munnar",
                    destination_name="Munnar",
                    category_id="hill_stations",
                    additional_categories=["nature_wildlife", "weekend_getaways", "family_destinations"],
                    city="Munnar",
                    state="Kerala",
                    region="SOUTH",
                    short_introduction="Rolling tea estates and cool Western Ghats valleys in Idukki.",
                    description="Situated in Kerala's Western Ghats, Munnar is known for emerald tea plantations and winding hill roads.",
                    highlights=["Tea Museum & Estates", "Top Station Viewpoint", "Mattupetty Dam"],
                    latitude=10.0889,
                    longitude=77.0595,
                    geom=func.ST_MakePoint(77.0595, 10.0889) if is_postgres else None,
                    nearby_attractions=["Eravikulam National Park", "Attukad Waterfalls"],
                    travel_notes="Hill roads include hairpin bends; daytime travel recommended.",
                    is_featured=True,
                    is_family_friendly=True,
                    created_at=now,
                    updated_at=now,
                ),
                Destination(
                    destination_id="dest_hampi",
                    destination_name="Hampi",
                    category_id="historical_places",
                    additional_categories=["tourist_places", "forts_heritage", "temples_pilgrimage"],
                    city="Hampi",
                    state="Karnataka",
                    region="SOUTH",
                    short_introduction="Ancient Vijayanagara stone monuments set among granite boulder hills.",
                    description="Spread along the Tungabhadra River, Hampi preserves centuries-old stone temples and royal enclosures.",
                    highlights=["Virupaksha Temple", "Vittala Stone Chariot", "Matanga Hill"],
                    latitude=15.3350,
                    longitude=76.4600,
                    geom=func.ST_MakePoint(76.4600, 15.3350) if is_postgres else None,
                    nearby_attractions=["Tungabhadra Dam", "Anegundi Village"],
                    travel_notes="Monuments are spread across wide terrain; carry drinking water.",
                    is_featured=True,
                    is_family_friendly=True,
                    created_at=now,
                    updated_at=now,
                ),
            ]
            db.add_all(demo_dests)

        has_places = db.execute(select(NearbyPlace.id).limit(1)).scalar_one_or_none()
        if not has_places:
            now = utc_now()
            demo_places = [
                NearbyPlace(
                    place_id="np_delhi_india_gate",
                    name="India Gate & Kartavya Path",
                    category="TOURIST_ATTRACTIONS",
                    address="Kartavya Path, Central Secretariat",
                    city="New Delhi",
                    state="Delhi",
                    latitude=28.6129,
                    longitude=77.2295,
                    geom=func.ST_MakePoint(77.2295, 28.6129) if is_postgres else None,
                    linked_destination_id="dest_india_gate",
                    facility_note="Civic monument & promenade",
                    created_at=now,
                ),
                NearbyPlace(
                    place_id="np_delhi_food",
                    name="Connaught Place Heritage Bhojanalaya",
                    category="RESTAURANTS_FOOD",
                    address="Block B, Connaught Place",
                    city="New Delhi",
                    state="Delhi",
                    latitude=28.6315,
                    longitude=77.2167,
                    geom=func.ST_MakePoint(77.2167, 28.6315) if is_postgres else None,
                    facility_note="North & South Indian dining",
                    created_at=now,
                ),
                NearbyPlace(
                    place_id="np_agra_taj",
                    name="Taj Mahal East Gate",
                    category="TOURIST_ATTRACTIONS",
                    address="Dharmapuri, Forest Colony, Tajganj",
                    city="Agra",
                    state="Uttar Pradesh",
                    latitude=27.1751,
                    longitude=78.0421,
                    geom=func.ST_MakePoint(78.0421, 27.1751) if is_postgres else None,
                    linked_destination_id="dest_taj_mahal",
                    facility_note="Monument entry zone",
                    created_at=now,
                ),
            ]
            db.add_all(demo_places)

        has_emergencies = db.execute(select(EmergencyFacility.id).limit(1)).scalar_one_or_none()
        if not has_emergencies:
            now = utc_now()
            demo_facilities = [
                EmergencyFacility(
                    facility_id="em_hosp_delhi_aiims",
                    name="AIIMS Trauma & Emergency Block",
                    type="HOSPITALS",
                    address="Sri Aurobindo Marg, Ansari Nagar",
                    city="New Delhi",
                    state="Delhi",
                    latitude=28.5672,
                    longitude=77.2100,
                    geom=func.ST_MakePoint(77.2100, 28.5672) if is_postgres else None,
                    phone_number="011-26588500",
                    operating_hours_note="24/7 Emergency Casualty Desk",
                    created_at=now,
                ),
                EmergencyFacility(
                    facility_id="em_pol_delhi_parliament",
                    name="Parliament Street Police Station",
                    type="POLICE_STATIONS",
                    address="Sansad Marg, Central Delhi",
                    city="New Delhi",
                    state="Delhi",
                    latitude=28.6238,
                    longitude=77.2133,
                    geom=func.ST_MakePoint(77.2133, 28.6238) if is_postgres else None,
                    phone_number="112",
                    operating_hours_note="National emergency dispatch: 112",
                    created_at=now,
                ),
            ]
            db.add_all(demo_facilities)

        db.commit()
