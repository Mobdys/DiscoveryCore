"""Serve the compiler's sample ZIP only to the disposable local game profiles."""
from contextlib import contextmanager
import hashlib
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import io
from pathlib import Path
import subprocess
import sys
from threading import Thread
import zipfile


@contextmanager
def serve_sample(root: Path, directory: Path):
    archive = directory / "palette.zip"
    subprocess.run([sys.executable, str(root / "tools/palette_pack.py"),
                    str(root / "tools/palette-example.json"), str(root), str(archive)], check=True)
    data = archive.read_bytes()
    texture = "assets/discoverycore/textures/block/indicator_lit.png"
    with zipfile.ZipFile(io.BytesIO(data)) as pack:
        packed = pack.read(texture)
    bundled = (root / "core/src/main/resources" / texture).read_bytes()
    if bundled == packed:
        raise RuntimeError("Test requires distinguishable source and normalized PNG bytes")
    requests = []

    class Handler(BaseHTTPRequestHandler):
        def do_GET(self):
            if self.path != "/palette.zip":
                self.send_error(404)
                return
            self.send_response(200)
            self.send_header("Content-Type", "application/zip")
            self.send_header("Content-Length", str(len(data)))
            self.end_headers()
            self.wfile.write(data)
            requests.append(self.path)

        def log_message(self, *args):
            pass

    with ThreadingHTTPServer(("127.0.0.1", 0), Handler) as server:
        thread = Thread(target=server.serve_forever, daemon=True)
        thread.start()
        try:
            yield {
                "url": f"http://127.0.0.1:{server.server_port}/palette.zip",
                "sha1": hashlib.sha1(data).hexdigest(),
                "packed": hashlib.sha256(packed).hexdigest(),
                "bundled": hashlib.sha256(bundled).hexdigest(),
                "requests": requests,
            }
        finally:
            server.shutdown()
            thread.join()
