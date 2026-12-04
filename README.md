# Nangor Blast

Tugas Besar IF2010 Pemrograman Berorientasi Objek, K02 Kelompok J.

Nangor Blast adalah bomber game berbasis GUI yang dibuat dengan Java Swing. Pemain memilih karakter, lalu bermain di map Green Garden untuk mengalahkan semua Normal Enemy dan Boss Draco, kemudian mencapai exit sebelum timer habis.

<p>
  <img src=".github/screenshots/menu.png" alt="Main menu" width="49%">
  <img src=".github/screenshots/game.png" alt="Game" width="49%">
</p>
<p>
  <img src=".github/screenshots/coop.png" alt="Co-op" width="49%">
  <img src=".github/screenshots/map-maker.png" alt="Map Maker" width="49%">
</p>

## Requirements

- JDK 21
- Make

Cek apakah sudah terinstall:

```bash
java --version
javac --version
make --version
```

## Build

```bash
make build
```

## Run

```bash
make run
```

## Controls

| Action | Player 1 | Player 2 |
|---|---|---|
| Move | W A S D | Arrow keys |
| Kick bomb | Walk into it | Walk into it |
| Place bomb | Space / B | Enter |
| Switch bomb type | E | Right Shift |
| Detonate Remote Bomb | Q | Right Ctrl / Period |
| Pause | P / Esc | P / Esc |
| Mute / unmute | M | M |

## Pembagian Tugas

| NIM | Nama | Fitur |
|---|---|---|
| 18225028 | Rafif Muhammad Ransi Anargya | F05.2, F05.3, B04, BX1, BX2 |
| 18225086 | Najwan Aribena Pratama | F00, F08, F09, B01, B05, BX6, BX7 |
| 18225090 | Aryangga Fadillah Arham | F00.3, F04, F06, F07, B03, BX4 |
| 18225096 | Jennifer Victoria G. | F01, F02, F03, B02, BX3, BX5 |

## Features

| Code | Feature | Status |
|---|---|---|
| F00 | Initialization & Restart | Done |
| F00.3 | Map Validation | Done |
| F01 | Player | Done |
| F02 | Bomb | Done |
| F03 | Explosion | Done |
| F04 | Block | Done |
| F05 | Enemy | Done |
| F06 | Power-Up | Done |
| F07 | Map | Done |
| F08 | Score | Done |
| F09 | Game Flow | Done |
| B01 | GUI | Done |
| B02 | Bomb Kick | Done |
| B03 | Map Maker | Done |
| B04 | Local Multiplayer | Done |
| B05 | Design Pattern | Done |
| BX1 | Extra Power-Up | Done |
| BX2 | Difficulty Level | Done |
| BX3 | Character Select | Done |
| BX4 | Leaderboard | Done |
| BX5 | Easter Egg | Done |
| BX6 | Achievement | Done |
| BX7 | Sound Effect | Done |
