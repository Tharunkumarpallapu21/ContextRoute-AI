from datetime import timedelta
import pytest
from app.models.guest_session import GuestDeviceSession, GuestSessionToken
from app.models.utils import utc_now

def test_create_guest_session_and_security_hashing(client, test_db_session):
    payload = {
        "installation_id": "inst_12345678_test",
        "device_info": "Pixel 7 Pro",
        "app_version": "1.0.0",
    }
    response = client.post("/api/v1/auth/guest-session", json=payload)
    assert response.status_code == 201
    data = response.json()

    assert data["installation_id"] == payload["installation_id"]
    assert data["guest_token"].startswith("gt_")
    assert data["recovery_secret"].startswith("sec_")

    # Verify DB record: Plaintext tokens MUST NOT be stored in DB
    session_rec = test_db_session.query(GuestDeviceSession).filter_by(installation_id=payload["installation_id"]).first()
    assert session_rec is not None
    assert session_rec.recovery_secret_hash != data["recovery_secret"]
    assert len(session_rec.recovery_secret_hash) == 64  # SHA-256 hex string length

    token_rec = test_db_session.query(GuestSessionToken).filter_by(session_id=session_rec.id).first()
    assert token_rec is not None
    assert token_rec.token_hash != data["guest_token"]
    assert len(token_rec.token_hash) == 64  # SHA-256 hex string length


def test_validate_guest_session(client):
    create_res = client.post(
        "/api/v1/auth/guest-session",
        json={"installation_id": "inst_87654321_test"},
    )
    assert create_res.status_code == 201
    guest_token = create_res.json()["guest_token"]

    val_res = client.post(
        "/api/v1/auth/guest-session/validate",
        headers={"X-Guest-Token": guest_token},
    )
    assert val_res.status_code == 200
    val_data = val_res.json()
    assert val_data["valid"] is True
    assert val_data["guest_token"] == guest_token

    no_hdr_res = client.post("/api/v1/auth/guest-session/validate")
    assert no_hdr_res.status_code == 401
    assert no_hdr_res.json()["error"]["code"] == "INVALID_GUEST_TOKEN"

    bad_hdr_res = client.post(
        "/api/v1/auth/guest-session/validate",
        headers={"X-Guest-Token": "gt_invalid_bogus_token_12345"},
    )
    assert bad_hdr_res.status_code == 401
    assert bad_hdr_res.json()["error"]["code"] == "INVALID_GUEST_TOKEN"


def test_rotate_guest_session(client):
    create_res = client.post(
        "/api/v1/auth/guest-session",
        json={"installation_id": "inst_rotate_test_123"},
    )
    assert create_res.status_code == 201
    old_token = create_res.json()["guest_token"]

    rotate_res = client.post(
        "/api/v1/auth/guest-session/rotate",
        headers={"X-Guest-Token": old_token},
    )
    assert rotate_res.status_code == 200
    new_token = rotate_res.json()["guest_token"]
    assert new_token != old_token

    val_res = client.post(
        "/api/v1/auth/guest-session/validate",
        headers={"X-Guest-Token": new_token},
    )
    assert val_res.status_code == 200

    old_val_res = client.post(
        "/api/v1/auth/guest-session/validate",
        headers={"X-Guest-Token": old_token},
    )
    assert old_val_res.status_code == 401


def test_recover_guest_session(client):
    inst_id = "inst_recover_test_456"
    create_res = client.post(
        "/api/v1/auth/guest-session",
        json={"installation_id": inst_id},
    )
    assert create_res.status_code == 201
    init_data = create_res.json()
    old_token = init_data["guest_token"]
    secret = init_data["recovery_secret"]

    rec_res = client.post(
        "/api/v1/auth/guest-session/recover",
        json={"installation_id": inst_id, "recovery_secret": secret},
    )
    assert rec_res.status_code == 200
    rec_data = rec_res.json()
    assert rec_data["status"] == "recovered"
    recovered_token = rec_data["guest_token"]
    assert recovered_token != old_token

    val_res = client.post(
        "/api/v1/auth/guest-session/validate",
        headers={"X-Guest-Token": recovered_token},
    )
    assert val_res.status_code == 200

    old_val_res = client.post(
        "/api/v1/auth/guest-session/validate",
        headers={"X-Guest-Token": old_token},
    )
    assert old_val_res.status_code == 401

    bad_rec_res = client.post(
        "/api/v1/auth/guest-session/recover",
        json={"installation_id": inst_id, "recovery_secret": "sec_wrong_secret_12345"},
    )
    assert bad_rec_res.status_code == 401


def test_revoke_guest_session(client):
    inst_id = "inst_revoke_test_789"
    create_res = client.post(
        "/api/v1/auth/guest-session",
        json={"installation_id": inst_id},
    )
    assert create_res.status_code == 201
    init_data = create_res.json()
    token = init_data["guest_token"]
    secret = init_data["recovery_secret"]

    revoke_res = client.delete(
        "/api/v1/auth/guest-session",
        headers={"X-Guest-Token": token},
    )
    assert revoke_res.status_code == 200
    assert revoke_res.json()["status"] == "revoked"

    val_res = client.post(
        "/api/v1/auth/guest-session/validate",
        headers={"X-Guest-Token": token},
    )
    assert val_res.status_code == 401

    rot_res = client.post(
        "/api/v1/auth/guest-session/rotate",
        headers={"X-Guest-Token": token},
    )
    assert rot_res.status_code == 401

    rec_res = client.post(
        "/api/v1/auth/guest-session/recover",
        json={"installation_id": inst_id, "recovery_secret": secret},
    )
    assert rec_res.status_code == 401


def test_expired_session_rejection(client, test_db_session):
    inst_id = "inst_expired_test_000"
    create_res = client.post(
        "/api/v1/auth/guest-session",
        json={"installation_id": inst_id},
    )
    assert create_res.status_code == 201
    token = create_res.json()["guest_token"]

    session_rec = test_db_session.query(GuestDeviceSession).filter_by(installation_id=inst_id).first()
    past_time = utc_now() - timedelta(days=1)
    session_rec.expires_at = past_time
    for t in session_rec.tokens:
        t.expires_at = past_time
    test_db_session.commit()

    val_res = client.post(
        "/api/v1/auth/guest-session/validate",
        headers={"X-Guest-Token": token},
    )
    assert val_res.status_code == 401


def test_rate_limiting_middleware(client):
    from app.middleware.rate_limit import rate_limiter

    orig_limit = rate_limiter.default_limit_per_minute
    rate_limiter.default_limit_per_minute = 3
    try:
        ip_headers = {"X-Forwarded-For": "198.51.100.55"}

        for _ in range(3):
            r = client.get("/health", headers=ip_headers)
            assert r.status_code == 200

        r1 = client.get("/api/v1/non-existent", headers=ip_headers)
        r2 = client.get("/api/v1/non-existent", headers=ip_headers)
        r3 = client.get("/api/v1/non-existent", headers=ip_headers)
        assert r1.status_code == 404
        assert r2.status_code == 404
        assert r3.status_code == 404

        r4 = client.get("/api/v1/non-existent", headers=ip_headers)
        assert r4.status_code == 429
        assert r4.json()["error"]["code"] == "RATE_LIMIT_EXCEEDED"
        assert "Retry-After" in r4.headers

        r_health = client.get("/health", headers=ip_headers)
        assert r_health.status_code == 200
    finally:
        rate_limiter.default_limit_per_minute = orig_limit
        rate_limiter.windows.clear()
