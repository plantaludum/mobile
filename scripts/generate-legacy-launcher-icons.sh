#!/usr/bin/env bash
# Render the launcher PNG icons of Android 7.0 and 7.1, which have no adaptive icon, from the
# two layers of the adaptive icon.
#
#   generate-legacy-launcher-icons.sh <foreground.svg> <background.svg>
#
# The two files are the Figma exports "Android / Adaptive Foreground" and
# "Android / Adaptive Background". Needs rsvg-convert and ImageMagick.

set -euo pipefail

[[ $# -eq 2 ]] || { sed -n '2,8p' "$0" | sed 's/^# \{0,1\}//'; exit 1; }
foreground="$1"
background="$2"
res="$(cd "$(dirname "$0")/.." && pwd)/androidApp/src/main/res"
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT

# A launcher mask shows the 72 dp centre of the 108 dp layers. Cropping to that centre gives
# the flower the same size in its shape as under an adaptive mask.
layers=1296
visible=864
rsvg-convert -w "$layers" -h "$layers" "$background" -o "$work/background.png"
rsvg-convert -w "$layers" -h "$layers" "$foreground" -o "$work/foreground.png"
magick "$work/background.png" "$work/foreground.png" -composite \
  -gravity center -crop "${visible}x${visible}+0+0" +repage "$work/icon.png"

corner=$((visible / 6))
magick -size "${visible}x${visible}" xc:black -fill white \
  -draw "roundrectangle 0,0 $((visible - 1)),$((visible - 1)) $corner,$corner" "$work/square-mask.png"
magick -size "${visible}x${visible}" xc:black -fill white \
  -draw "circle $((visible / 2)),$((visible / 2)) $((visible / 2)),0" "$work/round-mask.png"

for density in mdpi:48 hdpi:72 xhdpi:96 xxhdpi:144 xxxhdpi:192; do
  name="${density%%:*}"
  size="${density##*:}"
  # The shape leaves 1/24 of the icon free on each side, as the legacy icon grid asks.
  shape=$((size * 11 / 12))
  for variant in square:ic_launcher round:ic_launcher_round; do
    magick "$work/icon.png" "$work/${variant%%:*}-mask.png" -alpha off -compose CopyOpacity -composite \
      -resize "${shape}x${shape}" -background none -gravity center -compose Over -extent "${size}x${size}" \
      -strip "$res/mipmap-$name/${variant##*:}.png"
  done
done
