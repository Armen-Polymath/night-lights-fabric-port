"""Run two graphical clients and a packaged dedicated server on loopback."""
import argparse
import os
import queue
import re
import shutil
import socket
import subprocess
import tempfile
import threading
import time
from pathlib import Path


class LoggedProcess:
    def __init__(self, args, folder):
        self.lines = queue.Queue()
        self.process = subprocess.Popen(args, cwd=folder, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                        stderr=subprocess.STDOUT, text=True, encoding="utf-8", errors="replace",
                                        env={**os.environ, "ALSOFT_DRIVERS": "null"})
        self.log = folder / "test.log"
        threading.Thread(target=self.read, daemon=True).start()

    def read(self):
        with self.log.open("w", encoding="utf-8") as log:
            for line in self.process.stdout:
                log.write(line)
                log.flush()
                self.lines.put(line)
        self.lines.put(None)

    def wait(self, pattern):
        deadline = time.monotonic() + 180
        while time.monotonic() < deadline:
            line = self.lines.get(timeout=max(0.01, deadline - time.monotonic()))
            if line is None:
                raise RuntimeError(f"Exited before {pattern}, see {self.log}")
            if match := re.search(pattern, line):
                return match
        raise TimeoutError(f"Timed out waiting for {pattern}, see {self.log}")

    def send(self, command):
        self.process.stdin.write(command + "\n")
        self.process.stdin.flush()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("server", type=Path, help="Preinstalled 26.3 Fabric server with the port and Fabric API")
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[1]
    work = root / ".work"
    work.mkdir(exist_ok=True)
    run = Path(tempfile.mkdtemp(prefix="multiplayer-", dir=work))
    print(run, flush=True)
    server_dir = run / "server"
    server_dir.mkdir()
    for name in ("server.jar", "eula.txt"):
        shutil.copy2(args.server / name, server_dir / name)
    for name in ("libraries", "versions", ".fabric", "mods"):
        shutil.copytree(args.server / name, server_dir / name)
    with socket.socket() as sock:
        sock.bind(("127.0.0.1", 0))
        port = sock.getsockname()[1]
    classpath = run / "classpath.args"
    shutil.copyfile(root / "build/loom-cache/argFiles/runClientGameTest", classpath)
    (server_dir / "server.properties").write_text(
        f"server-ip=127.0.0.1\nserver-port={port}\nonline-mode=false\nwhite-list=false\nenforce-secure-profile=false\n"
        "spawn-protection=0\nview-distance=3\nsimulation-distance=3\nlevel-seed=42\n")
    server = LoggedProcess(["java", "-Xmx2G", "-jar", "server.jar", "nogui"], server_dir)
    clients = []
    try:
        port = server.wait(r"Starting Minecraft server on 127\.0\.0\.1:(\d+)")[1]
        server.wait(r'For help, type "help"')
        for name in ("LightActor", "LightObserver"):
            folder = run / name
            folder.mkdir()
            args = ["java", "-Xmx2G", "-XX:StackShadowPages=32", "-Dfabric.client.gametest",
                    f"-Dfabric.client.gametest.testModResourcesPath={root / 'src/gametest/resources'}",
                    f"-Dfabric.dli.config={root / '.gradle/loom-cache/launch.cfg'}",
                    "-Dfabric.dli.env=client", "-Dfabric.dli.main=net.fabricmc.loader.impl.launch.knot.KnotClient",
                    f"-Dnightlights.test.port={port}", f"-Dnightlights.test.actor={str(name == 'LightActor').lower()}",
                    f"@{classpath}",
                    "--enable-native-access=ALL-UNNAMED", "net.fabricmc.devlaunchinjector.Main", "--username", name]
            clients.append(LoggedProcess(args, folder))
            server.wait(name + " joined the game")
        for command in ("forceload add 0 0", "gamemode creative @a", "tp LightActor 0.5 100 2.5 180 32",
                        "tp LightObserver 2.5 100 4.5 135 0", "fill -2 99 -2 4 99 5 stone",
                        "fill -2 100 -2 4 104 5 air", "setblock 0 100 0 nightlights:frog_red",
                        "item replace entity LightActor armor.head with nightlights:frog_red"):
            server.send(command)
        for client in clients:
            client.wait("NL_MULTIPLAYER_READY")
        server.send("item replace entity LightActor weapon.offhand with stick")
        for client in clients:
            client.wait("NL_MULTIPLAYER_VERIFIED")
        server.send("give @a diamond")
        for client in clients:
            assert client.process.wait(timeout=45) == 0, client.log
        server.send("stop")
        assert server.process.wait(timeout=60) == 0
        print("Both clients received the wearable and the actor's brightness change.", flush=True)
    finally:
        for runner in clients + [server]:
            if runner.process.poll() is None:
                runner.process.kill()
                runner.process.wait()


if __name__ == "__main__":
    main()
