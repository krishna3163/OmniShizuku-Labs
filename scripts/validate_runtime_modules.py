#!/usr/bin/env python3
"""Validate declarative runtime module manifests; reject executable payloads."""
import json, re, sys
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent
MODULES=ROOT/"runtime-modules"
ID=re.compile(r"^[a-z][a-z0-9]*(?:\.[a-z0-9]+){1,5}$")
SEMVER=re.compile(r"^(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9]*)(?:-[0-9A-Za-z.-]+)?(?:\+[0-9A-Za-z.-]+)?$")
COMMIT=re.compile(r"^[a-f0-9]{40}$")
CAPS={"settings.read","settings.write","package.read","package.disable","device.info"}
FORBIDDEN={".apk",".dex",".jar",".so",".elf",".sh",".bash",".zsh",".bat",".cmd",".ps1",".py",".class"}
REQUIRED={"schemaVersion","id","name","version","description","author","license","minHostVersion","minAndroidApi","maxAndroidApi","source","capabilities"}

def validate(folder):
    p=folder/"module.json"
    if not p.is_file(): raise ValueError(f"{folder.name}: missing module.json")
    d=json.loads(p.read_text(encoding="utf-8"))
    if set(d)-REQUIRED-{"settings"} or REQUIRED-set(d): raise ValueError(f"{folder.name}: unexpected/missing fields")
    if d["schemaVersion"]!=1 or not ID.fullmatch(str(d["id"])): raise ValueError(f"{folder.name}: invalid schema or id")
    if not SEMVER.fullmatch(str(d["version"])) or not SEMVER.fullmatch(str(d["minHostVersion"])): raise ValueError(f"{folder.name}: invalid version")
    for k in ("name","description","author","license"):
        if not isinstance(d[k],str) or not d[k].strip(): raise ValueError(f"{folder.name}: {k} must be non-empty")
    if type(d["minAndroidApi"]) is not int or type(d["maxAndroidApi"]) is not int or d["minAndroidApi"]<26 or d["maxAndroidApi"]<d["minAndroidApi"]: raise ValueError(f"{folder.name}: invalid API range")
    src=d["source"]
    if not isinstance(src,dict) or set(src)!={"repository","commit"} or not re.fullmatch(r"[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+",str(src["repository"])) or not COMMIT.fullmatch(str(src["commit"])): raise ValueError(f"{folder.name}: invalid source provenance")
    caps=d["capabilities"]
    if not isinstance(caps,list) or len(caps)!=len(set(caps)) or set(caps)-CAPS: raise ValueError(f"{folder.name}: invalid capabilities")
    for s in d.get("settings",[]):
        if not isinstance(s,dict) or set(s)!={"namespace","key"} or s["namespace"] not in {"system","secure","global"} or not re.fullmatch(r"[A-Za-z0-9_.-]{1,100}",str(s["key"])): raise ValueError(f"{folder.name}: invalid setting declaration")
    for f in folder.rglob("*"):
        if f.is_symlink(): raise ValueError(f"{folder.name}: symlinks forbidden: {f.relative_to(folder)}")
        if f.is_file() and f.suffix.lower() in FORBIDDEN: raise ValueError(f"{folder.name}: executable payload forbidden: {f.relative_to(folder)}")

def main():
    folders=sorted(x for x in MODULES.iterdir() if x.is_dir()) if MODULES.exists() else []
    ids=set()
    try:
        for folder in folders:
            validate(folder); mid=json.loads((folder/"module.json").read_text())["id"]
            if mid in ids: raise ValueError(f"duplicate module id: {mid}")
            ids.add(mid)
    except (ValueError,OSError,json.JSONDecodeError) as e:
        print(f"Validation failed: {e}",file=sys.stderr); return 1
    print(f"Validated {len(folders)} declarative runtime module(s)."); return 0
if __name__=="__main__": raise SystemExit(main())
