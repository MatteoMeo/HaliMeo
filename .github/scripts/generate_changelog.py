#!/usr/bin/env python3
"""Genera un changelog italiano leggibile usando commit e file realmente modificati."""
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


def italian_detail(detail: str) -> str:
    """Traduce le formule tecniche più comuni senza inventare funzionalità."""
    value = detail.strip().rstrip(" .")
    exact = {
        "modernize alpha releases, changelog and ci build cache":
            "il processo di pubblicazione Alpha, le note di rilascio e la cache di compilazione",
        "polish alpha package naming and updater compatibility":
            "i nomi dei pacchetti Alpha e la compatibilità con il sistema di aggiornamento",
        "improve performance": "le prestazioni",
        "build cache": "la cache di compilazione",
        "configuration cache": "la cache di configurazione",
        "updater compatibility": "la compatibilità con il sistema di aggiornamento",
        "release workflow": "il flusso di pubblicazione",
        "alpha releases": "le pubblicazioni Alpha",
        "error handling": "la gestione degli errori",
        "user interface": "l'interfaccia utente",
        "settings screen": "la schermata delle impostazioni",
        "theme center": "il Theme Center",
        "diary feed": "il feed del diario",
        "login screen": "la schermata di accesso",
        "android build": "la compilazione Android",
        "dependency updates": "le dipendenze del progetto",
    }
    low = value.lower()
    if low in exact:
        return exact[low]
    replacements = [
        (r"\b(alpha )?releases?\b", "pubblicazioni Alpha"),
        (r"\bchangelog\b", "note di rilascio"),
        (r"\bbuild cache\b", "cache di compilazione"),
        (r"\bconfiguration cache\b", "cache di configurazione"),
        (r"\bupdater\b", "sistema di aggiornamento"),
        (r"\bcompatibility\b", "compatibilità"),
        (r"\bperformance\b", "prestazioni"),
        (r"\bsettings\b", "impostazioni"),
        (r"\bscreen\b", "schermata"),
        (r"\bworkflow\b", "flusso di lavoro"),
        (r"\bdependencies\b", "dipendenze"),
        (r"\bpackage naming\b", "denominazione dei pacchetti"),
        (r"\bpackages\b", "pacchetti"),
        (r"\bandroid build\b", "compilazione Android"),
        (r"\bUI\b", "interfaccia"),
    ]
    for pattern, replacement in replacements:
        value = re.sub(pattern, replacement, value, flags=re.IGNORECASE)
    return value[:1].lower() + value[1:]


def classify(subject: str) -> tuple[str, str]:
    raw = re.sub(r"\s+", " ", subject).strip()
    match = re.match(
        r"^(feat|fix|perf|refactor|docs|build|chore|test)(?:\([^)]*\))?!?:\s*(.+)$",
        raw, re.IGNORECASE
    )
    kind, detail = (match.group(1).lower(), match.group(2)) if match else ("", raw)
    low = detail.lower()

    if low == "improve italian alpha release notes":
        return "⚙️ Interventi tecnici", "Migliorate le note di rilascio in italiano."

    if kind == "feat" or re.match(r"^(add|implement|introduce|create)\b", low):
        group, verb = "✨ Novità", "Aggiunta"
    elif kind == "fix" or re.match(r"^(fix|restore|prevent|avoid)\b", low):
        group, verb = "🛠 Correzioni", "Corretta"
    elif kind == "perf" or re.match(r"^(optimize|optimise|improve|speed up)\b", low):
        group, verb = "⚡ Miglioramenti", "Migliorata"
    elif kind == "refactor" or re.match(r"^(refactor|rework|reorganize|reorganise|modernize|modernise|polish)\b", low):
        group, verb = "⚙️ Interventi tecnici", "Rivisti"
    elif kind in ("docs", "build", "chore", "test") or re.match(r"^(update|remove|bump)\b", low):
        group, verb = "⚙️ Interventi tecnici", "Aggiornati"
    else:
        group, verb = "⚙️ Interventi tecnici", ""

    detail = re.sub(
        r"^(add|implement|introduce|create|fix|restore|prevent|avoid|optimize|optimise|improve|speed up|refactor|rework|reorganize|reorganise|modernize|modernise|polish|update|remove|bump)\s+",
        "", detail, flags=re.IGNORECASE
    )
    translated = italian_detail(detail)
    if verb and translated:
        item = f"{verb}: {translated}."
    else:
        # Se il messaggio è ambiguo, descrive l'area tecnica toccata invece di
        # pubblicare una frase inglese poco utile o attribuire funzioni inesistenti.
        item = f"Completato un intervento tecnico: {translated}." if translated else "Completato un intervento tecnico."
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
            groups["⚙️ Interventi tecnici"].append("Ottimizzati gli strumenti di compilazione e distribuzione.")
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
        "## Cosa cambia", ""
    ]
    for title, items in groups.items():
        if items:
            lines.extend([f"### {title}", ""])
            lines.extend(f"- {item}" for item in items[:6])
            lines.append("")
    lines.extend([
        "---", "", "## Installazione", "",
        f"- **Pacchetto:** `{apk_name}`",
        "- **Aggiornamento:** installa direttamente tramite HaliMeo Update.",
        "- **Verifica:** APK firmato con la chiave Alpha permanente e controllato prima della pubblicazione.",
        "", "> Versione Alpha: alcune modifiche potrebbero essere ancora in fase di verifica.", ""
    ])
    content = "\n".join(lines)
    with open("CHANGELOG.md", "w", encoding="utf-8", newline="\n") as out:
        out.write(content)
    print(content)


if __name__ == "__main__":
    main()
