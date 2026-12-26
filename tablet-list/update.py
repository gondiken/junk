#!/usr/bin/env python3
"""Rebuild repo/, the list that F-Droid reads, from the newest APK of each game.

Usage: update.py [folder with one subfolder of APKs per game] [private folder with the list's signing key]
See README.md.
"""
import io
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import zipfile
from pathlib import Path

from PIL import Image

HERE = Path(__file__).resolve().parent
APKS = Path(sys.argv[1] if len(sys.argv) > 1 else "/mnt/project-files/")
PRIVATE = Path(sys.argv[2] if len(sys.argv) > 2 else "/mnt/project-files/tablet-list/")
BRANCH = "claude/project-thread-h4tpdg"
URL = f"https://raw.githubusercontent.com/gondiken/junk/{BRANCH}/tablet-list/repo"


def run(*cmd, **kw):
    return subprocess.run(cmd, check=True, text=True, stdout=subprocess.PIPE, **kw).stdout


def badge(apk):
    out = run("aapt", "dump", "badging", str(apk))
    app, code, name = re.search(r"name='(.*?)' versionCode='(\d+)' versionName='(.*?)'", out).groups()
    return {"apk": apk, "id": app, "code": int(code), "version": name,
            "label": re.search(r"^application-label:'(.*)'", out, re.M).group(1)}


def signer(apk):
    out = run("apksigner", "verify", "--print-certs", str(apk), stderr=subprocess.DEVNULL)
    return re.search(r"SHA-256 digest: (\w+)", out).group(1)


def icon(apk):
    """The launcher icon as one flat picture, since F-Droid can't show layered ones."""
    with zipfile.ZipFile(apk) as z:
        def best(name):
            found = [n for n in z.namelist() if re.fullmatch(rf"res/[^/]+/{name}\.png", n)]
            pictures = [Image.open(io.BytesIO(z.read(n))).convert("RGBA") for n in found]
            return max(pictures, key=lambda p: p.width, default=None)
        flat, back, front = best("icon"), best("icon_back"), best("icon_front")
    if flat is None:
        flat = Image.alpha_composite(back, front.resize(back.size))
        edge = flat.width // 6  # launchers show the middle two thirds
        flat = flat.crop((edge, edge, flat.width - edge, flat.height - edge))
    return flat.resize((512, 512), Image.LANCZOS)


def main():
    summaries = json.loads((HERE / "games.json").read_text())
    newest = {}
    for apk in sorted(APKS.glob("*/*.apk")):
        b = badge(apk)
        if b["id"] not in newest or b["code"] > newest[b["id"]]["code"]:
            newest[b["id"]] = b
    if missing := summaries.keys() - newest.keys():
        sys.exit(f"No APK for {sorted(missing)}")
    for app in newest.keys() - summaries.keys():  # only games in games.json are made public
        print(f"Left out, not in games.json: {newest.pop(app)['label']}")

    old = {}
    if (HERE / "repo/index-v2.json").exists():
        for app, p in json.loads((HERE / "repo/index-v2.json").read_text())["packages"].items():
            v = max(p["versions"].values(), key=lambda v: v["manifest"]["versionCode"])
            old[app] = v["manifest"]["versionCode"], v["manifest"]["signer"]["sha256"][0]
    for app, g in newest.items():
        if app in old:
            if g["code"] < old[app][0]:
                sys.exit(f"{g['label']}: version code went down, tablets would refuse it")
            if signer(g["apk"]) != old[app][1]:
                sys.exit(f"{g['label']}: signed with another key, tablets would refuse it")

    # config.yml and the key stay in a temporary folder; only repo/ is copied out.
    with tempfile.TemporaryDirectory() as tmp:
        work = Path(tmp)
        (work / "repo").mkdir()
        (work / "metadata").mkdir()
        shutil.copy(PRIVATE / "list-signing.keystore", work / "list.keystore")
        config = json.loads((PRIVATE / "list-signing.json").read_text())
        config.update(repo_url=URL, repo_name="Games", repo_description="Calm games to play offline.",
                      keystore="list.keystore", archive_older=0, allow_disabled_algorithms=False)
        (work / "config.yml").write_text(json.dumps(config))  # JSON is valid YAML
        (work / "config.yml").chmod(0o600)
        tiles = Image.new("RGB", (512, 512))
        for i, app in enumerate(["game.highumber", "game.quietcourt", "game.tidefolk", "game.knothole"]):
            tiles.paste(icon(newest[app]["apk"]).resize((256, 256)).convert("RGB"), (i % 2 * 256, i // 2 * 256))
        tiles.save(work / "icon.png")
        for app, g in newest.items():
            shutil.copy(g["apk"], work / "repo" / f"{app}_{g['code']}.apk")
            (work / "metadata" / f"{app}.yml").write_text(json.dumps({
                "Name": g["label"], "Summary": summaries[app], "License": "Unknown",
                "Categories": ["Games"], "CurrentVersion": g["version"], "CurrentVersionCode": g["code"]}))
            pictures = work / "metadata" / app / "en-US"
            pictures.mkdir(parents=True)
            icon(g["apk"]).save(pictures / "icon.png")
        if (HERE / "repo/index-v2.json").exists():  # keeps each version's original date
            shutil.copy(HERE / "repo/index-v2.json", work / "repo")
        run("fdroid", "update", cwd=work, env={**os.environ, "LC_ALL": "C.UTF-8"})
        shutil.rmtree(HERE / "repo", ignore_errors=True)
        shutil.copytree(work / "repo", HERE / "repo", ignore=shutil.ignore_patterns("status"))
    for app, g in sorted(newest.items(), key=lambda x: x[1]["label"]):
        note = "" if app in old and old[app][0] == g["code"] else "  <- new"
        print(f"{g['label']} {g['version']} ({g['code']}){note}")


main()
