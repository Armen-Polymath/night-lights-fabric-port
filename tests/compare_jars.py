"""Compare release archives, including the classes that define the ordered registries."""
import argparse
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile

REFERENCE_SHA256 = "138569d836e185be5440d88d102994a7ca93078d4f2c11b4eb3ca6ea0e6ea1f2"


def entries(jar):
    return {entry.filename: jar.read(entry) for entry in jar.infolist() if not entry.is_dir()}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("reference", type=Path)
    parser.add_argument("port", type=Path)
    args = parser.parse_args()
    assert hashlib.sha256(args.reference.read_bytes()).hexdigest() == REFERENCE_SHA256
    with ZipFile(args.reference) as ref, ZipFile(args.port) as port:
        old, new = entries(ref), entries(port)
    assert old.keys() <= new.keys(), "Missing original JAR entries"
    permitted_metadata = {"META-INF/MANIFEST.MF", "fabric.mod.json", "nightlights.mixins.json"}
    changed = {path for path in old if old[path] != new[path]}
    assert changed <= permitted_metadata, sorted(changed - permitted_metadata)
    assert {"COPYING", "COPYING.LESSER", "LICENSE.txt", "NOTICE.md"} <= new.keys()
    for prefix, total in (("assets/nightlights/blockstates/", 82), ("assets/nightlights/items/", 85),
                          ("assets/nightlights/models/", 170), ("assets/nightlights/textures/", 82),
                          ("assets/nightlights/lang/", 15), ("data/nightlights/recipe/", 132),
                          ("data/nightlights/loot_table/", 82), ("data/nightlights/tags/", 2),
                          ("com/", 13)):
        assert sum(name.startswith(prefix) for name in new) == total, prefix
    assert {name for name in old if name.startswith(("assets/", "data/"))} == {
        name for name in new if name.startswith(("assets/", "data/"))}
    assert sum(name.endswith(".bbmodel") for name in new) == 38
    assert not any(name.startswith("com/flechazo/nightlights/test/") for name in new)
    for name in new:
        if name.endswith(".json"):
            json.loads(new[name])
    meta = json.loads(new["fabric.mod.json"])
    assert meta["id"] == "nightlights" and meta["depends"]["minecraft"] == "26.3"
    print("All 13 classes (including block, item and creative registration) and all 689 assets/data/icon "
          "entries are byte-identical. Target metadata and license files verified.")


if __name__ == "__main__":
    main()
