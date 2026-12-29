#!/usr/bin/env bash
# 編譯並把 jar 複製到 releases/
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA17:-C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot}"
./gradlew -q remapJar || exit 1
v=$(grep mod_version gradle.properties | cut -d= -f2)
mkdir -p releases && cp "build/libs/yoyo-moto-$v.jar" releases/ && ls -l "releases/yoyo-moto-$v.jar"
