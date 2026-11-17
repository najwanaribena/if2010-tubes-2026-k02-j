# Nangor Blast - IF2010 Tugas Besar K02 Kelompok J
#
# Bisa dipakai di Linux, macOS, dan Windows (cmd, PowerShell, atau Git Bash).

ifeq ($(OS),Windows_NT)
    # Git Bash / MSYS menjalankan recipe dengan sh, jadi pakai skrip POSIX
    ifdef MSYSTEM
        MVN := ./mvnw
    else
        MVN := mvnw.cmd
    endif
else
    MVN := ./mvnw
endif

JAR := target/nangor-blast.jar
JAVA_OPTS ?=

.PHONY: all build compile run test clean help

all: build

build:
	$(MVN) -q -DskipTests package

compile:
	$(MVN) -q compile

$(JAR):
	$(MAKE) build

run: $(JAR)
	java $(JAVA_OPTS) -jar $(JAR)

test:
	$(MVN) -q test

# Menghapus target/ dan logs/ (lihat maven-clean-plugin di pom.xml)
clean:
	$(MVN) -q clean

help:
	@echo "make build    compile + package jadi $(JAR)"
	@echo "make run      jalankan game"
	@echo "make test     jalankan unit test"
	@echo "make clean    hapus hasil build dan log"
