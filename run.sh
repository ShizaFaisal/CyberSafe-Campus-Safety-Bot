#!/bin/bash
# Compile and run CyberSafe Campus (DSA Edition). Needs JDK 17+.
mkdir -p out && javac -d out $(find src -name '*.java') && java -cp out cybersafe.Main
