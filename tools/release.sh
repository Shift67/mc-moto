#!/usr/bin/env bash
# 編譯並把 jar 複製到 releases/
cd "$(dirname "$0")/.."
export JAVA_HOME="${JAVA17:-C:/Program Files/Eclipse Adoptium/jdk-17.0.21.10002-hotspot}"
attrib -R "build/*" //S //D 2>/dev/null # 雲端同步會把資料夾設成唯讀，Gradle 會清不掉
./gradlew -q remapJar || exit 1
v=$(grep mod_version gradle.properties | cut -d= -f2)
mkdir -p releases && cp "build/libs/mcmotor-fabric-1.20.1-$v.jar" releases/ && ls -l "releases/mcmotor-fabric-1.20.1-$v.jar"
