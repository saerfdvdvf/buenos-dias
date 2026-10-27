"""Checks the resolved runtime dependencies against the OSV vulnerability database.

Usage: osv_scan.py <output of `gradle dependencies --configuration releaseRuntimeClasspath`>
Reports findings as GitHub warnings and in the job summary; it never prints secrets.
"""
import json
import os
import re
import sys
import urllib.request

COORD = re.compile(r"[+\\]--- ([\w.\-]+):([\w.\-]+):([\w.\-]+)(?: -> ([\w.\-]+))?")


def parse(path):
    deps = set()
    with open(path, encoding="utf-8") as f:
        for line in f:
            m = COORD.search(line)
            if m:
                group, artifact, version, resolved = m.groups()
                deps.add((f"{group}:{artifact}", resolved or version))
    return sorted(deps)


def query(deps):
    found = {}
    for start in range(0, len(deps), 500):
        chunk = deps[start:start + 500]
        body = {"queries": [{"package": {"ecosystem": "Maven", "name": n}, "version": v} for n, v in chunk]}
        req = urllib.request.Request(
            "https://api.osv.dev/v1/querybatch",
            data=json.dumps(body).encode(),
            headers={"Content-Type": "application/json"},
        )
        with urllib.request.urlopen(req, timeout=60) as resp:
            results = json.load(resp)["results"]
        for (name, version), result in zip(chunk, results):
            ids = [v["id"] for v in result.get("vulns", [])]
            if ids:
                found[f"{name}:{version}"] = ids
    return found


def main():
    deps = parse(sys.argv[1])
    found = query(deps)
    lines = [f"### OSV scan: {len(deps)} runtime dependencies checked", ""]
    if found:
        for dep, ids in found.items():
            print(f"::warning title=Known vulnerability::{dep} {', '.join(ids)}")
            lines.append(f"- `{dep}`: {', '.join(ids)}")
    else:
        lines.append("No known vulnerabilities.")
    print("\n".join(lines))
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as f:
            f.write("\n".join(lines) + "\n")


if __name__ == "__main__":
    main()
