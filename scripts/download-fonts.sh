#!/usr/bin/env bash
# Descarga tipografías abiertas (licencias OFL / Apache 2.0) de Google Fonts a app/src/main/assets/fonts.
# Es OPCIONAL: si una descarga falla se omite y la app compila igual.
# Cada .ttf que haya en esa carpeta aparece solo en la pestaña "Fuente" de la app.
set -u
DEST="app/src/main/assets/fonts"
BASE="https://raw.githubusercontent.com/google/fonts/main"
mkdir -p "$DEST"

# formato:  ruta-en-el-repo : nombre-final.ttf
FONTS=(
  "orbitron/Orbitron%5Bwght%5D.ttf:Orbitron.ttf"
  "pressstart2p/PressStart2P-Regular.ttf:Press Start 2P.ttf"
  "vt323/VT323-Regular.ttf:VT323.ttf"
  "sharetechmono/ShareTechMono-Regular.ttf:Share Tech Mono.ttf"
  "bebasneue/BebasNeue-Regular.ttf:Bebas Neue.ttf"
  "anton/Anton-Regular.ttf:Anton.ttf"
  "oswald/Oswald%5Bwght%5D.ttf:Oswald.ttf"
  "staatliches/Staatliches-Regular.ttf:Staatliches.ttf"
  "bungee/Bungee-Regular.ttf:Bungee.ttf"
  "blackopsone/BlackOpsOne-Regular.ttf:Black Ops One.ttf"
  "audiowide/Audiowide-Regular.ttf:Audiowide.ttf"
  "righteous/Righteous-Regular.ttf:Righteous.ttf"
  "syncopate/Syncopate-Regular.ttf:Syncopate.ttf"
  "nixieone/NixieOne-Regular.ttf:Nixie One.ttf"
  "majormonodisplay/MajorMonoDisplay-Regular.ttf:Major Mono Display.ttf"
  "silkscreen/Silkscreen-Regular.ttf:Silkscreen.ttf"
  "monoton/Monoton-Regular.ttf:Monoton.ttf"
  "specialelite/SpecialElite-Regular.ttf:Special Elite.ttf"
  "courierprime/CourierPrime-Regular.ttf:Courier Prime.ttf"
  "cutivemono/CutiveMono-Regular.ttf:Cutive Mono.ttf"
  "ibmplexmono/IBMPlexMono-Regular.ttf:IBM Plex Mono.ttf"
  "playfairdisplay/PlayfairDisplay%5Bwght%5D.ttf:Playfair Display.ttf"
  "pacifico/Pacifico-Regular.ttf:Pacifico.ttf"
  "lobster/Lobster-Regular.ttf:Lobster.ttf"
  "dancingscript/DancingScript%5Bwght%5D.ttf:Dancing Script.ttf"
  "caveat/Caveat%5Bwght%5D.ttf:Caveat.ttf"
  "shadowsintolight/ShadowsIntoLight.ttf:Shadows Into Light.ttf"
  "permanentmarker/PermanentMarker-Regular.ttf:Permanent Marker.ttf"
  "creepster/Creepster-Regular.ttf:Creepster.ttf"
)

ok=0
for entry in "${FONTS[@]}"; do
  path="${entry%%:*}"
  name="${entry##*:}"
  got=0
  for lic in ofl apache ufl; do
    if curl -fsSL --retry 2 --max-time 40 "$BASE/$lic/$path" -o "$DEST/$name" 2>/dev/null; then
      got=1
      break
    fi
  done
  if [ "$got" -eq 1 ]; then
    ok=$((ok + 1))
  else
    echo "omitida: $name"
    rm -f "$DEST/$name"
  fi
done
echo "Tipografías descargadas: $ok de ${#FONTS[@]}"
exit 0
