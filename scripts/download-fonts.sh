#!/usr/bin/env bash
# Descarga tipografías abiertas (licencias OFL / Apache 2.0) de Google Fonts a app/src/main/assets/fonts.
# Es OPCIONAL: si una descarga falla se omite y la app compila igual.
# Cada .ttf que haya en esa carpeta aparece solo en la pestaña "Fuente" de la app.
# "Nombre@700.ttf" = fuente variable que se usa con grosor 700.
set -u
DEST="app/src/main/assets/fonts"
BASE="https://raw.githubusercontent.com/google/fonts/main"
mkdir -p "$DEST"

# formato:  carpeta/archivo-en-el-repo : nombre-final.ttf
FONTS=(
  # Gruesas
  "lilitaone/LilitaOne-Regular.ttf:Lilita One.ttf"
  "titanone/TitanOne-Regular.ttf:Titan One.ttf"
  "luckiestguy/LuckiestGuy-Regular.ttf:Luckiest Guy.ttf"
  "alfaslabone/AlfaSlabOne-Regular.ttf:Alfa Slab One.ttf"
  "archivoblack/ArchivoBlack-Regular.ttf:Archivo Black.ttf"
  "russoone/RussoOne-Regular.ttf:Russo One.ttf"
  "paytoneone/PaytoneOne-Regular.ttf:Paytone One.ttf"
  "passionone/PassionOne-Bold.ttf:Passion One.ttf"
  "bangers/Bangers-Regular.ttf:Bangers.ttf"
  "shrikhand/Shrikhand-Regular.ttf:Shrikhand.ttf"
  "poppins/Poppins-ExtraBold.ttf:Poppins ExtraBold.ttf"
  "kanit/Kanit-Bold.ttf:Kanit Bold.ttf"
  "fredoka/Fredoka%5Bwdth%2Cwght%5D.ttf:Fredoka@700.ttf"
  "baloo2/Baloo2%5Bwght%5D.ttf:Baloo@800.ttf"
  "bowlbyone/BowlbyOne-Regular.ttf:Bowlby One.ttf"
  "chango/Chango-Regular.ttf:Chango.ttf"
  # Digitales y display
  "orbitron/Orbitron%5Bwght%5D.ttf:Orbitron.ttf"
  "pressstart2p/PressStart2P-Regular.ttf:Press Start 2P.ttf"
  "vt323/VT323-Regular.ttf:VT323.ttf"
  "sharetechmono/ShareTechMono-Regular.ttf:Share Tech Mono.ttf"
  "anton/Anton-Regular.ttf:Anton.ttf"
  "oswald/Oswald%5Bwght%5D.ttf:Oswald.ttf"
  "staatliches/Staatliches-Regular.ttf:Staatliches.ttf"
  "bungee/Bungee-Regular.ttf:Bungee.ttf"
  "blackopsone/BlackOpsOne-Regular.ttf:Black Ops One.ttf"
  "audiowide/Audiowide-Regular.ttf:Audiowide.ttf"
  "righteous/Righteous-Regular.ttf:Righteous.ttf"
  "syncopate/Syncopate-Regular.ttf:Syncopate.ttf"
  "nixieone/NixieOne-Regular.ttf:Nixie One.ttf"
  "silkscreen/Silkscreen-Regular.ttf:Silkscreen.ttf"
  "specialelite/SpecialElite-Regular.ttf:Special Elite.ttf"
  "courierprime/CourierPrime-Regular.ttf:Courier Prime.ttf"
  "ibmplexmono/IBMPlexMono-Regular.ttf:IBM Plex Mono.ttf"
  # Manuscritas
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
