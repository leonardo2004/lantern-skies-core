#!/usr/bin/env python3
"""Compiles Lantern Skies Core with plain javac against the libraries Prism Launcher already downloaded.

    python3 build.py            -> build/lantern-skies-core-<version>.jar and ../dist/mods/

Environment overrides: PRISM (Prism data folder), CREATELANTERNS (path of the Create: Lanterns jar),
JDK (folder of a JDK 21).
"""
import json, os, re, shutil, subprocess, sys, zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
LEVELING = HERE.parent / "leveling"
PRISM = Path(os.environ.get("PRISM", Path.home() / ".local/share/PrismLauncher"))
JDK = Path(os.environ.get("JDK", PRISM / "java/java-runtime-delta"))
MC, NEO = "1.21.1", "21.1.267"


def maven_path(name):
    group, artifact, version, *rest = name.split(":")
    classifier = "-" + rest[0] if rest else ""
    ext = "jar"
    if "@" in version:
        version, ext = version.split("@")
    if "@" in classifier:
        classifier, ext = classifier.split("@")
    return PRISM / "libraries" / group.replace(".", "/") / artifact / version / f"{artifact}-{version}{classifier}.{ext}"


def classpath():
    jars = []
    neo = PRISM / "libraries/net/neoforged/neoforge" / NEO
    jars += [neo / f"neoforge-{NEO}-client.jar", neo / f"neoforge-{NEO}-universal.jar"]
    jars += sorted((PRISM / "libraries/net/minecraft/client").glob(f"{MC}-*/client-{MC}-*-srg.jar"))
    for meta in (PRISM / f"meta/net.neoforged/{NEO}.json", PRISM / f"meta/net.minecraft/{MC}.json"):
        data = json.loads(meta.read_text())
        for lib in data.get("libraries", []) + data.get("mavenFiles", []):
            path = maven_path(lib["name"])
            if path.exists():
                jars.append(path)
    lanterns = os.environ.get("CREATELANTERNS")
    if not lanterns:
        found = sorted(PRISM.glob("instances/*/minecraft/mods/createlanterns-*.jar"))
        if not found:
            sys.exit("Create: Lanterns jar not found; set CREATELANTERNS=/path/to/createlanterns.jar")
        lanterns = str(found[-1])
    jars.append(Path(lanterns))
    thaumaturge = sorted(PRISM.glob("instances/*/minecraft/mods/thaumaturge-1.21.1-NeoForge-*.jar"))  # NexusVis, optional at runtime
    if not thaumaturge:
        sys.exit("Thaumaturge jar not found in a Prism instance")
    jars.append(thaumaturge[-1])
    emi = sorted(PRISM.glob("instances/*/minecraft/mods/emi-*neoforge.jar"))  # the Ore Processing page, optional at runtime
    if not emi:
        sys.exit("EMI jar not found in a Prism instance")
    jars.append(emi[-1])
    sable = sorted(PRISM.glob("instances/*/minecraft/mods/sable-neoforge-*.jar"))  # ship positions, optional at runtime
    if not sable:
        sys.exit("Sable jar not found in a Prism instance")
    jars.append(sable[-1])
    missing = [str(j) for j in jars if not j.exists()]
    if missing:
        sys.exit("missing: " + ", ".join(missing))
    return list(dict.fromkeys(str(j) for j in jars))


def tinkers(build):
    """Our Tinkers port and the libraries it embeds, needed by the bundled levelling addon."""
    jar = next(iter(sorted((HERE.parent / "dist/mods").glob("TinkersConstruct-*.jar"))), None)
    if not jar:
        sys.exit("build the Tinkers port first: dist/mods/TinkersConstruct-*.jar is missing")
    jars = [jar]
    (build / "libs").mkdir()
    # MixinExtras ships inside NeoForge (compile only)
    with zipfile.ZipFile(PRISM / "libraries/net/neoforged/neoforge" / NEO / f"neoforge-{NEO}-universal.jar") as z:
        name = next(n for n in z.namelist() if n.startswith("META-INF/jarjar/mixinextras-"))
        (build / "libs" / Path(name).name).write_bytes(z.read(name))
        extras = str(build / "libs" / Path(name).name)
    with zipfile.ZipFile(next(j for j in classpath() if Path(j).name.startswith("sable-neoforge-"))) as z:
        name = next(n for n in z.namelist() if "sable-companion" in n)
        (build / "libs" / Path(name).name).write_bytes(z.read(name))
        extras += os.pathsep + str(build / "libs" / Path(name).name)
    with zipfile.ZipFile(jar) as z:
        for name in z.namelist():
            if name.startswith("META-INF/jarjar/") and name.endswith(".jar"):
                target = build / "libs" / Path(name).name
                target.write_bytes(z.read(name))
                jars.append(target)
    return [str(j) for j in jars] + [extras]


def main():
    subprocess.run([sys.executable, str(HERE / "data.py")], check=True)
    version = re.search(r'^version="([^"]+)"', (HERE / "src/main/resources/META-INF/neoforge.mods.toml").read_text(), re.M)[1]
    build = HERE / "build"
    shutil.rmtree(build, ignore_errors=True)
    classes = build / "classes"
    classes.mkdir(parents=True)
    sources = [str(p) for root in (HERE / "src/main/java", LEVELING / "src/java") for p in sorted(root.rglob("*.java"))]
    args = build / "javac.args"
    args.write_text("\n".join(['-cp', '"' + os.pathsep.join(classpath() + tinkers(build)) + '"'] + [f'"{s}"' for s in sources]))
    subprocess.run([str(JDK / "bin/javac"), "--release", "21", "-encoding", "UTF-8", "-proc:none", "-Xlint:deprecation",
                    "-d", str(classes), f"@{args}"], check=True)
    shutil.copytree(HERE / "src/main/resources", classes, dirs_exist_ok=True)
    # Tinkers' Levelling Addon (MIT, by Pyre540), ported to our Tinkers port: a second mod in the same jar
    for path in sorted((LEVELING / "src/resources").rglob("*")):
        if path.is_file():
            target = classes / path.relative_to(LEVELING / "src/resources")
            if target.exists():
                sys.exit(f"both mods ship {target.relative_to(classes)}")
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, target)
    (classes / "META-INF/licenses").mkdir(parents=True, exist_ok=True)
    shutil.copyfile(LEVELING / "LICENSE", classes / "META-INF/licenses/tinkers-levelling-addon-MIT.txt")
    jar = build / f"lantern-skies-core-{version}.jar"
    # fixed timestamps keep the jar reproducible
    with zipfile.ZipFile(jar, "w", zipfile.ZIP_DEFLATED) as out:
        manifest = zipfile.ZipInfo("META-INF/MANIFEST.MF", (2026, 1, 1, 0, 0, 0))
        out.writestr(manifest, f"Manifest-Version: 1.0\r\nImplementation-Version: {version}\r\n\r\n")
        for path in sorted(classes.rglob("*")):
            if path.is_file():
                info = zipfile.ZipInfo(path.relative_to(classes).as_posix(), (2026, 1, 1, 0, 0, 0))
                info.compress_type = zipfile.ZIP_DEFLATED
                out.writestr(info, path.read_bytes())
    dist = HERE.parent / "dist/mods"
    dist.mkdir(parents=True, exist_ok=True)
    for old in dist.glob("lantern-skies-core-*.jar"):
        old.unlink()
    shutil.copy(jar, dist / jar.name)
    print(dist / jar.name)


if __name__ == "__main__":
    main()
