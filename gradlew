#!/usr/bin/env sh

# Trova la cartella del progetto
DIRNAME=`dirname "$0"`
if [ -z "$DIRNAME" ]; then
  DIRNAME="."
fi

# Trova il file jar di Gradle
CLASSPATH=$DIRNAME/gradle/wrapper/gradle-wrapper.jar

# Esegui Gradle con Java passando i parametri corretti
exec java -Xmx2048m -Xms512m -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
