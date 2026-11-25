def create_guest_token(client, inst_id: str) -> str:
    res = client.post("/api/v1/auth/guest-session", json={"installation_id": inst_id})
    return res.json()["guest_token"]

def test_hazard_submit_and_idempotency(client):
    token_a = create_guest_token(client, "inst_hazard_user_a")
    payload = {
        "client_report_id": "LOC-RPT-HAZ-101",
        "hazard_type": "pothole",
        "description": "Deep crater on outer lane",
        "latitude": 28.6139,
        "longitude": 77.2090,
        "location_name": "Connaught Place, New Delhi",
    }

    sub1 = client.post("/api/v1/hazards", json=payload, headers={"X-Guest-Token": token_a})
    assert sub1.status_code == 201
    data1 = sub1.json()
    rep_id = data1["report_id"]
    assert data1["status"] == "SYNCED"

    sub2 = client.post("/api/v1/hazards", json=payload, headers={"X-Guest-Token": token_a})
    assert sub2.status_code == 200
    assert sub2.json()["report_id"] == rep_id


def test_oversized_photo_base64_rejection(client):
    token_a = create_guest_token(client, "inst_hazard_user_photo")
    huge_photo_str = "A" * 2_000_000
    payload = {
        "client_report_id": "LOC-RPT-PHOTO-999",
        "hazard_type": "pothole",
        "description": "Pothole with oversized photo",
        "latitude": 28.6139,
        "longitude": 77.2090,
        "location_name": "Delhi",
        "photo_base64": huge_photo_str,
    }
    res = client.post("/api/v1/hazards", json=payload, headers={"X-Guest-Token": token_a})
    assert res.status_code == 422
    assert res.json()["error"]["code"] == "VALIDATION_ERROR"


def test_hazard_nearby_spatial_query_and_owner_resolution(client):
    token_a = create_guest_token(client, "inst_hazard_owner")
    token_b = create_guest_token(client, "inst_hazard_other")

    sub = client.post(
        "/api/v1/hazards",
        json={
            "client_report_id": "LOC-RPT-DELHI-001",
            "hazard_type": "pothole",
            "description": "Deep hole near CP radial 1",
            "latitude": 28.6139,
            "longitude": 77.2090,
            "location_name": "Connaught Place",
        },
        headers={"X-Guest-Token": token_a},
    )
    rep_id = sub.json()["report_id"]

    near_res = client.get("/api/v1/hazards/nearby?lat=28.6139&lon=77.2090&radius_km=5.0")
    assert near_res.status_code == 200
    assert len(near_res.json()["hazards"]) == 1

    patch_b = client.patch(
        f"/api/v1/hazards/{rep_id}/status",
        json={"status": "RESOLVED"},
        headers={"X-Guest-Token": token_b},
    )
    assert patch_b.status_code == 403
    assert patch_b.json()["error"]["code"] == "FORBIDDEN_ACCESS"

    patch_a = client.patch(
        f"/api/v1/hazards/{rep_id}/status",
        json={"status": "RESOLVED"},
        headers={"X-Guest-Token": token_a},
    )
    assert patch_a.status_code == 200
    assert patch_a.json()["status"] == "RESOLVED"

    near_res2 = client.get("/api/v1/hazards/nearby?lat=28.6139&lon=77.2090&radius_km=5.0")
    assert len(near_res2.json()["hazards"]) == 0


def test_batch_offline_hazard_sync(client):
    token_a = create_guest_token(client, "inst_batch_sync_user")
    batch_payload = {
        "reports": [
            {
                "client_report_id": "LOC-SYNC-001",
                "hazard_type": "waterlogging",
                "description": "Flooded road near flyover",
                "latitude": 28.5672,
                "longitude": 77.2100,
                "location_name": "AIIMS Flyover",
            },
            {
                "client_report_id": "LOC-SYNC-002",
                "hazard_type": "road_construction",
                "description": "Metro work barricades",
                "latitude": 28.6258,
                "longitude": 77.2070,
                "location_name": "Connaught Place",
            },
        ]
    }
    sync_res = client.post("/api/v1/hazards/sync", json=batch_payload, headers={"X-Guest-Token": token_a})
    assert sync_res.status_code == 200
    data = sync_res.json()
    assert data["synced_count"] == 2
    assert len(data["results"]) == 2
