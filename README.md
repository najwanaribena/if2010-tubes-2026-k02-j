# Nangor Blast

> Tugas Besar IF2010 Pemrograman Berorientasi Objek 2026 · **K02 Kelompok J** · Map Type **A: Green Garden** (Boss: Draco)

Nangor Blast adalah permainan bergaya *bomber* berbasis **CLI** yang ditulis dalam Java. Pemain mengendalikan **Deeper** untuk menjelajahi Green Garden, menghancurkan block dengan bomb, mengalahkan seluruh Normal Enemy dan Boss Draco, lalu mencapai pintu keluar sebelum waktu habis.

## Kebutuhan

| Kebutuhan | Versi |
|---|---|
| JDK | 21 atau lebih baru |
| GNU Make | apa saja |
| Maven | **tidak wajib**, sudah disediakan Maven Wrapper (`./mvnw`) |

Dependency (diunduh otomatis saat build): JLine 3 (input terminal real-time), SLF4J + Logback (logging), JUnit 5 (testing).

## Kompilasi dan Menjalankan

Jalankan semua perintah dari root repository.

```bash
make build     # compile + package -> target/nangor-blast.jar
make run       # jalankan game (mode sesuai config/game.properties)
make run-cli   # paksa mode CLI
make run-gui   # paksa mode GUI (bonus, belum tersedia)
make test      # jalankan unit test
make clean     # hapus hasil build dan log
```

Tanpa Make:

```bash
./mvnw package                        # Windows: mvnw.cmd package
java -jar target/nangor-blast.jar     # opsi: --cli | --gui | --config <path>
```

> Jalankan game di terminal asli (bukan *output panel* IDE) agar input keyboard real-time berfungsi.

### Catatan per sistem operasi

| OS | Terminal yang disarankan | Catatan |
|---|---|---|
| Linux | terminal bawaan | Siap pakai. |
| macOS | Terminal.app / iTerm2 | `make` tersedia setelah `xcode-select --install`. Mendukung Intel dan Apple Silicon. |
| Windows | **PowerShell / Windows Terminal** | `make` tidak tersedia secara bawaan. Install dengan `winget install ezwinports.make` atau `choco install make`, atau langsung pakai `mvnw.cmd package` lalu `java -jar target\nangor-blast.jar`. |

> **Windows: jangan jalankan game dari Git Bash.** Terminal mintty di Git Bash tidak mendukung mode input real-time JLine. Kalau terpaksa, gunakan `winpty java -jar target/nangor-blast.jar`. Untuk build (`make build`) Git Bash tetap boleh dipakai.

Log program ditulis ke `logs/nangor-blast.log`, bukan ke layar. Untuk memantau sambil bermain, buka terminal lain dan jalankan `tail -f logs/nangor-blast.log`.

## Kontrol

| Tombol | Aksi |
|---|---|
| `W` `A` `S` `D` | Bergerak |
| `Space` / `B` | Pasang bomb |
| `E` | Ganti jenis bomb: Normal ↔ Pumped (↔ Remote setelah mendapat Remote Detonator) |
| `Q` | Ledakkan semua Remote Bomb |
| `P` | Pause |

## Konfigurasi

`config/game.properties`:

| Key | Default | Keterangan |
|---|---|---|
| `ui.mode` | `cli` | `cli` atau `gui` |
| `map.file` | `maps/map_a.txt` | File map, relatif terhadap `config/` |
| `tick.ms` | `100` | Durasi satu tick game loop |
| `timer.seconds` | `300` | Timer awal permainan |
| `player.count` | `1` | `2` untuk bonus Local Multiplayer |

## Struktur Repository

```
├── config/                  konfigurasi dan file map
├── doc/                     dokumen (PDF)
├── src/main/java/nangorblast/
│   ├── Main.java
│   ├── model/               logika permainan (TANPA print ke layar)
│   │   ├── entity/          Entity, Position, Direction, Tickable
│   │   ├── player/  bomb/  enemy/  block/  powerup/  map/
│   │   ├── event/           GameEvent, GameEventBus (Observer)
│   │   └── game/            GameContext, GameState
│   ├── controller/          GameController (alur menu dan game loop)
│   ├── view/                GameView, InputSource, Command, UIFactory
│   │   ├── cli/             ConsoleView, JLineInput, KeyBindings
│   │   └── gui/             (bonus B01)
│   └── util/                GameConfig, exception
├── src/test/java/           unit test
├── Makefile
└── pom.xml
```

Arsitektur menggunakan **MVC**. Model dan controller dipakai bersama oleh mode CLI dan GUI. Yang berbeda hanya implementasi `GameView` dan `InputSource`, yang dipilih oleh `UIFactory` berdasarkan `ui.mode`.

### Konvensi Tim

1. **Tidak ada `System.out` di package `model`.** Tampilan adalah urusan `view`. Untuk debug, gunakan logger SLF4J.
2. **Waktu dihitung dalam tick**, bukan `Thread.sleep`. Contoh: fuse bomb disimpan sebagai jumlah tick. Konversi dari detik: `detik * config.ticksPerSecond()`.
3. **Akses `GameContext` selalu lewat lock**: `context.write(() -> ...)` untuk mengubah, `context.read(() -> ...)` untuk membaca.
4. **Komunikasi antar-fitur lewat event.** Contoh: enemy mati, lalu `publish(new GameEvent.EnemyDefeated(enemy))`. Skor dan pengecekan WIN men-subscribe event tersebut.
5. **Git workflow**: `main` (rilis) ← `dev` (integrasi) ← `feature/<nama-fitur>`. Merge ke `dev` lewat Pull Request.

## Pembagian Tugas

| NIM | Nama | Tugas |
|---|---|---|
| 18225028 | Rafif Muhammad Ransi Anargya | K2_J_ClassDiagram · F05.2 Normal Enemy · F05.3 Boss Draco |
| 18225086 | Najwan Aribena Pratama | Setup repo, Makefile, README · F00 Inisialisasi & Restart · F08 Score · F09 Game Flow |
| 18225090 | Aryangga Fadillah Arham | Layout Map A di config · F00.3 Validasi Map · F04 Block · F06 Power-Up · F07 Map |
| 18225096 | Jennifer Victoria G. | K2_J_PembagianTugas · F01 Player · F02 Bomb · F03 Explosion |

## Daftar Fitur

Status: ✅ selesai · 🚧 dikerjakan · ⬜ belum

| Kode | Fitur | Status |
|---|---|---|
| F00 | Inisialisasi permainan dan restart | ⬜ |
| F00.3 | Validasi map | ⬜ |
| F01 | Player | ⬜ |
| F02 | Bomb (Normal, Pumped, Remote) | ⬜ |
| F03 | Explosion | ⬜ |
| F04 | Block (Indestructible, Destructible, Reinforced) | ⬜ |
| F05.2 | Normal Enemy | ⬜ |
| F05.3 | Boss Draco | ⬜ |
| F06 | Power-Up | ⬜ |
| F07 | Map A: Green Garden | ⬜ |
| F08 | Score | ⬜ |
| F09 | Game flow: menu, game loop, pause, game over | 🚧 menu utama |

### Bonus

| Kode | Fitur | Status |
|---|---|---|
| B01 | GUI | ⬜ (arsitektur sudah disiapkan) |
| B02 | Bomb Kick | ⬜ |
| B03 | Map Maker | ⬜ |
| B04 | Local Multiplayer | ⬜ (arsitektur sudah disiapkan) |
| B05 | Design Pattern | 🚧 Factory (`UIFactory`), Observer (`GameEventBus`) |
