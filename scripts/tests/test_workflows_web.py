from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


def _workflow(name: str) -> str:
    return (ROOT / ".github" / "workflows" / name).read_text(encoding="utf-8")


def test_snapshot_workflow_is_independent_of_node():
    yml = _workflow("snapshot.yml")
    assert "setup-node" not in yml
    assert "npm " not in yml
    assert "npm ci" not in yml
    assert "web/dist" in yml
    assert "verify_web_deployed.py" in yml
    assert "web/dist/**" in yml
    assert "cp -R web/dist/. build/pages/" in yml


def test_snapshot_workflow_runs_every_15_minutes_staggered():
    yml = _workflow("snapshot.yml")
    assert "cron: '7,22,37,52 * * * *'" in yml
    assert "cron: '17 * * * *'" not in yml


def test_snapshot_workflow_refreshes_shelters_and_alerts_on_failure():
    yml = _workflow("snapshot.yml")
    assert "python scripts/curate_shelters.py --out scripts/data/shelters.json" in yml
    assert "continue-on-error: true" in yml
    assert "issues: write" in yml
    assert "gh issue create" in yml
    assert "gh issue edit" in yml
    assert "if: failure()" in yml


def test_healthcheck_workflow_monitors_published_snapshot():
    yml = _workflow("healthcheck.yml")
    assert "check_published_health.py" in yml
    assert "schedule:" in yml
    assert "issues: write" in yml
    assert "gh issue create" in yml


def test_ci_verifies_committed_dist_and_browsers():
    yml = _workflow("ci.yml")
    assert "setup-node@v7" in yml
    assert "node-version: '24'" in yml
    assert "npm run test:e2e" in yml
    assert "git diff --exit-code -- web/dist" in yml


def test_rollback_keeps_current_web():
    yml = _workflow("rollback.yml")
    assert "web/dist" in yml
    assert "build/rollback/pages" in yml
    assert "verify_web_deployed.py" in yml
    assert "path: build/rollback/pages" in yml
