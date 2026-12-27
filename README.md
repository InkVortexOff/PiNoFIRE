# PiNoFIRE

[![Paper](https://img.shields.io/badge/Paper-26.2-2f6fb3?style=flat-square)](https://papermc.io/)
![Minecraft](https://img.shields.io/badge/Minecraft-26.2-3fa34d?style=flat-square)
![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square)
![Version](https://img.shields.io/badge/version-1.2.0-blue?style=flat-square)

Плагин уборки огня для противодействия лагам. Периодически удаляет огонь в мире, не трогая вечный огонь на незерраке (кроме ручной очистки `all`), умеет исключать регионы и сообщать в чат о результатах.

[Скачать последний релиз](https://github.com/InkVortexOff/PiNoFIRE/releases/latest) · [Все релизы](https://github.com/InkVortexOff/PiNoFIRE/releases) · [Сообщить о проблеме](https://github.com/InkVortexOff/PiNoFIRE/issues)

## Возможности

- **Автоочистка** — раз в `interval-ticks` (72000) удаляет огонь и (по настройке) soul-fire.
- **Защита незеррака** — `skip-netherrack` не даёт трогать вечный огонь.
- **Исключённые зоны** — список `exclude-regions` (мир, x1, z1, x2, z2).
- **Спавн-чанки и границы по Y** — пропуск спавн-чанков, настройка `min-y`/`max-y`.
- **Ручная очистка** — `/pinofire clear [fire|all] [мир]`.
- **Плейсхолдеры** — `%pinofire_total_removed%` и `%pinofire_last_removed%`.
- **Логирование и уведомления** — файл, консоль, сообщение в чат после автоочистки.
- **Гибкие миры** — белый или чёрный список миров.

## Команды

| Команда | Описание |
| --- | --- |
| `/pinofire status` | Статус плагина (алиас: `pnf`) |
| `/pinofire clear [fire\|all] [мир]` | Запустить очистку вручную |
| `/pinofire reload` | Перезагрузить конфигурацию |

## Права

| Право | Назначение |
| --- | --- |
| `pinofire.use` | Базовый доступ к `/pinofire status` |
| `pinofire.clear` | Доступ к `/pinofire clear` |
| `pinofire.reload` | Доступ к `/pinofire reload` |
| `pinofire.admin` | Полный доступ (включает все права выше) |

## Установка

1. Скачайте `PiNoFIRE-1.2.0.jar` со страницы релизов.
2. Положите jar в папку `plugins/` сервера Paper.
3. Установите библиотеку [PiLib](https://github.com/InkVortexOff/PiLib).
4. Запустите сервер и настройте `plugins/PiNoFIRE/config.yml`.

## Конфигурация

```yaml
interval-ticks: 72000

clear-types:
  fire: true
  soul-fire: false

skip-netherrack: true
skip-spawn-chunks: true
min-y: -999
max-y: -999

exclude-regions:
  - world, 0, 0, 10, 10

notify-chat-on-autoclean: true
```

## Сборка из исходников

```bash
mvn clean package
```

Готовый jar появится в `target/PiNoFIRE-1.2.0.jar`. Перед сборкой установите `pi-lib` (`mvn install`).

## Автор

Разработано студией **InkVortexOff** — автор **f1xal**.

## Лицензия

MIT — см. файл [LICENSE](LICENSE).
