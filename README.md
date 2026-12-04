# Nangor Blast

Tugas Besar IF2010 Pemrograman Berorientasi Objek, K02 Kelompok J.

Nangor Blast adalah bomber game berbasis GUI yang dibuat dengan Java Swing. Pemain memilih karakter, lalu bermain di map Green Garden untuk mengalahkan semua Normal Enemy dan Boss Draco, kemudian mencapai exit sebelum timer habis.

<p>
  <img src=".github/screenshots/menu.png" alt="Main menu" width="32%">
  <img src=".github/screenshots/game.png" alt="Game" width="32%">
  <img src=".github/screenshots/how-to-play.png" alt="How to Play" width="32%">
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

### BX1 - Extra Power-Up

Empat Power-Up tambahan ikut masuk ke drop acak dari Destructible Block (30% pada NORMAL, lihat BX2), bersama lima Power-Up wajib.
Penjelasannya juga ada di halaman kedua How to Play (pilih **POWER-UP BONUS**).

| Power-Up | Efek |
|---|---|
| Shield | Menahan 1 kali damage, lalu hilang. Player tidak kehilangan nyawa dan tidak respawn. Bingkai cyan menandakan Shield aktif. |
| Pierce Bomb | Bisa diambil dua kali. Level 1: ledakan menembus block yang hancur dan terus menyebar sampai batas jangkauan. Level 2: ledakan menyebar sampai ujung map. Indestructible Block tetap menghentikan api, dan Reinforced Block tetap hanya hancur oleh Pumped Bomb. |
| Double Bomb | Satu tombol memasang dua bomb: di bawah kaki dan satu tile di depan sesuai arah hadap. Bomb kedua memakai slot kapasitas sendiri. |
| Diagonal Blast | Ledakan menyebar ke 8 arah (4 arah wajib ditambah 4 arah diagonal). |

Kemampuan Pierce Bomb dan Diagonal Blast "terkunci" saat bomb dipasang, sama seperti jenis bomb.

### BX2 - Difficulty Level

Setelah memilih mode di **START GAME**, pemain memilih tingkat kesulitan. NORMAL memakai nilai
persis dari spesifikasi wajib, jadi fitur wajib tetap berjalan sesuai aturan aslinya. Tingkat
kesulitan dipertahankan saat restart.

| Aspek | EASY | NORMAL | HARD |
|---|---|---|---|
| Kecepatan enemy | x0,75 | x1 | x1,5 |
| Jarak deteksi Chase Enemy | 2 tile | 3 tile | 5 tile |
| Cooldown serangan Draco | 7 detik | 5 detik | 3 detik |
| Timer awal (dari `timer.seconds`) | x1,5 | x1 | x0,75 |
| Peluang drop Power-Up | 45% | 30% | 20% |
| Pengali skor (enemy dan bonus menang) | x0,5 | x1 | x2 |
