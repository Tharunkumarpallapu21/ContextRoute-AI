def create_guest_token(client, inst_id: str) -> str:
    res = client.post("/api/v1/auth/guest-session", json={"installation_id": inst_id})
    return res.json()["guest_token"]

def test_saved_places_crud_and_isolation(client):
    token_a = create_guest_token(client, "inst_saved_user_a")
    token_b = create_guest_token(client, "inst_saved_user_b")

    t1 = client.post(
        "/api/v1/saved-places/toggle",
        json={"destination_id": "dest_taj_mahal", "user_note": "Morning trip"},
        headers={"X-Guest-Token": token_a},
    )
    assert t1.status_code == 200
    assert t1.json()["is_saved"] is True

    list_a = client.get("/api/v1/saved-places", headers={"X-Guest-Token": token_a})
    assert list_a.status_code == 200
    assert "dest_taj_mahal" in list_a.json()["saved_destination_ids"]

    list_b = client.get("/api/v1/saved-places", headers={"X-Guest-Token": token_b})
    assert list_b.status_code == 200
    assert list_b.json()["total"] == 0

    patch_res = client.patch(
        "/api/v1/saved-places/dest_taj_mahal",
        json={"user_note": "Updated morning trip note"},
        headers={"X-Guest-Token": token_a},
    )
    assert patch_res.status_code == 200
    assert patch_res.json()["user_note"] == "Updated morning trip note"

    del_res = client.delete("/api/v1/saved-places/dest_taj_mahal", headers={"X-Guest-Token": token_a})
    assert del_res.status_code == 200
    assert del_res.json()["removed"] is True

    list_a2 = client.get("/api/v1/saved-places", headers={"X-Guest-Token": token_a})
    assert list_a2.json()["total"] == 0
