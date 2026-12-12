#!/usr/bin/env python3
import os
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.request
from collections import deque
from pathlib import Path

TERMUX_REPO = "https://packages.termux.dev/apt/termux-main"
PACKAGES_URL = f"{TERMUX_REPO}/dists/stable/main/binary-aarch64/Packages"

TARGET_PACKAGES = [
    "nodejs-lts",
    "zlib",
    "c-ares",
    "libsqlite",
    "libffi",
    "openssl",
    "libicu",
    "libc++",
    "ca-certificates",
    "libandroid-support",
]

ANDROID_SYSTEM_LIBS = {
    "libc.so",
    "libm.so",
    "libdl.so",
    "liblog.so",
    "libandroid.so",
}

KEEP_EXACT_NAME = {
    "libc++_shared.so",
}


def run(cmd, check=True):
    res = subprocess.run(cmd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
    if check and res.returncode != 0:
        raise RuntimeError(f"Command failed ({res.returncode}): {' '.join(cmd)}\nSTDOUT: {res.stdout}\nSTDERR: {res.stderr}")
    return res


def download_file(url, dest):
    req = urllib.request.Request(url, headers={"User-Agent": "HuTaoRunner-CI/1.1"})
    with urllib.request.urlopen(req, timeout=60) as resp, open(dest, "wb") as out:
        shutil.copyfileobj(resp, out)


def parse_packages_index(raw_text):
    pkg_map = {}
    for block in raw_text.split("\n\n"):
        name_m = re.search(r"^Package:\s*(.+)$", block, re.M)
        file_m = re.search(r"^Filename:\s*(.+)$", block, re.M)
        ver_m = re.search(r"^Version:\s*(.+)$", block, re.M)
        if name_m and file_m:
            pkg_map[name_m.group(1).strip()] = {
                "filename": file_m.group(1).strip(),
                "version": ver_m.group(1).strip() if ver_m else "unknown",
            }
    return pkg_map


def read_elf_dynamic(elf_path):
    out = run(["readelf", "-d", str(elf_path)]).stdout
    needed = re.findall(r"\(NEEDED\)\s+Shared library:\s+\[([^\]]+)\]", out)
    soname_m = re.search(r"\(SONAME\)\s+Library soname:\s+\[([^\]]+)\]", out)
    rpath_m = re.search(r"\((?:RPATH|RUNPATH)\)\s+Library (?:rpath|runpath):\s+\[([^\]]+)\]", out)
    return {
        "needed": needed,
        "soname": soname_m.group(1) if soname_m else None,
        "rpath": rpath_m.group(1) if rpath_m else None,
    }


def map_lib_name(orig_name):
    if orig_name in KEEP_EXACT_NAME:
        return orig_name
    base = orig_name
    if base.startswith("lib"):
        base = base[3:]
    if ".so" in base:
        base = base.split(".so", 1)[0]
    safe = re.sub(r"[^A-Za-z0-9_]+", "_", base)
    return f"libht_{safe}.so"


def main():
    repo_root = Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else Path.cwd()
    jni_dir = repo_root / "app" / "src" / "main" / "jniLibs" / "arm64-v8a"
    assets_dir = repo_root / "app" / "src" / "main" / "assets"
    jni_dir.mkdir(parents=True, exist_ok=True)
    assets_dir.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory(prefix="hutao_node24_") as tmp:
        tmp_path = Path(tmp)
        extract_dir = tmp_path / "extracted"
        extract_dir.mkdir()

        print(f"Fetching Termux aarch64 Packages index...")
        idx_path = tmp_path / "Packages"
        download_file(PACKAGES_URL, idx_path)
        pkg_map = parse_packages_index(idx_path.read_text(encoding="utf-8", errors="ignore"))

        for pkg in TARGET_PACKAGES:
            if pkg not in pkg_map:
                print(f"WARNING: package '{pkg}' not found in index, skipping")
                continue
            info = pkg_map[pkg]
            deb_url = f"{TERMUX_REPO}/{info['filename']}"
            deb_file = tmp_path / f"{pkg}.deb"
            print(f"Downloading {pkg} ({info['version']})...")
            download_file(deb_url, deb_file)
            run(["dpkg-deb", "-x", str(deb_file), str(extract_dir)])

        termux_usr = extract_dir / "data" / "data" / "com.termux" / "files" / "usr"
        node_src = termux_usr / "bin" / "node"
        lib_dir = termux_usr / "lib"
        cert_src = termux_usr / "etc" / "tls" / "cert.pem"

        if not node_src.exists():
            raise RuntimeError(f"Node binary not found at {node_src}")
        if not cert_src.exists():
            raise RuntimeError(f"CA bundle not found at {cert_src}")

        shutil.copy2(cert_src, assets_dir / "cacert.pem")
        print(f"Copied CA bundle -> {assets_dir / 'cacert.pem'} ({(assets_dir / 'cacert.pem').stat().st_size} bytes)")

        node_dyn = read_elf_dynamic(node_src)
        print(f"Node 24 direct NEEDED: {node_dyn['needed']}")

        discovered = {}
        queue = deque(node_dyn["needed"])

        while queue:
            lib_name = queue.popleft()
            if lib_name in ANDROID_SYSTEM_LIBS or lib_name in discovered:
                continue
            candidate = lib_dir / lib_name
            if not candidate.exists():
                raise RuntimeError(f"Required shared library '{lib_name}' not found in {lib_dir}")
            real_file = candidate.resolve()
            discovered[lib_name] = real_file
            sub_dyn = read_elf_dynamic(real_file)
            for dep in sub_dyn["needed"]:
                if dep not in ANDROID_SYSTEM_LIBS and dep not in discovered:
                    queue.append(dep)

        soname_map = {}
        for orig_name in sorted(discovered.keys()):
            mapped = map_lib_name(orig_name)
            if mapped in soname_map.values() and soname_map.get(orig_name) != mapped:
                raise RuntimeError(f"Mapped filename collision for {orig_name} -> {mapped}")
            soname_map[orig_name] = mapped

        node_dst = jni_dir / "libnode_bin.so"
        shutil.copy2(node_src.resolve(), node_dst)
        os.chmod(node_dst, 0o755)

        copied_libs = []
        for orig_name, real_file in discovered.items():
            mapped = soname_map[orig_name]
            dst = jni_dir / mapped
            shutil.copy2(real_file, dst)
            os.chmod(dst, 0o755)
            copied_libs.append((orig_name, mapped, dst))

        def patch_elf(elf_path, new_soname=None):
            dyn = read_elf_dynamic(elf_path)
            args = ["patchelf"]
            if new_soname:
                args += ["--set-soname", new_soname]
            if dyn["rpath"] is not None or elf_path.name == "libnode_bin.so":
                args += ["--set-rpath", "$ORIGIN"]
            for dep in dyn["needed"]:
                if dep in soname_map and soname_map[dep] != dep:
                    args += ["--replace-needed", dep, soname_map[dep]]
            args.append(str(elf_path))
            if len(args) > 2:
                run(args)

        patch_elf(node_dst, new_soname=None)
        for orig_name, mapped, dst in copied_libs:
            patch_elf(dst, new_soname=mapped)

        print("\n=== VERIFYING PATCHED ANDROID ARM64 NODE 24 RUNTIME ===")
        all_jni_files = {p.name for p in jni_dir.iterdir() if p.is_file()}
        to_verify = [node_dst] + [dst for _, _, dst in copied_libs]
        total_bytes = 0
        for elf in to_verify:
            if not (elf.name.startswith("lib") and elf.name.endswith(".so")):
                raise RuntimeError(f"Invalid Android jniLibs filename: {elf.name}")
            dyn = read_elf_dynamic(elf)
            if dyn["rpath"] and "com.termux" in dyn["rpath"]:
                raise RuntimeError(f"Termux RPATH leaked in {elf.name}: {dyn['rpath']}")
            for dep in dyn["needed"]:
                if dep not in ANDROID_SYSTEM_LIBS and dep not in all_jni_files:
                    raise RuntimeError(f"Unresolved NEEDED '{dep}' in {elf.name}")
            sz = elf.stat().st_size
            total_bytes += sz
            print(f"OK {elf.name:22s} | {sz / (1024*1024):5.2f} MB | SONAME={dyn['soname']} | RPATH={dyn['rpath']} | NEEDED={dyn['needed']}")

        print(f"\nTotal Node 24 LTS ARM64 runtime size: {total_bytes / (1024*1024):.2f} MB")


if __name__ == "__main__":
    main()
