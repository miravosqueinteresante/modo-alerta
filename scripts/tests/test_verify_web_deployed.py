from verify_web_deployed import verify_manifest, verify_sw, verify_web_html

GOOD_HTML = (
    '<div id="app"></div>'
    '<meta http-equiv="Content-Security-Policy" content="default-src \'self\'">'
    '<script type="module" src="/modo-alerta/assets/a.js"></script>'
    '<link rel="manifest" href="/modo-alerta/manifest.webmanifest">'
)


def test_good_html_passes():
    assert verify_web_html(GOOD_HTML) == []


def test_csp_must_precede_scripts_and_styles():
    late_csp = (
        '<div id="app"></div>'
        '<script type="module" src="/modo-alerta/assets/a.js"></script>'
        '<link rel="stylesheet" href="/modo-alerta/assets/a.css">'
        '<link rel="manifest" href="/modo-alerta/manifest.webmanifest">'
        '<meta http-equiv="Content-Security-Policy" content="default-src \'self\'">'
    )
    errs = verify_web_html(late_csp)
    assert any("CSP" in e and "antes" in e for e in errs)


def test_missing_app_and_csp_fail():
    errs = verify_web_html("<html></html>")
    assert any("app" in e for e in errs)
    assert any("CSP" in e for e in errs)
    assert any("module" in e for e in errs)
    assert any("manifest" in e for e in errs)


def test_manifest_checks_name_start_url_and_icons():
    good = {
        "name": "Modo Alerta",
        "start_url": "/modo-alerta/",
        "icons": [
            {"src": "icons/icon-192.png"},
            {"src": "icons/icon-512.png"},
            {"src": "icons/maskable-512.png"},
        ],
    }
    assert verify_manifest(good) == []
    bad = verify_manifest({"name": "Otra", "start_url": "/", "icons": []})
    assert any("name" in e for e in bad)
    assert any("start_url" in e for e in bad)
    assert any("iconos" in e for e in bad)


def test_sw_checks_workbox_and_rejects_precached_snapshot():
    good = 'self.skipWaiting();e.clientsClaim();precacheAndRoute([{url:"index.html"}],{});'
    assert verify_sw(good) == []
    assert verify_sw("") != []
    assert any("snapshot" in e for e in verify_sw('precacheAndRoute([{url:"snapshot.json"}])'))
