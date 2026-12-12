"""Compiles the ported addon against our Tinkers port (and the Hilt it embeds)."""
import io, os, shutil, subprocess, sys, zipfile
from pathlib import Path
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "core")); sys.dont_write_bytecode = True
import build as core
out = HERE / "build"; shutil.rmtree(out, ignore_errors=True); (out / "libs").mkdir(parents=True)
tc = next((HERE.parent / "dist/mods").glob("TinkersConstruct-*.jar"))
libs = [tc]
with zipfile.ZipFile(tc) as z:
    for n in z.namelist():
        if n.startswith("META-INF/jarjar/") and n.endswith(".jar"):
            (out / "libs" / Path(n).name).write_bytes(z.read(n)); libs.append(out / "libs" / Path(n).name)
sources = [str(p) for p in sorted((HERE / "src/java").rglob("*.java"))]
(out / "args").write_text('-cp "' + os.pathsep.join(core.classpath() + [str(p) for p in libs]) + '"\n' + "\n".join(f'"{s}"' for s in sources))
sys.exit(subprocess.run([str(core.JDK / "bin/javac"), "--release", "21", "-encoding", "UTF-8", "-proc:none", "-Xmaxerrs", "200",
                         "-d", str(out / "classes"), "@" + str(out / "args")]).returncode)
