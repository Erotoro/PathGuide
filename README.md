<div align="center">

# 🧭 PathGuide

**Landmarks, compass navigation, and clean SMP-friendly guidance.**

A lightweight Paper/Spigot/Folia plugin for landmark-based navigation: create points, share them with players, navigate by compass + action bar, and manage everything through `/path` and `/pathadmin`.

[![Platform](https://img.shields.io/badge/platform-Paper%20%7C%20Spigot%20%7C%20Folia-brightgreen?style=flat-square)](https://papermc.io/)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21%2B-red?style=flat-square)](#)
[![Java](https://img.shields.io/badge/Java-21%2B-orange?style=flat-square)](https://adoptium.net/)
[![Tests](https://img.shields.io/badge/tests-112%20passing-success?style=flat-square)](#)

[Features](#features) · [How It Works](#how-it-works) · [Configuration](#configuration) · [Commands & Permissions](#commands--permissions) · [Installation](#installation)

</div>

---

## Features

### Landmark system
- **Create landmarks** via `/path create <name> [description]` and `[Landmark]` signs
- **Visibility model** with `PUBLIC` and `PRIVATE` landmarks
- **Ownership-aware actions**: remove, rename, privacy change for own landmarks
- **Single-word name policy** with configurable validation rules
- **Paged listing** via `/path list [page]` with hover/click support

### Navigation
- **Find by landmark** using `/path find <name>`
- **Coordinate routing** with `/path goto <x> <z>`
- **Death-point routing** with `/path death`
- **Stop active route** with `/path stop`
- **Compass + action bar guidance** with configurable update interval and arrival radius

### Admin & operations
- **Atomic reload flow** through `/pathadmin reload`
- **Update status command** via `/pathadmin updates`
- **Landmark inspection/removal** via `/pathadmin inspect` and `/pathadmin remove`
- **Localization support** for `en`, `ru`, `ua`
- **SQLite storage** (default) with schema and constraints
- **Folia-ready scheduling** (`folia-supported: true`)

---

## How It Works

```text
Player runs /path find <name> (or goto/death)
    │
    ├─ Permission check for subcommand
    │
    ├─ Landmark/target resolution
    │       └─ Access checks (public + own private)
    │
    ├─ Navigation session starts
    │       └─ Session source: LANDMARK / GOTO / DEATH
    │
    ├─ Periodic updates:
    │       ├─ World and target validation
    │       ├─ Distance + direction calculation
    │       ├─ Compass target update
    │       └─ Action bar message render
    │
    └─ Session ends on:
            ├─ arrival
            ├─ manual stop
            ├─ target removal
            └─ player disconnect
```

---

## Configuration

<details>
<summary><b>config.yml — reference (current defaults)</b></summary>

```yaml
general:
  locale: en
  chat-prefix-enabled: true
  update-notifications-enabled: true

storage:
  type: SQLITE
  sqlite:
    file: pathguide.db
  mysql:
    host: 127.0.0.1
    port: 3306
    database: pathguide
    username: change-me
    password: change-me
    table-prefix: pg_

landmarks:
  creation:
    command-creation-enabled: true
    sign-registration-enabled: true
    permission-based-limits: false
    max-landmarks-per-player: 100
    private-landmarks-enabled: true
    command-default-visibility: PRIVATE
    sign-default-visibility: PUBLIC

  uniqueness:
    public-global-unique: true
    private-per-owner-unique: true

  naming:
    min-length: 3
    max-length: 32
    max-words: 1
    max-word-length: 16
    allowed-characters: "^[a-zA-Z0-9 _\\-']+$"

  normalization:
    strip-symbols-for-comparison: true

  signs:
    header:
      - "[Landmark]"

  listing:
    page-size: 10
    public-first: true
    clickable-list-enabled: true
    hover-details-enabled: true
    hover-show-coordinates: true
    hover-show-owner: true

  markers:
    unregister-on-marker-break: true

  worlds:
    blocked-for-creation: []
    blocked-for-navigation-target: []

navigation:
  compass-enabled: true
  action-bar-enabled: true
  update-interval-ticks: 20
  arrival-radius: 6.0
  stop-on-world-change: true
  current-world-only: true
  stop-if-target-world-unavailable: true

performance:
  cache-landmark-lookups: true
  cache-update-check-results: true
```

</details>

---

## Commands & Permissions

| Command | Permission | Default | Description |
|---|---|---|---|
| `/path find <name>` | `pathguide.find` | true | Start landmark navigation |
| `/path stop` | `pathguide.find` | true | Stop active navigation |
| `/path list [page]` | `pathguide.list` | true | List accessible landmarks |
| `/path info <name>` | `pathguide.info` | true | Show landmark details |
| `/path goto <x> <z>` | `pathguide.goto` | false | Start coordinate navigation |
| `/path death` | `pathguide.death` | false | Navigate to last death location |
| `/path create <name> [description]` | `pathguide.create` | false | Create landmark |
| `/path remove <name>` | `pathguide.remove.own` | false | Remove own landmark |
| `/path rename <old> <new>` | `pathguide.rename.own` | false | Rename own landmark |
| `/path privacy <name> <public/private>` | `pathguide.privacy.own` | false | Change own landmark visibility |
| `/path share <name> <player>` | `pathguide.share` | false | Share landmark with player |
| `/pathadmin reload` | `pathguide.admin` | op | Reload plugin services |
| `/pathadmin remove <name>` | `pathguide.admin` | op | Remove landmark as admin |
| `/pathadmin inspect <name>` | `pathguide.admin` | op | Inspect duplicates/ownership |
| `/pathadmin updates` | `pathguide.admin.update` | op | Show update status |

---

## Installation

1. Build or download the plugin jar.
2. Place it into your server `plugins/` folder.
3. Start/restart the server.
4. Configure `plugins/PathGuide/config.yml`.
5. Apply changes with `/pathadmin reload`.

---

## Localization

PathGuide includes built-in translations for **English**, **Russian**, and **Ukrainian** (`en`, `ru`, `ua`).

---

<div align="center">

---

# 🧭 PathGuide

**Ориентиры, навигация по компасу и аккуратный SMP-friendly UX.**

Лёгкий плагин для Paper/Spigot/Folia: создавайте ориентиры, делитесь ими с игроками, ведите маршрут через компас и action bar, управляйте всем через `/path` и `/pathadmin`.

</div>

---

## Возможности

### Ориентиры
- **Создание ориентиров** через `/path create` и таблички `[Landmark]`
- **Приватные и публичные точки** (`PRIVATE` / `PUBLIC`)
- **Владение и управление**: удаление, переименование, смена видимости своих ориентиров
- **Проверка имени** (длина, слова, допустимые символы)
- **Постраничный список** `/path list` с hover/click отображением

### Навигация
- **По имени ориентира**: `/path find <name>`
- **По координатам**: `/path goto <x> <z>`
- **К месту смерти**: `/path death`
- **Остановка маршрута**: `/path stop`
- **Компас + action bar** с настраиваемым интервалом и радиусом прибытия

### Администрирование
- **Горячая перезагрузка**: `/pathadmin reload`
- **Статус обновлений**: `/pathadmin updates`
- **Админ-удаление/инспекция**: `/pathadmin remove`, `/pathadmin inspect`
- **Локализация**: `en`, `ru`, `ua`
- **SQLite-хранилище** по умолчанию
- **Поддержка Folia** в планировщике задач

---

## Команды и права

| Команда | Право | По умолчанию | Описание |
|---|---|---|---|
| `/path find <name>` | `pathguide.find` | true | Запуск навигации к ориентиру |
| `/path stop` | `pathguide.find` | true | Остановить навигацию |
| `/path list [page]` | `pathguide.list` | true | Список доступных ориентиров |
| `/path info <name>` | `pathguide.info` | true | Детали ориентира |
| `/path goto <x> <z>` | `pathguide.goto` | false | Навигация по координатам |
| `/path death` | `pathguide.death` | false | Навигация к последней смерти |
| `/path create <name> [description]` | `pathguide.create` | false | Создать ориентир |
| `/path remove <name>` | `pathguide.remove.own` | false | Удалить свой ориентир |
| `/path rename <old> <new>` | `pathguide.rename.own` | false | Переименовать свой ориентир |
| `/path privacy <name> <public/private>` | `pathguide.privacy.own` | false | Изменить видимость своего ориентира |
| `/path share <name> <player>` | `pathguide.share` | false | Поделиться ориентиром |
| `/pathadmin reload` | `pathguide.admin` | op | Перезагрузка сервисов плагина |
| `/pathadmin remove <name>` | `pathguide.admin` | op | Админ-удаление ориентира |
| `/pathadmin inspect <name>` | `pathguide.admin` | op | Админ-инспекция ориентиров |
| `/pathadmin updates` | `pathguide.admin.update` | op | Статус обновлений |

---

## Установка

1. Скопируйте jar в папку `plugins/`.
2. Перезапустите сервер.
3. Настройте `plugins/PathGuide/config.yml`.
4. Применяйте изменения через `/pathadmin reload`.