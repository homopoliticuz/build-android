# build-android — Claude Code Skill

A Claude Code skill that autonomously builds complete native Android apps (`.apk`) from a plain-language description.

## What it does

- Researches the app domain before writing a single line of code
- Plans and executes a full multi-phase build using parallel sub-agents
- Produces production-quality **Kotlin + Jetpack Compose + Material 3** apps
- Handles Gradle bootstrapping, dependency resolution, and build verification
- Operates in **BYPASS MODE** — makes all architectural decisions autonomously, never asks questions

## Stack

- Kotlin · Jetpack Compose · Material 3
- Hilt (DI) · Navigation Compose · Room (if needed)
- MVVM + Clean Architecture

## Installation

Copy `SKILL.md` into your Claude Code skills directory:

```
~/.claude/skills/build-android/SKILL.md
```

## Usage

```
/build-android <describe the app you want>
```

**Example:**
```
/build-android A habit tracker with streaks, notifications, and dark mode support
```

The skill will research, plan, scaffold, implement, and build the app — delivering a working `.apk`.
