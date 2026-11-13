# Nangor Blast - IF2010 Tugas Besar K02 Kelompok J
#
# Bisa dipakai di Linux, macOS, dan Windows (make dari PowerShell/cmd).

ifeq ($(OS),Windows_NT)
    MVN := mvnw.cmd
else
    MVN := ./mvnw
endif

JAR := target/nangor-blast.jar
JAVA_OPTS ?=

.PHONY: all build compile run run-cli run-gui test clean help

all: build

build:
	$(MVN) -q -DskipTests package

compile:
	$(MVN) -q compile

$(JAR):
	$(MAKE) build

# Dijalankan lewat `java -jar` (bukan mvn exec) supaya terminal tersambung
# langsung ke game dan JLine bisa membaca tombol secara real-time.
run: $(JAR)
	java $(JAVA_OPTS) -jar $(JAR)

run-cli: $(JAR)
	java $(JAVA_OPTS) -jar $(JAR) --cli

run-gui: $(JAR)
	java $(JAVA_OPTS) -jar $(JAR) --gui

test:
	$(MVN) -q test

# Menghapus target/ dan logs/ (lihat maven-clean-plugin di pom.xml)
clean:
	$(MVN) -q clean

help:
	@echo "make build    compile + package jadi $(JAR)"
	@echo "make run      jalankan game (mode sesuai config/game.properties)"
	@echo "make run-cli  paksa mode CLI"
	@echo "make run-gui  paksa mode GUI"
	@echo "make test     jalankan unit test"
	@echo "make clean    hapus hasil build dan log"
