#!/usr/bin/env python3
"""
Générateur officiel du manifeste OTA (`ota/version.json`) pour SNTF Algérie.

Calcule l'empreinte SHA-256 et la taille exacte de chaque fichier JSON dans `ota/data/`,
détecte les fichiers ajoutés/modifiés par rapport au manifeste précédent et génère
`ota/version.json` compatible avec l'application Android.

Exemples :
  python3 scripts/generate_ota_manifest.py \
      --version 1.0.1 \
      --base-url https://raw.githubusercontent.com/mon-compte/sntf-algerie/main/ota \
      --notes-fr "Mise à jour des horaires Alger - Tébessa" \
      --notes-ar "تحديث مواقيت قطار الجزائر - تبسة"

Signature ECDSA P-256 optionnelle (nécessite `cryptography`) :
  python3 scripts/generate_ota_manifest.py ... --private-key ota_private.pem
"""

from __future__ import annotations

import argparse
import base64
import datetime as dt
import hashlib
import json
import os
import pathlib
import sys
from typing import Dict, List, Optional

REQUIRED_FILES = [
    "data/metadata.json",
    "data/stations.json",
    "data/lines.json",
    "data/suggestions.json",
    "data/trains_east.json",
    "data/trains_west.json",
    "data/trains_long_distance.json",
]

MAX_FILE_BYTES = 5 * 1024 * 1024  # 5 MB


def sha256_file(path: pathlib.Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def canonical_payload(manifest: dict) -> bytes:
    files_sorted = sorted(manifest["files"], key=lambda e: e["path"])
    files_part = ",".join(
        f"{e['path']}:{e['sha256'].lower()}:{e['sizeBytes']}" for e in files_sorted
    )
    return "|".join(
        [
            str(manifest["schemaVersion"]),
            manifest["dataVersion"],
            str(manifest["minAppVersionCode"]),
            manifest["publishedAt"],
            files_part,
        ]
    ).encode("utf-8")


def sign_manifest(payload: bytes, private_key_pem: str) -> str:
    try:
        from cryptography.hazmat.primitives import hashes, serialization
        from cryptography.hazmat.primitives.asymmetric import ec
    except ImportError as exc:
        raise RuntimeError(
            "Le paquet Python 'cryptography' est requis pour --private-key "
            "(pip install cryptography)."
        ) from exc

    key = serialization.load_pem_private_key(private_key_pem.encode("utf-8"), password=None)
    signature = key.sign(payload, ec.ECDSA(hashes.SHA256()))
    return base64.b64encode(signature).decode("ascii")


def load_previous_hashes(manifest_path: pathlib.Path) -> Dict[str, str]:
    if not manifest_path.exists():
        return {}
    try:
        data = json.loads(manifest_path.read_text(encoding="utf-8"))
        return {entry["path"]: entry["sha256"].lower() for entry in data.get("files", [])}
    except Exception:
        return {}


def main() -> int:
    parser = argparse.ArgumentParser(description="Génère ota/version.json avec SHA-256")
    parser.add_argument("--ota-dir", default="ota", help="Dossier OTA (défaut: ota)")
    parser.add_argument("--version", required=False, help="Nouvelle version (ex: 1.0.1)")
    parser.add_argument("--base-url", required=False, help="URL HTTPS de base du dossier ota")
    parser.add_argument("--min-app-version-code", type=int, default=1)
    parser.add_argument("--notes-fr", default="")
    parser.add_argument("--notes-ar", default="")
    parser.add_argument("--private-key", help="Chemin vers clé privée ECDSA P-256 PEM (optionnel)")
    args = parser.parse_args()

    ota_dir = pathlib.Path(args.ota_dir).resolve()
    data_dir = ota_dir / "data"
    manifest_path = ota_dir / "version.json"

    if not data_dir.is_dir():
        print(f"Erreur: dossier introuvable: {data_dir}", file=sys.stderr)
        return 1

    existing_manifest = {}
    if manifest_path.exists():
        try:
            existing_manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
        except Exception:
            existing_manifest = {}

    version = args.version or existing_manifest.get("dataVersion", "1.0.0")
    base_url = (
        args.base_url
        or existing_manifest.get("baseUrl")
        or "https://raw.githubusercontent.com/<OWNER>/<REPO>/main/ota"
    ).rstrip("/")

    previous_hashes = load_previous_hashes(manifest_path)

    files: List[dict] = []
    changed: List[str] = []

    for json_file in sorted(data_dir.glob("*.json")):
        rel_path = f"data/{json_file.name}"
        size = json_file.stat().st_size
        if size <= 0 or size > MAX_FILE_BYTES:
            print(f"Erreur: taille invalide pour {rel_path}: {size} octets", file=sys.stderr)
            return 1
        # Validation syntaxique JSON
        try:
            json.loads(json_file.read_text(encoding="utf-8"))
        except json.JSONDecodeError as err:
            print(f"Erreur JSON dans {rel_path}: {err}", file=sys.stderr)
            return 1

        digest = sha256_file(json_file)
        files.append({"path": rel_path, "sha256": digest, "sizeBytes": size})
        if previous_hashes.get(rel_path) != digest:
            changed.append(rel_path)

    present_paths = {f["path"] for f in files}
    missing = [req for req in REQUIRED_FILES if req not in present_paths]
    if missing:
        print(f"Erreur: fichiers requis manquants: {', '.join(missing)}", file=sys.stderr)
        return 1

    published_at = dt.datetime.now(dt.timezone.utc).replace(microsecond=0).isoformat().replace("+00:00", "Z")

    manifest: dict = {
        "schemaVersion": 1,
        "dataVersion": version,
        "minAppVersionCode": args.min_app_version_code,
        "publishedAt": published_at,
        "baseUrl": base_url,
        "releaseNotesFr": args.notes_fr or existing_manifest.get("releaseNotesFr", "Horaires SNTF Algérie"),
        "releaseNotesAr": args.notes_ar or existing_manifest.get("releaseNotesAr", "مواقيت قطارات SNTF الجزائر"),
        "files": files,
    }

    private_key_pem: Optional[str] = None
    if args.private_key:
        private_key_pem = pathlib.Path(args.private_key).read_text(encoding="utf-8")
    elif os.environ.get("OTA_SIGNING_PRIVATE_KEY"):
        private_key_pem = os.environ["OTA_SIGNING_PRIVATE_KEY"]

    if private_key_pem:
        manifest["signature"] = sign_manifest(canonical_payload(manifest), private_key_pem)
        print("Signature ECDSA P-256 ajoutée au manifeste.")

    manifest_path.write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")

    print(f"Manifeste écrit : {manifest_path}")
    print(f"Version         : {version}")
    print(f"Fichiers totaux : {len(files)}")
    if changed:
        print(f"Modifiés/ajoutés ({len(changed)}) : {', '.join(changed)}")
    else:
        print("Aucun fichier modifié (empreintes SHA-256 inchangées).")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
