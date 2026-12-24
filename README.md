# KinoHub TV

Медиа-каталог и видеоплеер для Android TV в стиле **Seena / Zona** с поддержкой пульта (D-Pad), встроенным плеером **ExoPlayer (Media3)**, избранным, историей («Продолжить просмотр»), поддержкой внешних плееров (VLC / Just Player / MX Player), а также импортом **M3U/M3U8 плейлистов** и **JSON-каталогов**.

## Сборка APK через GitHub Actions
1. Загрузите все файлы репозитория на GitHub (убедитесь, что `.github/workflows/build.yml` тоже на месте).
2. Откройте вкладку **Actions** → дождитесь завершения сборки **Build KinoHub TV APK**.
3. Скачайте готовый `app-debug.apk` из раздела **Artifacts**.

## Подключение своих источников
В разделе **Источники** можно подключить:
- **Плейлист IPTV (.m3u / .m3u8)** — поддерживаются `tvg-logo`, `group-title`, названия и прямые потоки.
- **Прямую ссылку на видео** — любой `http/https` поток (MP4, MKV, M3U8).
- **Свой JSON-каталог** (например, с домашнего NAS или GitHub Raw):

```json
[
  {
    "id": "my_movie_1",
    "title": "Мой фильм",
    "type": "movie",
    "year": 2026,
    "rating": 8.4,
    "genre": "Фантастика",
    "country": "США",
    "duration": "1 ч 45 мин",
    "quality": "FHD",
    "description": "Описание фильма.",
    "posterUrl": "https://example.com/poster.jpg",
    "streamUrl": "https://example.com/video.mp4"
  },
  {
    "id": "my_series_1",
    "title": "Мой сериал",
    "type": "series",
    "year": 2026,
    "rating": 8.8,
    "genre": "Драма",
    "description": "Описание сериала.",
    "episodes": [
      { "number": 1, "title": "Пилот", "streamUrl": "https://example.com/s1e1.m3u8" },
      { "number": 2, "title": "Серия 2", "streamUrl": "https://example.com/s1e2.m3u8" }
    ]
  }
]
```
