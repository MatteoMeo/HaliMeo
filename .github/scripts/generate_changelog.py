#!/usr/bin/env python3
"""Genera note di rilascio italiane, brevi e verificabili, dal confronto Git."""
from __future__ import annotations

import os
import re
import subprocess
from collections import OrderedDict
from datetime import datetime


def git(*args: str) -> str:
    return subprocess.check_output(["git", *args], text=True, stderr=subprocess.DEVNULL).strip()


def valid_commit(revision: str) -> bool:
    if not revision:
        return False
    return subprocess.run(
        ["git", "cat-file", "-e", f"{revision}^{{commit}}"],
        stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL
    ).returncode == 0


def choose_base(current: str, previous_build: str, before: str) -> str:
    # Il precedente APK riuscito è il riferimento più affidabile.
    if previous_build and previous_build != current and valid_commit(previous_build):
        if subprocess.run(
            ["git", "merge-base", "--is-ancestor", previous_build, current],
            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL
        ).returncode == 0:
            return previous_build
        try:
            return git("merge-base", previous_build, current)
        except subprocess.CalledProcessError:
            pass
    if before and before != "0" * 40 and valid_commit(before):
        return before
    try:
        return git("rev-parse", f"{current}^")
    except subprocess.CalledProcessError:
        return current


def classify(subject: str) -> tuple[str, str]:
    raw = re.sub(r"\s+", " ", subject).strip()
    match = re.match(
        r"^(feat|fix|perf|refactor|docs|build|chore|test)(?:\([^)]*\))?!?:\s*(.+)$",
        raw, re.IGNORECASE
    )
    kind, detail = (match.group(1).lower(), match.group(2)) if match else ("", raw)
    low = detail.lower()
    if kind == "feat" or low.startswith(("add ", "implement ", "introduce ", "create ")):
        group, verb = "✨ Novità", "Aggiunto"
    elif kind == "fix" or low.startswith(("fix ", "restore ", "prevent ", "avoid ")):
        group, verb = "🛠 Correzioni", "Corretto"
    elif kind == "perf" or low.startswith(("optimize ", "optimise ", "improve performance", "speed up ")):
        group, verb = "⚡ Miglioramenti", "Ottimizzato"
    elif kind == "refactor" or low.startswith(("refactor ", "rework ", "reorganize ", "reorganise ")):
        group, verb = "⚙️ Interventi tecnici", "Riorganizzato"
    elif kind in ("docs", "build", "chore", "test") or low.startswith(("update ", "remove ", "bump ")):
        group, verb = "⚙️ Interventi tecnici", "Aggiornato"
    else:
        group, verb = "⚙️ Interventi tecnici", ""
    detail = re.sub(
        r"^(add|implement|introduce|create|fix|restore|prevent|avoid|optimize|optimise|improve performance|speed up|refactor|rework|reorganize|reorganise|update|remove|bump)\s+",
        "", detail, flags=re.IGNORECASE
    ).rstrip(" .")
    if verb and detail:
        item = f"{verb}: {detail[:1].lower() + detail[1:]}."
    else:
        # I messaggi non riconosciuti restano fedeli al commit: niente contenuti inventati.
        item = raw[:1].upper() + raw[1:]
        if item and item[-1] not in ".!?":
            item += "."
    return group, item


def main() -> None:
    current = os.environ["CURRENT_SHA"]
    version = os.environ["VERSION_NAME"]
    build = os.environ["BUILD_NUMBER"]
    channel = os.getenv("RELEASE_CHANNEL", "Alpha")
    base = choose_base(current, os.getenv("PREVIOUS_BUILD_SHA", "").strip(), os.getenv("BEFORE_SHA", ""))
    subjects = git("log", "--no-merges", "--reverse", "--format=%s", f"{base}..{current}").splitlines() if base != current else []
    changed = git("diff", "--name-only", f"{base}..{current}").splitlines() if base != current else []

    groups: OrderedDict[str, list[str]] = OrderedDict(
        (name, []) for name in ("✨ Novità", "⚡ Miglioramenti", "🛠 Correzioni", "⚙️ Interventi tecnici")
    )
    seen: set[str] = set()
    for subject in subjects:
        group, item = classify(subject)
        if item.casefold() not in seen:
            groups[group].append(item)
            seen.add(item.casefold())

    if not any(groups.values()) and changed:
        if any(path.startswith("app/") for path in changed):
            groups["⚙️ Interventi tecnici"].append("Aggiornati componenti interni dell'app Android.")
        if any(path.startswith((".github/", "gradle/")) or path.endswith((".gradle", ".gradle.kts")) for path in changed):
            groups["⚙️ Interventi tecnici"].append("Aggiornati gli strumenti di compilazione e distribuzione.")
        if any(path.startswith("server/") for path in changed):
            groups["⚙️ Interventi tecnici"].append("Aggiornati i componenti del servizio HaliMeo.")
        if any(path.startswith("docs/") for path in changed):
            groups["⚙️ Interventi tecnici"].append("Aggiornata la documentazione.")

    if not any(groups.values()):
        groups["⚙️ Interventi tecnici"].append("Nessuna modifica funzionale distinta dalle attività di manutenzione.")

    date = datetime.now().astimezone().strftime("%d/%m/%Y")
    apk_name = f"HaliMeo-{version}-build{build}.apk"
    lines = [
        f"# HaliMeo {version}", "",
        f"**Canale:** {channel}  ·  **Build:** {build}  ·  **Data:** {date}", "",
        "## Novità di questa versione", ""
    ]
    for title, items in groups.items():
        if items:
            lines.extend([f"### {title}", ""])
            lines.extend(f"- {item}" for item in items[:6])
            lines.append("")
    lines.extend([
        "---", "", "## Download", "",
        f"- **APK:** [{apk_name}]({apk_name})",
        "- **Installazione:** aggiornamento diretto tramite HaliMeo Update.",
        "- **Integrità:** firma Alpha verificata prima della pubblicazione; GitHub espone il digest SHA-256 dell'APK.",
        "", "> Versione Alpha: può includere modifiche in fase di verifica.", ""
    ])
    content = "\n".join(lines)
    with open("CHANGELOG.md", "w", encoding="utf-8", newline="\n") as out:
        out.write(content)
    print(content)


if __name__ == "__main__":
    main()
