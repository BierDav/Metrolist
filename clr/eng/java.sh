#!/usr/bin/env bash
# eng/java.sh <name> <arguments>: runs the JVM side of a suite with the class path that `gradle :<name>:classpath` wrote.
exec "$(dirname "$0")/isolated-java.sh" -cp "$(cat "$(dirname "$0")/../artifacts/$1-classpath.txt")" suite.MainKt "${@:2}"
