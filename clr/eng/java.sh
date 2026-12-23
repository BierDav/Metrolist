#!/usr/bin/env bash
# eng/java.sh <name> <arguments>, only for run-tests.py, which isolates it: runs the JVM side of a suite with the class path that `gradle :<name>:classpath` wrote.
exec java -cp "$(cat "$(dirname "$0")/../artifacts/$1-classpath.txt")" suite.MainKt "${@:2}"
