def create_guest_token(client, inst_id: str) -> str:
    res = client.post("/api/v1/auth/guest-session", json={"installation_id": inst_id})
    return res.json()["guest_token"]

def test_get_and_update_travel_preferences_with_session_isolation(client):
    token_a = create_guest_token(client, "inst_pref_user_a")
    token_b = create_guest_token(client, "inst_pref_user_b")

    payload_a = {
        "selected_purpose": "family_trip",
        "travelling_with": ["family", "children"],
        "assistance_requirements": ["child_assistance"],
        "selected_vehicle": "car",
        "route_preferences": ["avoid_tolls", "better_road_quality"],
    }
    res_a = client.put("/api/v1/preferences", json=payload_a, headers={"X-Guest-Token": token_a})
    assert res_a.status_code == 200

    get_a = client.get("/api/v1/preferences", headers={"X-Guest-Token": token_a})
    assert get_a.status_code == 200
    data_a = get_a.json()
    assert data_a["selected_purpose"] == "family_trip"
    assert "children" in data_a["travelling_with"]

    get_b = client.get("/api/v1/preferences", headers={"X-Guest-Token": token_b})
    assert get_b.status_code == 200
    data_b = get_b.json()
    assert data_b["selected_purpose"] is None
    assert data_b["travelling_with"] == []
