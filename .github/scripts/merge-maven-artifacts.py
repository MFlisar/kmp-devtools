import hashlib
import json
import shutil
import sys
import zipfile
from pathlib import Path
from xml.etree import ElementTree


CHECKSUM_SUFFIXES = (".md5", ".sha1", ".sha256", ".sha512")
ARCHIVE_SUFFIXES = ("-sources.jar", "-javadoc.jar")


def version_key(version):
    parts = version.split("-", maxsplit=1)
    numbers = tuple(int(part) if part.isdigit() else part.casefold() for part in parts[0].split("."))
    prerelease = parts[1] if len(parts) > 1 else ""
    return numbers, prerelease == "", prerelease.casefold()


def merge_module_metadata(destination, source):
    target_data = json.loads(destination.read_text(encoding="utf-8"))
    source_data = json.loads(source.read_text(encoding="utf-8"))

    target_variants = target_data.pop("variants", [])
    source_variants = source_data.pop("variants", [])
    if target_data != source_data:
        raise ValueError(f"Conflicting Gradle module metadata: {destination}")

    variants = {variant["name"]: variant for variant in target_variants}
    for variant in source_variants:
        name = variant["name"]
        existing = variants.get(name)
        if existing is not None and existing != variant:
            raise ValueError(f"Conflicting Gradle module variant '{name}': {destination}")
        variants[name] = variant

    merged = dict(target_data)
    merged["variants"] = [variants[name] for name in sorted(variants)]
    destination.write_text(
        json.dumps(merged, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )


def merge_source_archive(destination, source):
    entries = {}
    for archive_path in (destination, source):
        with zipfile.ZipFile(archive_path) as archive:
            for name in archive.namelist():
                content = archive.read(name)
                existing = entries.get(name)
                if existing is not None and existing != content:
                    raise ValueError(f"Conflicting source archive entry '{name}': {destination}")
                entries[name] = content

    temporary = destination.with_suffix(destination.suffix + ".tmp")
    with zipfile.ZipFile(temporary, "w", compression=zipfile.ZIP_DEFLATED) as archive:
        for name, content in sorted(entries.items()):
            archive.writestr(name, content)
    temporary.replace(destination)


def merge_maven_metadata(destination, source):
    target_root = ElementTree.parse(destination).getroot()
    source_root = ElementTree.parse(source).getroot()
    if target_root.tag != source_root.tag:
        raise ValueError(f"Conflicting Maven metadata roots: {destination}")

    target_version = target_root.find("version")
    source_version = source_root.find("version")
    if target_version is not None or source_version is not None:
        if ElementTree.tostring(target_root) != ElementTree.tostring(source_root):
            raise ValueError(f"Conflicting version-specific Maven metadata: {destination}")
        return

    target_versioning = target_root.find("versioning")
    source_versioning = source_root.find("versioning")
    if target_versioning is None or source_versioning is None:
        if ElementTree.tostring(target_root) != ElementTree.tostring(source_root):
            raise ValueError(f"Conflicting Maven metadata: {destination}")
        return

    target_versions = target_versioning.find("versions")
    source_versions = source_versioning.find("versions")
    versions = {
        element.text
        for versioning in (target_versioning, source_versioning)
        if (versioning.find("versions") is not None)
        for element in versioning.find("versions").findall("version")
        if element.text
    }

    if target_versions is None:
        target_versions = ElementTree.SubElement(target_versioning, "versions")
    for element in list(target_versions):
        target_versions.remove(element)
    for version in sorted(versions, key=version_key):
        ElementTree.SubElement(target_versions, "version").text = version

    for field in ("latest", "release"):
        candidates = set(versions)
        for versioning in (target_versioning, source_versioning):
            value = versioning.findtext(field)
            if value:
                candidates.add(value)
        if field == "release":
            candidates = {version for version in candidates if not version.upper().endswith("-SNAPSHOT")}
        if candidates:
            element = target_versioning.find(field)
            if element is None:
                element = ElementTree.Element(field)
                target_versioning.insert(list(target_versioning).index(target_versions), element)
            element.text = max(candidates, key=version_key)

    last_updated = max(
        filter(
            None,
            (
                target_versioning.findtext("lastUpdated"),
                source_versioning.findtext("lastUpdated"),
            ),
        ),
        default=None,
    )
    if last_updated is not None:
        element = target_versioning.find("lastUpdated")
        if element is None:
            element = ElementTree.SubElement(target_versioning, "lastUpdated")
        element.text = last_updated

    ElementTree.indent(target_root, space="  ")
    ElementTree.ElementTree(target_root).write(
        destination,
        encoding="UTF-8",
        xml_declaration=True,
    )


def is_checksum(path):
    return any(path.name.endswith(suffix) for suffix in CHECKSUM_SUFFIXES)


def add_apple_javadoc_archives(lane_directories, output_directory):
    output_root = output_directory.resolve()
    copied_archives = 0
    for lane_directory in lane_directories:
        if lane_directory.name.rsplit("-", maxsplit=1)[-1] != "apple":
            continue

        for source_metadata in sorted(lane_directory.rglob("*.module")):
            relative_path = source_metadata.relative_to(lane_directory)
            target_metadata = output_directory / relative_path
            metadata = json.loads(source_metadata.read_text(encoding="utf-8"))
            component_url = metadata.get("component", {}).get("url")
            if not component_url:
                continue

            shared_metadata = (target_metadata.parent / component_url).resolve()
            try:
                shared_metadata.relative_to(output_root)
            except ValueError as error:
                raise ValueError(
                    f"Shared module metadata is outside the merged repository: {shared_metadata}"
                ) from error

            shared_javadoc = shared_metadata.with_name(f"{shared_metadata.stem}-javadoc.jar")
            target_javadoc = target_metadata.with_name(f"{target_metadata.stem}-javadoc.jar")
            if target_javadoc.exists():
                continue
            if not shared_javadoc.is_file():
                raise FileNotFoundError(
                    f"Shared Javadoc archive not found for Apple publication: {shared_javadoc}"
                )
            shutil.copy2(shared_javadoc, target_javadoc)
            copied_archives += 1

    if copied_archives:
        print(f"Reused shared Dokka Javadoc for {copied_archives} Apple publication(s).")


def merge_lane_artifacts(lanes_directory, output_directory):
    lane_directories = sorted(path for path in lanes_directory.iterdir() if path.is_dir())
    if not lane_directories:
        raise ValueError(f"No lane artifacts found under {lanes_directory}")

    output_directory.mkdir(parents=True, exist_ok=True)
    for lane_directory in lane_directories:
        for source in sorted(path for path in lane_directory.rglob("*") if path.is_file()):
            if source.name == "maven-metadata-local.xml" or is_checksum(source):
                continue
            relative_path = source.relative_to(lane_directory)
            destination = output_directory / relative_path
            destination.parent.mkdir(parents=True, exist_ok=True)
            if not destination.exists():
                shutil.copy2(source, destination)
                continue

            if destination.read_bytes() == source.read_bytes():
                continue
            if destination.suffix == ".module":
                merge_module_metadata(destination, source)
            elif destination.name.endswith(ARCHIVE_SUFFIXES):
                merge_source_archive(destination, source)
            elif destination.name == "maven-metadata.xml":
                merge_maven_metadata(destination, source)
            else:
                raise ValueError(f"Conflicting published artifact: {relative_path}")

    for checksum in output_directory.rglob("*"):
        if checksum.is_file() and is_checksum(checksum):
            checksum.unlink()

    add_apple_javadoc_archives(lane_directories, output_directory)

    for artifact in (path for path in output_directory.rglob("*") if path.is_file()):
        if artifact.name.endswith(".asc"):
            continue
        content = artifact.read_bytes()
        for algorithm in ("md5", "sha1"):
            digest = hashlib.new(algorithm, content).hexdigest()
            Path(f"{artifact}.{algorithm}").write_text(digest + "\n", encoding="ascii")


if __name__ == "__main__":
    if len(sys.argv) != 3:
        raise SystemExit("Usage: merge-maven-artifacts.py <lane-artifacts-dir> <merged-artifacts-dir>")
    merge_lane_artifacts(Path(sys.argv[1]), Path(sys.argv[2]))
