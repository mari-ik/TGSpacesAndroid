#!/usr/bin/env python3
"""Export the pinned web demonstration without a server, database, or network."""

import argparse
import json
import subprocess
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
IMAGE = "mcr.microsoft.com/playwright:v1.57.0-noble"
PLAYWRIGHT_VERSION = "1.57.0"


def capture(*command: str, cwd: Path | None = None) -> str:
    return subprocess.check_output(command, cwd=cwd, text=True).strip()


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("web_repo", type=Path, help="Path to the read-only Telegram-Prototype repository")
    args = parser.parse_args()
    source = args.web_repo.resolve(strict=True)
    lock = json.loads((ROOT / "upstream.lock.json").read_text())
    expected_commit = lock["reference_web_commit"]
    commit = capture("git", "rev-parse", "HEAD", cwd=source)
    if not commit.startswith(expected_commit):
        parser.error("The web repository does not match reference_web_commit in upstream.lock.json")
    subprocess.run(
        ["git", "diff", "--quiet", "HEAD", "--", "web", "server.py", "static_files.py", "tests/package.json"],
        cwd=source,
        check=True,
    )
    package = json.loads((source / "tests/package.json").read_text())
    if package["devDependencies"]["@playwright/test"] != PLAYWRIGHT_VERSION:
        parser.error("The pinned Playwright package and container must have the same version")
    required = [source / name for name in ["web", "server.py", "static_files.py", "tests/node_modules/@playwright/test"]]
    if not all(path.exists() for path in required):
        parser.error("The web sources or their already installed Playwright dependencies are missing")

    image_id = capture("docker", "image", "inspect", IMAGE, "--format", "{{.Id}}")
    output = ROOT / ".work/reference"
    output.mkdir(parents=True, exist_ok=True)
    mounts = [
        (source / "web", "/reference/web", "ro"),
        (source / "server.py", "/reference/server.py", "ro"),
        (source / "static_files.py", "/reference/static_files.py", "ro"),
        (source / "tests/node_modules", "/reference/tests/node_modules", "ro"),
        (ROOT / "scripts/export-web-reference.cjs", "/export.cjs", "ro"),
        (output, "/output", "rw"),
    ]
    command = [
        "docker", "run", "--rm", "--pull", "never", "--network", "none", "--read-only",
        "--tmpfs", "/tmp:rw,size=512m", "--shm-size=1g", "--memory=1g", "--cpus=1",
        "-e", "REFERENCE_COMMIT=" + commit,
        "-e", "REFERENCE_IMAGE=" + IMAGE,
        "-e", "REFERENCE_IMAGE_ID=" + image_id,
    ]
    for host, target, mode in mounts:
        command.extend(["--mount", f"type=bind,src={host},dst={target},{'readonly' if mode == 'ro' else 'readonly=false'}"])
    command.extend(["-w", "/reference", image_id, "node", "/export.cjs"])
    subprocess.run(command, check=True)
    print("Полные снимки RU/EN и manifest сохранены в " + str(output))


if __name__ == "__main__":
    main()
