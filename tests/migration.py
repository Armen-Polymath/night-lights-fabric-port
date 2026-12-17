"""Run with two disposable, preinstalled Fabric server directories (see docs/testing.md)."""
import argparse
import queue
import shutil
import subprocess
import threading
import time
import zipfile
from pathlib import Path


def run_server(directory, identifiers, stage):
    process = subprocess.Popen(
        ["java", "-Xmx2G", "-jar", "server.jar", "nogui"], cwd=directory,
        stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
        text=True, encoding="utf-8", errors="replace", bufsize=1,
    )
    lines = queue.Queue()

    def read_output():
        with (directory / f"migration-{stage}.log").open("w", encoding="utf-8") as log:
            for line in process.stdout:
                log.write(line)
                log.flush()
                lines.put(line)
        lines.put(None)

    threading.Thread(target=read_output, daemon=True).start()

    def send(command):
        process.stdin.write(command + "\n")
        process.stdin.flush()

    def wait_for(marker, timeout=100):
        end = time.monotonic() + timeout
        while time.monotonic() < end:
            line = lines.get(timeout=max(0.01, end - time.monotonic()))
            if line is None:
                raise RuntimeError(f"Server exited before {marker}")
            if marker in line:
                return
        raise RuntimeError(f"Timed out waiting for {marker}")

    try:
        wait_for('For help, type "help"', 240)
        send("forceload add 0 0 15 15")
        # Give the server time to finish loading the forced chunk.
        for attempt in range(20):
            send("execute if loaded 0 100 0 run say NL_READY")
            try:
                wait_for("NL_READY", 1)
                break
            except queue.Empty:
                pass
        else:
            raise RuntimeError("Fixture chunk did not load")
        if stage == "seed":
            send("fill 0 99 0 15 99 15 stone")
            send("fill 0 101 0 15 101 15 stone")
        for index, name in enumerate(identifiers):
            x, z = index % 16, index // 16
            facing = ["north", "east", "south", "west"][index % 4]
            brightness = index % 16
            lit = str(index % 3 != 0).lower()
            state = f"nightlights:{name}[facing={facing},brightness={brightness},lit={lit}]"
            loc = f"{x} 100 {z}"
            box = f"{x} 103 {z}"
            if stage == "seed":
                send(f"setblock {loc} {state}")
                send(f"setblock {box} barrel")
                send(f"item replace block {box} container.0 with nightlights:{name} 3")
            send(f"item replace block {box} container.1 with air")
            send(f"loot replace block {box} container.1 mine {loc}")
            marker = f"NL_PASS_{index}_END"
            send(f"execute if block {loc} {state} if items block {box} container.0 "
                 f"nightlights:{name}[count=3] if items block {box} container.1 "
                 f"nightlights:{name} run say {marker}")
            wait_for(marker, 10)
        send("save-all flush")
        wait_for("Saved the game")
        send("stop")
        if process.wait(timeout=60):
            raise RuntimeError("Unclean server shutdown")
        print(f"{stage}: verified {len(identifiers)} saved states, stacks and mined drops", flush=True)
    finally:
        if process.poll() is None:
            process.kill()
            process.wait()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("original_jar", type=Path)
    parser.add_argument("source_server", type=Path)
    parser.add_argument("target_server", type=Path)
    args = parser.parse_args()
    with zipfile.ZipFile(args.original_jar) as jar:
        ids = sorted(Path(name).stem for name in jar.namelist()
                     if name.startswith("assets/nightlights/blockstates/") and name.endswith(".json"))
    assert len(set(ids)) == 82
    for folder in (args.source_server, args.target_server):
        assert not (folder / "fixture").exists(), "Use new disposable server directories"
        settings = (folder / "server.properties").read_text().splitlines()
        assert "level-name=fixture" in settings and "server-ip=127.0.0.1" in settings
    run_server(args.source_server, ids, "seed")
    shutil.copytree(args.source_server / "fixture", args.target_server / "fixture",
                    ignore=shutil.ignore_patterns("session.lock"))
    run_server(args.target_server, ids, "migrate")
    run_server(args.target_server, ids, "restart")


if __name__ == "__main__":
    main()
