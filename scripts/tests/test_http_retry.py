import requests

from sources import http as http_module


class _Response:
    def __init__(self, status=200, text="ok"):
        self.status_code = status
        self.text = text

    def raise_for_status(self):
        if self.status_code >= 400:
            response = self
            raise requests.HTTPError(f"HTTP {self.status_code}", response=response)


class _Session:
    def __init__(self, outcomes):
        self.outcomes = list(outcomes)
        self.calls = 0

    def get(self, url, **kwargs):
        self.calls += 1
        outcome = self.outcomes.pop(0) if self.outcomes else _Response()
        if isinstance(outcome, Exception):
            raise outcome
        return outcome


def test_retries_retryable_status_with_exponential_backoff(monkeypatch):
    sleeps = []
    monkeypatch.setattr(http_module.time, "sleep", sleeps.append)
    session = _Session([_Response(503), _Response(502), _Response(200, "listo")])
    response = http_module.get_with_retries(
        session, "https://example.test", attempts=3, backoff_seconds=0.5
    )
    assert response.text == "listo"
    assert session.calls == 3
    assert sleeps == [0.5, 1.0]


def test_retries_connection_errors_and_does_not_retry_404(monkeypatch):
    monkeypatch.setattr(http_module.time, "sleep", lambda _seconds: None)
    session = _Session([requests.ConnectionError("corte"), _Response(200, "ok")])
    assert http_module.get_with_retries(session, "https://example.test").text == "ok"
    assert session.calls == 2

    session_404 = _Session([_Response(404), _Response(200, "no debe usarse")])
    try:
        http_module.get_with_retries(session_404, "https://example.test")
    except requests.HTTPError as exc:
        assert exc.response.status_code == 404
    else:
        raise AssertionError("404 debe fallar sin reintentar")
    assert session_404.calls == 1
