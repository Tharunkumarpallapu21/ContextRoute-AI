import hashlib
import hmac
import secrets

def generate_guest_token() -> str:
    """Generates a cryptographically secure random guest token with 'gt_' prefix."""
    return f"gt_{secrets.token_urlsafe(32)}"

def generate_recovery_secret() -> str:
    """Generates a cryptographically secure recovery secret with 'sec_' prefix."""
    return f"sec_{secrets.token_urlsafe(24)}"

def hash_token(token: str) -> str:
    """Generates a deterministic SHA-256 hash of a guest token for database storage."""
    return hashlib.sha256(token.encode("utf-8")).hexdigest()

def verify_token_hash(token: str, stored_hash: str) -> bool:
    """Performs constant-time comparison of a guest token against a stored hash."""
    computed = hash_token(token)
    return hmac.compare_digest(computed.encode("utf-8"), stored_hash.encode("utf-8"))
