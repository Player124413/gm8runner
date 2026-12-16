"""Publish build diagnostics as a workflow annotation.

Runner logs are not downloadable from every environment, but check-run
annotations are readable through the REST API, so failures surface the
compiler errors directly.
"""
import os
import re

path = os.path.join(os.environ.get("RUNNER_TEMP", "/tmp"), "build.log")
try:
    with open(path, "r", errors="replace") as handle:
        lines = handle.read().splitlines()
except OSError as exc:
    print(f"::error::build log unavailable: {exc}")
    raise SystemExit(0)

interesting = [i for i, line in enumerate(lines) if re.search(r"error:|Error|FAILED|FAILURE|CMake Error", line)]
picked = []
seen = set()
for i in interesting[:40]:
    for j in range(max(0, i - 3), min(len(lines), i + 4)):
        if j not in seen:
            seen.add(j)
            picked.append(lines[j])
picked.extend(lines[-120:])
text = "\n".join(dict.fromkeys(picked))[-60000:]
text = text.replace("%", "%25").replace("\r", "%0D").replace("\n", "%0A")
print(f"::error::{text}")
