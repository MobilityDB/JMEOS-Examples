#!/usr/bin/env bash
# Each program listed below ports a C program of MobilityDB's meos/examples. This builds each C
# program against the installed libmeos, runs it and its Java port each in its own copy of
# meos/examples, whose data/ both read and write, and fails when the two print anything
# different, the C program's elapsed-time line aside, or when a CSV file both write differs.
#
# A program that stores its data in a database (its C source includes libpq-fe.h) takes a
# connection string as argument. It runs when the third argument gives one, to a database with
# the MobilityDB extension, whose tables AISInstants and AISTrips it creates again.
#
# Usage: tools/compare-examples.sh <MobilityDB checkout> <JMEOS fat jar> [<connection string>]
# The installed libmeos is found through pkg-config (PKG_CONFIG_PATH) for the C programs, and
# through LD_LIBRARY_PATH for the Java ports, as JMEOS loads it.
set -euo pipefail

mdb=${1:?usage: tools/compare-examples.sh <MobilityDB checkout> <JMEOS fat jar>}
jar=$(realpath "${2:?usage: tools/compare-examples.sh <MobilityDB checkout> <JMEOS fat jar>}")
conninfo=${3:-}
repo=$(cd "$(dirname "$0")/.." && pwd)

# The C program of meos/examples, the Java class porting it, and the file both write, if any
pairs=(
  "01_hello_world.c N01_Hello_World"
  "01_hello_world_geodetic.c N01_Hello_World_Geodetic"
  "02_ais_read.c N02_AIS_Read"
  "03_ais_assemble.c N03_AIS_Assemble ais_trips_new.csv"
  "03_berlinmod_assemble.c N03_BerlinMOD_Assemble berlinmod_trips_new.csv"
  "04_ais_store.c N04_AIS_Store"
  "04_ais_stream_db.c N04_AIS_Stream_DB"
  "04_ais_stream_file.c N04_AIS_Stream_File ais_trips_new.csv"
  "05_berlinmod_disassemble.c N05_BerlinMOD_Disassemble berlinmod_instants.csv"
  "06_berlinmod_clip.c N06_BerlinMOD_Clip"
  "07_berlinmod_tile.c N07_BerlinMOD_Tile"
  "08_berlinmod_simplify.c N08_BerlinMOD_Simplify"
  "09_berlinmod_aggregate.c N09_BerlinMOD_Aggregate"
  "ais_transform.c AIS_Transform"
  "floatspanset_agg.c FloatSpanSet_Agg"
  "geo_inout.c Geo_InOut"
)

failed=0

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir -p "$work/bin" "$work/out" "$work/classes"
javac -nowarn -d "$work/classes" -cp "$jar" "$repo"/src/main/java/examples/*.java

# The elapsed time a program prints is the one line no two runs share
elapsed='^The program took .* seconds to execute$'

for pair in "${pairs[@]}"; do
  read -r cprog jclass written <<<"$pair"
  name=${cprog%.c}
  libs=(meos)
  args=()
  if grep -q libpq-fe.h "$mdb/meos/examples/$cprog"; then
    if [ -z "$conninfo" ]; then
      echo "not run: $jclass stores its data in a database, which the third argument gives"
      continue
    fi
    libs+=(libpq)
    args+=("$conninfo")
  fi
  cc -o "$work/bin/$name" "$mdb/meos/examples/$cprog" $(pkg-config --cflags --libs "${libs[@]}") -lm
  # Each program runs in its own copy, so a file one writes is never read by the next
  rm -rf "$work/c" "$work/j"
  cp -r "$mdb/meos/examples" "$work/c"
  cp -r "$mdb/meos/examples" "$work/j"
  # A program that fails stops the script here (set -e); the filter runs on what it printed
  (cd "$work/c" && TZ=UTC "$work/bin/$name" "${args[@]}" > "$work/out/$name.c.raw")
  (cd "$work/j" && TZ=UTC java -cp "$jar:$work/classes" "examples.$jclass" "${args[@]}" > "$work/out/$name.j.raw")
  grep -v "$elapsed" "$work/out/$name.c.raw" > "$work/out/$name.c.txt" || [ $? -eq 1 ]
  grep -v "$elapsed" "$work/out/$name.j.raw" > "$work/out/$name.j.txt" || [ $? -eq 1 ]
  if diff "$work/out/$name.c.txt" "$work/out/$name.j.txt" > "$work/out/$name.diff"; then
    echo "same output: $jclass and meos/examples/$cprog ($(wc -l < "$work/out/$name.c.txt") lines)"
  else
    echo "::error::$jclass prints what meos/examples/$cprog does not:"
    head -40 "$work/out/$name.diff"
    failed=1
  fi
  if [ -n "${written:-}" ]; then
    if cmp -s "$work/c/data/$written" "$work/j/data/$written"; then
      echo "same file: data/$written of $jclass and meos/examples/$cprog"
    else
      echo "::error::$jclass writes a data/$written that meos/examples/$cprog does not"
      diff "$work/c/data/$written" "$work/j/data/$written" | head -10 || true
      failed=1
    fi
  fi
done
exit $failed
