# Sound credits

All recordings are public domain or CC0, so attribution is optional. They were trimmed, filtered,
level-matched and cross-faded into seamless loops (`app/src/main/res/raw/`).

| File | Recording | By | Licence | Section used |
|---|---|---|---|---|
| `ambient_rain.ogg` | [Light Rain Distant Thunder July 5th 2016](https://commons.wikimedia.org/wiki/File:Light_Rain_Distant_Thunder_July_5th_2016.wav) | kvgarlic | CC0 | 0:36-1:46 |
| `ambient_thunder.ogg` | [Thunderstorm after hot summer day, 01 of 04](https://commons.wikimedia.org/wiki/File:Thunderstorm_after_hot_summer_day_17_minutes_01_of_04.ogg) | stephan (PDSounds) | Public domain | 2:18-3:52 |
| `ambient_fire.ogg` | [Campfire 01](https://archive.org/details/soundica-fs-729395-campfire-01) | HECKFRICKER | CC0 | 0:02-1:12 |
| `ambient_forest.ogg` | [Forest ambience](https://commons.wikimedia.org/wiki/File:20090610_0_ambience.ogg) | nille (PDSounds) | Public domain | 0:00-0:56 |
| `ambient_waves.ogg` | [Waves, Lake Ontario](https://commons.wikimedia.org/wiki/File:Waves.ogg) | Dsw4 | Public domain | 0:05-1:35 |
| `ambient_stream.ogg` | [Forest lawn creek](https://commons.wikimedia.org/wiki/File:Forest_lawn_creek.ogg) | Dsw4 | Public domain | 1:06-2:06 and 1:58-2:58, blended |
| `ambient_night.ogg` | [Crickets at night, Jiutepec](https://archive.org/details/aporee_61682_70939) | Josue Amador | Public domain mark | 0:04-1:04 |

Each file continues 1.5 s past its loop point. The exact loop lengths are in `SoundLoopStore.kt`;
if a recording is replaced, update its length there and raise `CACHE_VERSION`.
