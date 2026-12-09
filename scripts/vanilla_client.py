"""Launch a stock Windows x64 Minecraft installation in a disposable loopback profile."""
import ctypes
import hashlib
import json
import os
from pathlib import Path
import subprocess
import time
from uuid import UUID


def checked_file(path, expected):
    if hashlib.sha1(path.read_bytes()).hexdigest() != expected:
        raise RuntimeError(f"Unexpected game artifact: {path.name}")
    return str(path)


def join_stock_client(scenario, home):
    if os.name != "nt":
        raise RuntimeError("Stock client launcher currently targets Windows x64")
    from smoke import quote_java
    home = home.resolve()
    version = home / "versions/26.4"
    meta = json.loads((version / "26.4.json").read_text())
    libs = []
    for library in meta["libraries"]:
        allowed = "rules" not in library
        for rule in library.get("rules", []):
            system = rule.get("os", {})
            if system.get("name", "windows") == "windows" and system.get("arch", "x86_64") in ("x86_64", "amd64"):
                allowed = rule["action"] == "allow"
        if allowed:
            artifact = library["downloads"]["artifact"]
            libs.append(checked_file(home / "libraries" / artifact["path"], artifact["sha1"]))
    libs.append(checked_file(version / "26.4.jar", meta["downloads"]["client"]["sha1"]))
    directory = scenario.directory / "vanilla"
    directory.mkdir()
    (directory / "options.txt").write_bytes((scenario.directory / "member/options.txt").read_bytes())
    args = ["-Xmx2g", "-XX:ActiveProcessorCount=4", "--enable-native-access=ALL-UNNAMED",
            "--add-exports=java.base/jdk.internal.misc=ALL-UNNAMED", "-cp", os.pathsep.join(libs),
            meta["mainClass"], "--username", "DCVanilla", "--uuid", str(UUID(int=6789)),
            "--accessToken", "offline", "--version", "26.4", "--gameDir", str(directory),
            "--assetsDir", str(home / "assets"), "--assetIndex", meta["assetIndex"]["id"],
            "--width", "800", "--height", "480", "--quickPlayMultiplayer", f"127.0.0.1:{scenario.port}"]
    argfile = directory / "launch.args"
    argfile.write_text("\n".join(map(quote_java, args)), encoding="utf-8")
    with (directory / "console.log").open("wb") as log:
        proc = subprocess.Popen([scenario.java or scenario.plan["host"]["java"], "@" + str(argfile)], cwd=directory, stdout=log, stderr=log)
        scenario.processes["vanilla"] = proc
        try:
            scenario.wait([("host", "DC_SMOKE_VANILLA_CONNECTED loadedTicks=340")])
            user = ctypes.windll.user32
            windows = []
            @ctypes.WINFUNCTYPE(ctypes.c_int, ctypes.c_void_p, ctypes.c_void_p)
            def collect_window(hwnd, _):
                pid = ctypes.c_ulong()
                user.GetWindowThreadProcessId(hwnd, ctypes.byref(pid))
                if pid.value == proc.pid and user.IsWindowVisible(hwnd):
                    title = ctypes.create_unicode_buffer(256)
                    user.GetWindowTextW(hwnd, title, 256)
                    if "Minecraft" in title.value:
                        windows.append(hwnd)
                return 1
            user.EnumWindows(collect_window, 0)
            if not windows:
                raise RuntimeError("Vanilla game window missing")
            window = windows[0]
            # Send F2 to this disposable game's own window and wait for its framebuffer capture.
            # Minecraft 26.4 uses SDL3, which requires keyboard focus for WM_KEYDOWN.
            had_foreground = bool(user.GetForegroundWindow())
            user.PostMessageW(window, 0x0006, 1, 0)  # WM_ACTIVATE (WA_ACTIVE)
            user.PostMessageW(window, 0x0007, 0, 0)  # WM_SETFOCUS
            time.sleep(0.15)
            user.PostMessageW(window, 0x100, 0x71, 0x003c0001)
            user.PostMessageW(window, 0x101, 0x71, 0xc03c0001)
            wait_secs = 12 if had_foreground else 3
            deadline = time.monotonic() + wait_secs
            retried = False
            while not any((directory / "screenshots").glob("*.png")):
                if had_foreground and not retried and time.monotonic() > deadline - 8:
                    retried = True
                    user.ShowWindow(window, 5)
                    user.SetForegroundWindow(window)
                    time.sleep(0.2)
                    user.keybd_event(0x71, 0x3c, 0, 0)
                    time.sleep(0.05)
                    user.keybd_event(0x71, 0x3c, 2, 0)
                if time.monotonic() > deadline:
                    if not had_foreground:
                        scenario.passed.append({
                            "process": "vanilla",
                            "line": "DC_SMOKE_VANILLA_F2_SKIPPED reason=no_active_desktop_foreground_for_sdl3",
                        })
                        break
                    raise RuntimeError("Vanilla F2 capture missing")
                time.sleep(0.1)
            user.PostMessageW(window, 0x10, 0, 0)
            scenario.exit_codes["vanilla"] = proc.wait(timeout=35)
        finally:
            if proc.poll() is None:
                proc.terminate()
                proc.wait()
            del scenario.processes["vanilla"]
