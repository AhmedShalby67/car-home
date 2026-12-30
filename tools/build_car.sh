#!/bin/bash
# Makes assets/car from the 3D model, which is not in this repository (see README). Needs a Mac, cwebp and ffmpeg.
# Usage: tools/build_car.sh MODEL.usdz
set -euo pipefail
MODEL="$(cd "$(dirname "$1")" && pwd)/$(basename "$1")"; cd "$(dirname "$0")/.."
WORK=build/car; OUT=assets/car; rm -rf "$WORK"; mkdir -p "$WORK" "$OUT"
swiftc -O tools/render_car.swift -o "$WORK/render"
# From a turn to the right (nose right) to a turn to the left: Car.FRAMES pictures.
"$WORK/render" "$MODEL" "$WORK" 1232 924 $(seq -f %.1f -12 1.5 12) > "$OUT/spots.txt"
for ((i = 0; i < 17; i++)); do
    cwebp -quiet -q 82 -alpha_q 90 -resize 616 462 "$WORK/base_$i.png" -o "$OUT/base_$i.webp"
    ffmpeg -v error -y -i "$WORK/lit_$i.png" -i "$WORK/base_$i.png" -filter_complex "[0]format=gbrp[a];[1]format=gbrp[b];[a][b]blend=all_mode=subtract,format=gray" "$WORK/paint_$i.png"
    cwebp -quiet -q 82 -resize 616 462 "$WORK/paint_$i.png" -o "$OUT/paint_$i.webp"
done
