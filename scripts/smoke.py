#!/usr/bin/env python3
"""Run two independent, real Fabric clients against a third client's loopback server."""
import argparse
from contextlib import nullcontext
import json
import os
from pathlib import Path
import shutil
import socket
import subprocess
import sys
import tempfile
import time
from smoke_pack import serve_sample

ROOT = Path(__file__).resolve().parents[1]
BUILD = ROOT / "smoke" / "build"
PLAYERS = {"viewer": "DCViewer", "member": "DCMember", "host": "DCHost", "upgraded": "DCViewer"}


def prepare():
    if os.name == "nt":
        command = ["cmd.exe", "/d", "/c", "gradlew.bat", ":smoke:prepareSmoke", "--console=plain"]
    else:
        command = ["sh", "gradlew", ":smoke:prepareSmoke", "--console=plain"]
    subprocess.run(command, cwd=ROOT, check=True)


def quote_java(argument):
    # java @argfile syntax. Always quote, including paths, for a portable command line.
    return '"' + argument.replace("\\", "\\\\").replace('"', '\\"') + '"'


class Scenario:
    def __init__(self, plan, directory, timeout, port, graphics, java=None):
        self.plan = plan
        self.directory = directory
        self.timeout = timeout
        self.port = port
        self.graphics = graphics
        self.java = java
        self.processes = {}
        self.files = {}
        self.passed = []
        self.exit_codes = {}
        self.pack = None

    def start(self, role):
        instance = self.directory / role
        instance.mkdir()
        (instance / "options.txt").write_text(
            "version:5023\nonboardAccessibility:false\njoinedFirstServer:true\npauseOnLostFocus:false\n"
            "renderDistance:5\nsimulationDistance:5\nmaxFps:30\nfullscreen:false\n"
            f'preferredGraphicsBackend:"{self.graphics}"\n'
            "key_key.attack:key.keyboard.unknown\nkey_key.use:key.keyboard.unknown\n"
            "enableVsync:true\nsoundCategory_master:0.0\n", encoding="utf-8"
        )
        config = self.plan["viewer" if role == "viewer" else "host"]
        mods = instance / "mods"
        mods.mkdir()
        for jar in config["mods"]:
            if role in ("member", "upgraded") and Path(jar).name.startswith("discoverycore-"):
                continue
            shutil.copyfile(jar, mods / Path(jar).name)
        args = [
            "-classpath", config["classpath"], *config["jvm"],
            "-Xms384m", "-Xmx2g", "-XX:ActiveProcessorCount=6",
            "-XX:StackShadowPages=32", "--enable-native-access=ALL-UNNAMED",
            "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED",
            "-Dorg.lwjgl.system.SharedLibraryExtractPath=" + str(instance / "natives" / "lwjgl"),
            "-Djna.tmpdir=" + str(instance / "natives" / "jna"),
            "-Dio.netty.native.workdir=" + str(instance / "natives" / "netty"),
            "-Dfabric.addMods=" + self.plan["probe"],
            "-Ddiscovery.smoke.role=" + role,
            "-Ddiscovery.smoke.control=" + str(self.directory),
            "-Ddiscovery.smoke.port=" + str(self.port),
            config["main"], *config["args"], "--username", PLAYERS[role],
            "--width", "800", "--height", "480"
        ]
        argfile = instance / "launch.args"
        if self.pack is not None:
            args[:0] = ["-Ddiscovery.smoke.pack." + key + "=" + self.pack[key]
                        for key in ("url", "sha1", "packed")]
        argfile.write_text("\n".join(map(quote_java, args)), encoding="utf-8")
        self.files[role] = (instance / "console.log").open("wb")
        self.processes[role] = subprocess.Popen(
            [self.java or config["java"], "@" + str(argfile)], cwd=instance,
            stdout=self.files[role], stderr=subprocess.STDOUT
        )

    def text(self, role):
        return (self.directory / role / "console.log").read_text(encoding="utf-8", errors="replace")

    def wait(self, checks):
        deadline = time.monotonic() + self.timeout
        while time.monotonic() < deadline:
            collected = []
            for role, marker in checks:
                matching = [line for line in self.text(role).splitlines() if marker in line]
                if matching:
                    collected.append({"process": role, "line": matching[-1]})
            if len(checks) == len(collected):
                self.passed.extend(collected)
                for result in collected:
                    print(result["process"] + " | " + result["line"], flush=True)
                return
            for role, process in self.processes.items():
                if process.poll() is not None:
                    raise RuntimeError(f"{role} exited ({process.returncode})\n" + self.text(role)[-4500:])
            time.sleep(0.3)
        absent = [f"{role}: {marker}" for role, marker in checks if marker not in self.text(role)]
        raise RuntimeError("Timed out waiting for " + ", ".join(absent))

    def signal(self, name):
        (self.directory / name).touch()

    def run(self):
        self.start("host")
        self.wait([("host", "DC_SMOKE_LISTENING")])
        self.start("viewer")
        self.wait([("host", "DCViewer joined the game")])
        self.start("member")
        self.wait([("host", "DC_SMOKE_CONCURRENT players=3"),
                   ("host", "DCViewer joined the game"),
                   ("host", "DiscoveryCore profile ready for DCMember"),
                   ("viewer", "DC_SMOKE_LOADOUT role=viewer fixture=false"),
                   ("member", "DC_SMOKE_LOADOUT role=member fixture=true")])
        self.signal("inspect")
        self.wait([(role, "DC_SMOKE_PRESENT role=" + role) for role in ("viewer", "member")])
        if self.pack is not None:
            self.signal("offer-pack")
            self.wait([("host", "DC_SMOKE_PACK_REPLY player=DCViewer status=SUCCESSFULLY_LOADED"),
                       ("host", "DC_SMOKE_PACK_REPLY player=DCMember status=DECLINED")])
            self.signal("inspect-pack")
            self.wait([(role, "DC_SMOKE_PACK_TEXTURE role=" + role) for role in ("viewer", "member")])
            if self.pack["requests"] != ["/palette.zip"]:
                raise RuntimeError("Expected one download of the optional sample pack")
        self.signal("lever")
        self.wait([("host", "DC_SMOKE_VANILLA_LEVER powered=true")])
        self.signal("viewer-use")
        self.wait([("host", "DC_FIXTURE_DENIED player=DCViewer")])
        if "DC_SMOKE_AUTHORITATIVE" in self.text("host"):
            raise RuntimeError("Viewer was able to activate relay")
        self.signal("member-use")
        self.wait([("host", "DC_FIXTURE_ACTIVATED player=DCMember"),
                   ("host", "DC_SMOKE_AUTHORITATIVE"),
                   ("member", "DC_FIXTURE_PULSE"),
                   ("member", "DC_SMOKE_SHARED_UPDATE role=member lit=true"),
                   ("viewer", "DC_SMOKE_SHARED_UPDATE role=viewer lit=true"),
                   ("viewer", "DC_SMOKE_SCREENSHOT role=viewer"),
                   ("member", "DC_SMOKE_SCREENSHOT role=member")])
        if "DC_FIXTURE_PULSE" in self.text("viewer"):
            raise RuntimeError("Unexpected pulse received on viewer")
        for role in ("member", "viewer"):
            shot = self.directory / role / "screenshots" / (role + "-relay.png")
            if not shot.is_file() or shot.read_bytes()[:8] != b"\x89PNG\r\n\x1a\n":
                raise RuntimeError("Missing framebuffer capture for " + role)
        self.signal("disconnect-viewer")
        self.wait([("host", "DCViewer left the game")])
        self.signal("stop-viewer")
        viewer = self.processes.pop("viewer")
        try:
            viewer.wait(timeout=35)
        finally:
            if viewer.poll() is None:
                self.processes["viewer"] = viewer
        # The old JVM has exited and the server confirmed that it saved the player.
        # Keep shutdown diagnostics distinct from the new instance's assertions.
        self.exit_codes["viewer"] = viewer.returncode
        if self.pack is not None:
            self.wait([("viewer", "DC_SMOKE_PACK_RESTORED bundled=true")])
        if self.vanilla_home:
            from vanilla_client import join_stock_client
            join_stock_client(self, self.vanilla_home)
        self.start("upgraded")
        self.wait([("upgraded", "DC_SMOKE_LOADOUT role=upgraded fixture=true"),
                   ("upgraded", "DiscoveryCore handshake complete")])
        self.signal("await-upgraded")
        self.wait([("host", "DC_SMOKE_UPGRADED_TERRAIN_READY")])
        self.signal("upgraded-use")
        self.wait([("host", "DC_FIXTURE_ACTIVATED player=DCViewer"),
                   ("host", "DC_SMOKE_UPGRADED samePlayer=true realTokens=1 lit=false"),
                   ("upgraded", "DC_FIXTURE_PULSE")])

    def close(self):
        self.signal("stop")
        deadline = time.monotonic() + 15
        for process in self.processes.values():
            try:
                process.wait(timeout=max(0.2, deadline - time.monotonic()))
            except subprocess.TimeoutExpired:
                process.terminate()
        for process in self.processes.values():
            try:
                process.wait(timeout=3)
            except subprocess.TimeoutExpired:
                process.kill()
                process.wait()
        for log in self.files.values():
            log.close()
        self.exit_codes.update({role: proc.returncode for role, proc in self.processes.items()})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--prepared", action="store_true", help="Reuse plan created by :smoke:prepareSmoke")
    parser.add_argument("--test-pack", action="store_true", help="Test accepting and declining the optional sample pack")
    parser.add_argument("--java", type=Path, help="Java 25 executable to use for the Minecraft clients")
    parser.add_argument("--graphics", choices=["default", "opengl", "vulkan"], default="default")
    parser.add_argument("--timeout", type=float, default=180, help="Seconds per observed stage")
    parser.add_argument("--output", type=Path, help="Parent directory for a fresh test run")
    parser.add_argument("--vanilla-home", type=Path, help="Also exercise an installed Mojang 26.3 Windows client")
    cli = parser.parse_args()
    if not cli.prepared:
        prepare()
    plan = json.loads((BUILD / "smoke" / "launch.json").read_text(encoding="utf-8"))
    parent = (cli.output or BUILD / "runs").resolve()
    parent.mkdir(parents=True, exist_ok=True)
    directory = Path(tempfile.mkdtemp(prefix="session-", dir=parent))
    with socket.socket() as available:
        available.bind(("127.0.0.1", 0))
        port = available.getsockname()[1]
    scenario = Scenario(plan, directory, cli.timeout, port, cli.graphics, cli.java.resolve() if cli.java else None)
    scenario.vanilla_home = cli.vanilla_home
    print("Evidence directory " + str(directory), flush=True)
    report = {"passed": False, "checks": scenario.passed}
    try:
        with (serve_sample(ROOT, directory) if cli.test_pack else nullcontext()) as pack:
            scenario.pack = pack
            scenario.run()
            if pack is not None:
                report["resourcePack"] = {"sha1": pack["sha1"], "completedDownloads": len(pack["requests"])}
        report["passed"] = True
    except (RuntimeError, OSError, subprocess.SubprocessError) as error:
        report["failure"] = str(error)
        print(str(error), file=sys.stderr)
    finally:
        scenario.close()
        report["processExitCodes"] = scenario.exit_codes
        if report["passed"] and any(code != 0 for code in scenario.exit_codes.values()):
            report["passed"] = False
            report["failure"] = "Gameplay checks completed but a game process exited abnormally"
            print(report["failure"], file=sys.stderr)
        (directory / "report.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
    return 0 if report["passed"] else 1


if __name__ == "__main__":
    sys.exit(main())
