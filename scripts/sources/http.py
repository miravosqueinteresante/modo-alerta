from __future__ import annotations

import time

import requests

RETRYABLE_STATUS = frozenset({429, 500, 502, 503, 504})
DEFAULT_ATTEMPTS = 3


def get_with_retries(
    session: requests.Session,
    url: str,
    *,
    attempts: int = DEFAULT_ATTEMPTS,
    backoff_seconds: float = 0.5,
    timeout: float | tuple[float, float] = 15.0,
    headers: dict | None = None,
    params: dict | None = None,
):
    """GET con reintentos y backoff exponencial para fallas transitorias."""
    attempts = max(1, int(attempts))
    kwargs: dict = {"timeout": timeout}
    if headers is not None:
        kwargs["headers"] = headers
    if params is not None:
        kwargs["params"] = params
    for attempt in range(1, attempts + 1):
        try:
            response = session.get(url, **kwargs)
            status = getattr(response, "status_code", None)
            if status in RETRYABLE_STATUS:
                raise requests.HTTPError(f"HTTP {status}", response=response)
            response.raise_for_status()
            return response
        except requests.RequestException as exc:
            status = (
                exc.response.status_code
                if isinstance(exc, requests.HTTPError) and exc.response is not None
                else None
            )
            retryable = status is None or status in RETRYABLE_STATUS
            if not retryable or attempt >= attempts:
                raise
            time.sleep(backoff_seconds * (2 ** (attempt - 1)))
    raise RuntimeError("inalcanzable")
