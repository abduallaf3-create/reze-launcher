"""Build Reze's catalog (version list + mod bundles) from meta/catalog.json.

Looks every mod up on Modrinth, picks the newest release for each Minecraft
version, pulls in required dependencies, and writes:

    meta/reze/versions/metadata.json   versions shown in the launcher
    meta/reze/versions/arts.json       version art (none)
    meta/reze/bundles/stable/*.mrpack  one bundle per category and version
    meta/reze/bundles/stable/metadata.json

Run from the repository root:  python3 meta/build_catalog.py
Only the Python standard library is needed.
"""

import hashlib
import io
import json
import sys
import time
import urllib.parse
import urllib.request
import zipfile
from pathlib import Path

API = "https://api.modrinth.com/v2"
USER_AGENT = "abduallaf3-create/reze-launcher catalog builder (github.com/abduallaf3-create/reze-launcher)"
ROOT = Path(__file__).resolve().parent
OUT = ROOT / "reze"
CHANNEL = "stable"
# Fixed timestamp keeps the .mrpack bytes (and so their sha1) stable between runs
ZIP_TIME = (2026, 1, 1, 0, 0, 0)


def get(path, params=None):
    url = API + path
    if params:
        url += "?" + urllib.parse.urlencode(params)
    for attempt in range(5):
        req = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
        try:
            with urllib.request.urlopen(req, timeout=30) as resp:
                return json.load(resp)
        except urllib.error.HTTPError as err:
            if err.code == 404:
                return None
            if err.code == 429 or err.code >= 500:
                time.sleep(2 + attempt * 3)
                continue
            raise
    raise RuntimeError(f"gave up on {url}")


_versions_cache = {}


def best_version(project, mc_version, loader):
    """Newest release (else newest any) of `project` for this game version and loader."""
    key = (project, mc_version, loader)
    if key not in _versions_cache:
        found = get(
            f"/project/{project}/version",
            {"loaders": json.dumps([loader]), "game_versions": json.dumps([mc_version])},
        ) or []
        releases = [v for v in found if v.get("version_type") == "release"]
        _versions_cache[key] = (releases or found or [None])[0]
    return _versions_cache[key]


_project_cache = {}


def project_info(project):
    if project not in _project_cache:
        _project_cache[project] = get(f"/project/{project}") or {}
    return _project_cache[project]


def primary_file(version):
    files = version.get("files") or []
    for f in files:
        if f.get("primary"):
            return f
    return files[0] if files else None


def resolve(slugs, mc_version, loader, hidden=()):
    """Version entries for `slugs` plus their required dependencies, deduplicated by project."""
    chosen = {}
    missing = []
    queue = [(slug, True) for slug in slugs] + [(slug, False) for slug in hidden]
    while queue:
        project, requested = queue.pop(0)
        info = project_info(project)
        project_id = info.get("id", project)
        if project_id in chosen:
            continue
        version = best_version(project_id, mc_version, loader)
        if version is None:
            if requested:
                missing.append(project)
            continue
        chosen[project_id] = (version, requested)
        for dep in version.get("dependencies") or []:
            if dep.get("dependency_type") == "required" and dep.get("project_id"):
                queue.append((dep["project_id"], False))
    return chosen, missing


RAW_BASE = "https://raw.githubusercontent.com/abduallaf3-create/reze-launcher/main/meta/"


def local_files(bundle, mc_version):
    """Mod jars kept in this repository (like Reze Client) for this game version."""
    out = []
    for entry in bundle.get("local", []):
        if mc_version not in entry.get("versions", []):
            continue
        rel = entry["path"].replace("{mc}", mc_version)
        path = ROOT / rel
        if not path.exists():
            print(f"  missing local file {rel}, skipped")
            continue
        data = path.read_bytes()
        out.append({
            "path": f"mods/{path.name}",
            "hashes": {"sha1": hashlib.sha1(data).hexdigest(), "sha512": hashlib.sha512(data).hexdigest()},
            "downloads": [RAW_BASE + rel],
            "fileSize": len(data),
            "env": {"client": "required", "server": "unsupported"},
            "enabled": True,
            "hidden": False,
            "id": entry.get("id", path.stem.split("-1.")[0]),
            "overrides": {"name": entry.get("name"), "description": entry.get("description"), "authors": ["Reze"]},
        })
    return out


def build_mrpack(bundle, mc_version, loader, loader_version, chosen, extra_files=()):
    files = list(extra_files)
    for project_id, (version, requested) in sorted(chosen.items()):
        f = primary_file(version)
        if f is None:
            continue
        files.append({
            "path": f"mods/{f['filename']}",
            "hashes": {"sha1": f["hashes"]["sha1"], "sha512": f["hashes"].get("sha512", "")},
            "downloads": [f["url"]],
            "fileSize": f["size"],
            "env": {"client": "required", "server": "unsupported"},
            "enabled": True,
            # Libraries pulled in only as dependencies stay out of the bundle's mod list
            "hidden": not requested,
        })
    category = bundle["category"]
    index = {
        "formatVersion": 1,
        "game": "minecraft",
        "versionId": f"{bundle['id']}-{mc_version}-{loader}-{hashlib.sha1(json.dumps(files, sort_keys=True).encode()).hexdigest()[:10]}",
        "name": f"Reze {mc_version} {loader.capitalize()} [{category}]",
        "summary": f"{category} mods for Minecraft {mc_version}",
        "category": category,
        "enabled": bundle.get("enabled", True),
        "dependencies": {"minecraft": mc_version, f"{loader}-loader": loader_version},
        "files": files,
    }
    buf = io.BytesIO()
    with zipfile.ZipFile(buf, "w", zipfile.ZIP_DEFLATED) as zf:
        info = zipfile.ZipInfo("modrinth.index.json", ZIP_TIME)
        info.compress_type = zipfile.ZIP_DEFLATED
        zf.writestr(info, json.dumps(index, indent=2, sort_keys=True))
    return buf.getvalue(), len(files)


def latest_loader_version(loader):
    if loader != "fabric":
        raise SystemExit(f"loader {loader} not supported by this script yet")
    req = urllib.request.Request(
        "https://meta.fabricmc.net/v2/versions/loader", headers={"User-Agent": USER_AGENT}
    )
    with urllib.request.urlopen(req, timeout=30) as resp:
        loaders = json.load(resp)
    stable = [l["version"] for l in loaders if l.get("stable")]
    return (stable or [loaders[0]["version"]])[0]


def split_version(mc_version):
    parts = [int(p) for p in mc_version.split(".")]
    if parts[0] == 1:  # 1.21.1 -> major 21, minor 1
        parts = parts[1:]
    major, minor = parts[0], (parts[1] if len(parts) > 1 else 0)
    patch = parts[2] if len(parts) > 2 else None
    return major, minor, patch


def main():
    config = json.loads((ROOT / "catalog.json").read_text(encoding="utf-8"))
    loader = config.get("loader", "fabric")
    loader_version = latest_loader_version(loader)
    print(f"{loader} loader {loader_version}")

    bundle_dir = OUT / "bundles" / CHANNEL
    bundle_dir.mkdir(parents=True, exist_ok=True)
    for old in bundle_dir.glob("*.mrpack"):
        old.unlink()

    bundle_index = {}
    clusters = {}
    report = []
    for entry in config["versions"]:
        mc_version = entry["id"]
        packs = []
        for bundle in config["bundles"]:
            local = local_files(bundle, mc_version)
            chosen, missing = resolve(bundle["mods"], mc_version, loader, bundle.get("hidden_mods", ()))
            if missing:
                report.append(f"  {mc_version} {bundle['id']}: not on Modrinth for this version: {', '.join(missing)}")
            if not local and not any(requested for _, requested in chosen.values()):
                continue
            data, count = build_mrpack(bundle, mc_version, loader, loader_version, chosen, local)
            name = f"{bundle['id']}-{mc_version}-{loader}.mrpack"
            (bundle_dir / name).write_bytes(data)
            packs.append({"path": f"/reze/bundles/{CHANNEL}/{name}", "sha1": hashlib.sha1(data).hexdigest()})
            print(f"{mc_version} {bundle['id']}: {count} files")
        if not packs:
            report.append(f"  {mc_version}: no bundles, version left out")
            continue
        bundle_index[mc_version] = {loader: packs}

        major, minor, patch = split_version(mc_version)
        cluster = clusters.setdefault(major, {
            "major_version": major,
            "name": config.get("majors", {}).get(str(major), {}).get("name"),
            "long_description": config.get("majors", {}).get(str(major), {}).get("description"),
            "tags": [],
            "entries": [],
        })
        item = {"minor_version": minor, "loader": loader, "name": entry.get("name"), "tags": entry.get("tags", [])}
        if patch is not None:
            item["patch_version"] = patch
        cluster["entries"].append(item)

    (bundle_dir / "metadata.json").write_text(json.dumps({"versions": bundle_index}, indent=4) + "\n", encoding="utf-8")
    versions_dir = OUT / "versions"
    versions_dir.mkdir(parents=True, exist_ok=True)
    (versions_dir / "metadata.json").write_text(
        json.dumps({"clusters": [clusters[k] for k in sorted(clusters)], "migrations": []}, indent=4) + "\n",
        encoding="utf-8",
    )
    (versions_dir / "arts.json").write_text("{}\n", encoding="utf-8")

    if report:
        print("Notes:")
        print("\n".join(report))


if __name__ == "__main__":
    sys.exit(main())
