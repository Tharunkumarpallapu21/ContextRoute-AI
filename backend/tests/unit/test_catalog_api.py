def test_get_explore_categories(client):
    res = client.get("/api/v1/explore/categories")
    assert res.status_code == 200
    cats = res.json()["categories"]
    assert len(cats) == 12
    cat_ids = [c["id"] for c in cats]
    assert "tourist_places" in cat_ids
    assert "hill_stations" in cat_ids

def test_get_destinations_catalog_and_details(client):
    res = client.get("/api/v1/explore/destinations")
    assert res.status_code == 200
    data = res.json()
    assert data["total"] >= 3
    first_dest_id = data["destinations"][0]["destination_id"]

    det_res = client.get(f"/api/v1/explore/destinations/{first_dest_id}")
    assert det_res.status_code == 200
    assert det_res.json()["destination_id"] == first_dest_id

def test_get_nearby_places_and_emergency_facilities(client):
    nearby_res = client.get("/api/v1/nearby/places?lat=28.6139&lon=77.2295&radius_km=25.0")
    assert nearby_res.status_code == 200
    assert nearby_res.json()["total"] >= 1

    em_res = client.get("/api/v1/emergency/facilities")
    assert em_res.status_code == 200
    assert em_res.json()["total"] >= 1
