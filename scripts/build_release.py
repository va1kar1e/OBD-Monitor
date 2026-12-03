#!/usr/bin/env python3
"""Build signed Play bundle and APK without putting upload-key secrets in Git."""

import json
import os
from pathlib import Path
import shutil
import subprocess
import sys


ROOT = Path(__file__).resolve().parents[1]
REQUIRED = (
    "OBD_UPLOAD_STORE_FILE",
    "OBD_UPLOAD_STORE_PASSWORD",
    "OBD_UPLOAD_KEY_ALIAS",
    "OBD_UPLOAD_KEY_PASSWORD",
)


def signing_environment() -> dict[str, str]:
    env = os.environ.copy()
    if all(env.get(name) for name in REQUIRED):
        return env

    if not shutil.which("op"):
        raise RuntimeError("Set the four OBD_UPLOAD_* environment variables or install the 1Password CLI")

    result = subprocess.run(
        ["op", "item", "get", "Google Play Console - Upload Certification", "--format=json"],
        check=True, capture_output=True, text=True,
    )
    fields = {field.get("label"): field.get("value") for field in json.loads(result.stdout).get("fields", [])}
    password = fields.get("password for google-play-upload.jks")
    alias = fields.get("Alias")
    if not password or not alias:
        raise RuntimeError("The 1Password item is missing the upload-key password or alias")

    default_keystore = ROOT.parent.parent / "google-play-upload.jks"
    env["OBD_UPLOAD_STORE_FILE"] = env.get("OBD_UPLOAD_STORE_FILE") or str(default_keystore)
    env["OBD_UPLOAD_STORE_PASSWORD"] = password
    env["OBD_UPLOAD_KEY_ALIAS"] = alias
    env["OBD_UPLOAD_KEY_PASSWORD"] = password
    return env


def main() -> int:
    try:
        env = signing_environment()
        keystore = Path(env["OBD_UPLOAD_STORE_FILE"])
        if not keystore.is_file():
            raise RuntimeError(f"Upload keystore not found: {keystore}")
        subprocess.run(
            ["keytool", "-list", "-keystore", str(keystore), "-storepass:env",
             "OBD_UPLOAD_STORE_PASSWORD", "-alias", env["OBD_UPLOAD_KEY_ALIAS"]],
            env=env, check=True, capture_output=True, text=True,
        )
        print("Upload key verified; building signed release AAB and APK.", flush=True)
        env.setdefault("ANDROID_HOME", str(Path.home() / "Library/Android/sdk"))
        subprocess.run(["./gradlew", "--offline", "bundleRelease", "assembleRelease"],
                       cwd=ROOT, env=env, check=True)
        print("Release artifacts are in app/build/outputs/.")
        return 0
    except (OSError, subprocess.CalledProcessError, ValueError, RuntimeError) as error:
        print(f"Release build failed: {error}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
