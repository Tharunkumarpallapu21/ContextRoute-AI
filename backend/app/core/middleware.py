import json
import time
from collections import defaultdict
from typing import Any


class RegistrationRateLimitMiddleware:
    def __init__(
        self,
        app: Any,
        max_attempts: int = 10,
        window_seconds: float = 60.0,
        registration_path: str = "/api/v1/devices",
    ) -> None:
        self.app = app
        self.max_attempts = max_attempts
        self.window_seconds = window_seconds
        self.registration_path = registration_path
        self.attempts: dict[str, list[float]] = defaultdict(list)

    async def __call__(self, scope: dict[str, Any], receive: Any, send: Any) -> None:
        if scope["type"] != "http":
            await self.app(scope, receive, send)
            return

        path = str(scope.get("path") or "")
        method = str(scope.get("method") or "").upper()
        is_registration = path == self.registration_path
        is_token_recovery = (
            path.startswith(f"{self.registration_path}/")
            and path.endswith("/token/recover")
        )
        if method != "POST" or not (is_registration or is_token_recovery):
            await self.app(scope, receive, send)
            return

        headers = {key.decode("latin-1").lower(): value.decode("latin-1") for key, value in scope.get("headers", [])}
        forwarded = headers.get("x-forwarded-for")
        client_ip = (
            forwarded.split(",", 1)[0].strip()
            if forwarded
            else str((scope.get("client") or ("unknown",))[0])
        )
        now = time.monotonic()
        cutoff = now - self.window_seconds
        recent = [timestamp for timestamp in self.attempts[client_ip] if timestamp > cutoff]
        if len(recent) >= self.max_attempts:
            await self._reject(send)
            return
        recent.append(now)
        self.attempts[client_ip] = recent
        await self.app(scope, receive, send)

    async def _reject(self, send: Any) -> None:
        content = json.dumps(
            {
                "error": {
                    "code": "registration_rate_limited",
                    "message": "Too many device registration or token recovery attempts. Try again later.",
                }
            }
        ).encode("utf-8")
        await send(
            {
                "type": "http.response.start",
                "status": 429,
                "headers": [
                    (b"content-type", b"application/json"),
                    (b"retry-after", str(int(self.window_seconds)).encode("ascii")),
                    (b"content-length", str(len(content)).encode("ascii")),
                ],
            }
        )
        await send({"type": "http.response.body", "body": content})


class RequestSizeLimitMiddleware:
    def __init__(self, app: Any, max_bytes: int = 1_048_576) -> None:
        self.app = app
        self.max_bytes = max_bytes

    async def __call__(self, scope: dict[str, Any], receive: Any, send: Any) -> None:
        if scope["type"] != "http":
            await self.app(scope, receive, send)
            return

        headers = dict(scope.get("headers", []))
        content_length = headers.get(b"content-length")
        if content_length is not None:
            try:
                if int(content_length) > self.max_bytes:
                    await self._reject(send)
                    return
            except ValueError:
                await self._reject(send)
                return

        body = bytearray()
        while True:
            message = await receive()
            if message["type"] == "http.disconnect":
                return
            body.extend(message.get("body", b""))
            if len(body) > self.max_bytes:
                await self._reject(send)
                return
            if not message.get("more_body", False):
                break

        delivered = False

        async def replay_receive() -> dict[str, Any]:
            nonlocal delivered
            if delivered:
                return {"type": "http.request", "body": b"", "more_body": False}
            delivered = True
            return {"type": "http.request", "body": bytes(body), "more_body": False}

        await self.app(scope, replay_receive, send)

    async def _reject(self, send: Any) -> None:
        content = json.dumps(
            {
                "error": {
                    "code": "request_too_large",
                    "message": f"Request body must not exceed {self.max_bytes} bytes.",
                }
            }
        ).encode("utf-8")
        await send(
            {
                "type": "http.response.start",
                "status": 413,
                "headers": [
                    (b"content-type", b"application/json"),
                    (b"content-length", str(len(content)).encode("ascii")),
                ],
            }
        )
        await send({"type": "http.response.body", "body": content})
