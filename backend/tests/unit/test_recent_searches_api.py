def create_guest_token(client, inst_id: str) -> str:
    res = client.post("/api/v1/auth/guest-session", json={"installation_id": inst_id})
    return res.json()["guest_token"]

def test_recent_searches_flow_and_isolation(client):
    token_a = create_guest_token(client, "inst_search_user_a")
    token_b = create_guest_token(client, "inst_search_user_b")

    payload = {
        "kind": "ROUTE_PAIR",
        "primary_label": "Taj Mahal, Agra",
        "secondary_label": "Uttar Pradesh",
        "latitude": 27.1751,
        "longitude": 78.0421,
        "start_label": "Connaught Place, New Delhi",
        "start_lat": 28.6315,
        "start_lon": 77.2167,
        "destination_id": "dest_taj_mahal",
    }
    rec_res = client.post("/api/v1/recent-searches", json=payload, headers={"X-Guest-Token": token_a})
    assert rec_res.status_code == 201

    get_a = client.get("/api/v1/recent-searches", headers={"X-Guest-Token": token_a})
    assert get_a.status_code == 200
    data_a = get_a.json()
    assert data_a["total"] == 1
    assert data_a["entries"][0]["primary_label"] == "Taj Mahal, Agra"

    get_b = client.get("/api/v1/recent-searches", headers={"X-Guest-Token": token_b})
    assert get_b.status_code == 200
    assert get_b.json()["total"] == 0

    clr_res = client.delete("/api/v1/recent-searches", headers={"X-Guest-Token": token_a})
    assert clr_res.status_code == 200
    assert clr_res.json()["status"] == "cleared"

    get_a2 = client.get("/api/v1/recent-searches", headers={"X-Guest-Token": token_a})
    assert get_a2.json()["total"] == 0
