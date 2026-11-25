import collections
import logging
import time
from threading import Lock
from starlette.middleware.base import BaseHTTPMiddleware, RequestResponseEndpoint
from starlette.requests import Request
from starlette.responses import Response

from app.core.config import settings
from app.core.exceptions import RateLimitError

from app.core.exceptions import AppException, create_error_response

logger = logging.getLogger(__name__)

class SlidingWindowRateLimiter:
    def __init__(self, default_limit_per_minute: int = 100):
        self.default_limit_per_minute = default_limit_per_minute
        self.lock = Lock()
        self.windows: dict[str, collections.deque[float]] = {}
        self.last_cleanup = time.time()

    def _get_client_ip(self, request: Request) -> str:
        forwarded = request.headers.get("X-Forwarded-For")
        if forwarded:
            return forwarded.split(",")[0].strip()
        return request.client.host if request.client else "127.0.0.1"

    def _cleanup_stale_entries(self, now: float) -> None:
        if now - self.last_cleanup < 60:
            return
        self.last_cleanup = now
        stale_keys = []
        cutoff = now - 60.0
        for key, deque_obj in self.windows.items():
            while deque_obj and deque_obj[0] < cutoff:
                deque_obj.popleft()
            if not deque_obj:
                stale_keys.append(key)
        for key in stale_keys:
            del self.windows[key]

    def check_rate_limit(self, request: Request) -> None:
        path = request.url.path
        # Exempt health probes and openapi docs
        if path in ("/health", "/health/ready") or path.startswith("/api/v1/docs") or path.startswith("/api/v1/openapi.json"):
            return

        now = time.time()
        client_ip = self._get_client_ip(request)

        # Stricter limit for session creation and recovery
        if path in ("/api/v1/auth/guest-session", "/api/v1/auth/guest-session/recover"):
            limit = min(15, self.default_limit_per_minute)
            path_group = "auth_sensitive"
        else:
            limit = self.default_limit_per_minute
            path_group = "general"

        key = f"{client_ip}:{path_group}"
        window_duration = 60.0

        with self.lock:
            self._cleanup_stale_entries(now)

            if key not in self.windows:
                self.windows[key] = collections.deque()

            timestamps = self.windows[key]
            cutoff = now - window_duration

            while timestamps and timestamps[0] < cutoff:
                timestamps.popleft()

            if len(timestamps) >= limit:
                oldest = timestamps[0]
                retry_after = int(window_duration - (now - oldest)) + 1
                raise RateLimitError(retry_after_seconds=max(1, retry_after))

            timestamps.append(now)


rate_limiter = SlidingWindowRateLimiter(default_limit_per_minute=settings.RATE_LIMIT_PER_MINUTE)


class RateLimitMiddleware(BaseHTTPMiddleware):
    async def dispatch(self, request: Request, call_next: RequestResponseEndpoint) -> Response:
        try:
            rate_limiter.check_rate_limit(request)
        except AppException as exc:
            return create_error_response(
                status_code=exc.status_code,
                code=exc.code,
                message=exc.message,
                details=exc.details,
                headers=exc.headers
            )
        return await call_next(request)
