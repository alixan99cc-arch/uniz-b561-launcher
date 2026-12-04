#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p inputs decoded output
for n in B561_Launcher WT_CarLauncher WT_NewLauncher; do
  test -s "inputs/$n.apk" || { echo "Missing inputs/$n.apk"; exit 1; }
done
sudo apt-get update
sudo apt-get install -y default-jre apktool unzip
for n in B561_Launcher WT_CarLauncher WT_NewLauncher; do
  apktool d -f "inputs/$n.apk" -o "decoded/$n"
done
apktool b decoded/B561_Launcher -o output/B561_baseline_unsigned.apk
printf '\nBaseline only: no 2026 design changes applied.\n'
