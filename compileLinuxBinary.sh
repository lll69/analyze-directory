#!/bin/sh
set -eu
mkdir -p build
BUILD_DIR="$PWD/build"
cd analyze-directory-android/app/src/main/jni/
g++ -o "$BUILD_DIR/analyze" analyze.cpp
echo Built "$BUILD_DIR/analyze"
