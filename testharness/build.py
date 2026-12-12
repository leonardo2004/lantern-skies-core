#!/usr/bin/env python3
"""Builds testharness/build/lsbancada.jar, a test-only mod (never part of the pack). See Bancada.java."""
import os, shutil, subprocess, sys, zipfile
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "core"))
sys.dont_write_bytecode = True
import build as core

out = HERE / "build"
shutil.rmtree(out, ignore_errors=True)
(out / "classes").mkdir(parents=True)
args = out / "args"
args.write_text('-cp "' + os.pathsep.join(core.classpath() + core.tinkers(out)) + '"\n"' + str(HERE / "src/lsbancada/Bancada.java") + '"')
subprocess.run([str(core.JDK / "bin/javac"), "--release", "21", "-encoding", "UTF-8", "-proc:none", "-d", str(out / "classes"), "@" + str(args)], check=True)
with zipfile.ZipFile(out / "lsbancada.jar", "w") as z:
    for p in (out / "classes").rglob("*.class"):
        z.write(p, p.relative_to(out / "classes").as_posix())
    z.write(HERE / "res/META-INF/neoforge.mods.toml", "META-INF/neoforge.mods.toml")
print(out / "lsbancada.jar")
