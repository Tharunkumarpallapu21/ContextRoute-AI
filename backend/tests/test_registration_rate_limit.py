import asyncio

from app.core.middleware import RegistrationRateLimitMiddleware


def test_device_token_recovery_uses_registration_rate_limit_bucket():
    reached = {"count": 0}

    async def downstream(scope, receive, send):
        reached["count"] += 1
        await send({"type": "http.response.start", "status": 204, "headers": []})
        await send({"type": "http.response.body", "body": b""})

    middleware = RegistrationRateLimitMiddleware(
        downstream,
        max_attempts=1,
        window_seconds=60,
        registration_path="/api/v1/devices",
    )

    async def invoke(path: str):
        scope = {
            "type": "http",
            "method": "POST",
            "path": path,
            "headers": [],
            "client": ("192.0.2.10", 12345),
        }
        messages = []

        async def receive():
            return {"type": "http.request", "body": b"", "more_body": False}

        async def send(message):
            messages.append(message)

        await middleware(scope, receive, send)
        return messages

    registration = asyncio.run(invoke("/api/v1/devices"))
    recovery = asyncio.run(invoke("/api/v1/devices/123e4567-e89b-12d3-a456-426614174000/token/recover"))
    assert registration[0]["status"] == 204
    assert recovery[0]["status"] == 429
    assert reached["count"] == 1
