#!/usr/bin/env bash
# Installs the built plug-in in the newest Eclipse IDE, types and clicks in it on a virtual screen, and takes pictures.
# usage: e2e/run.sh <release, like 2026-12>
set -eu
release=$1
here=$(cd "$(dirname "$0")" && pwd)
work=$(mktemp -d)
mkdir -p pictures "$work/docs"

curl -fsSL "https://www.eclipse.org/downloads/download.php?file=/technology/epp/downloads/release/$release/R/eclipse-java-$release-R-linux-gtk-x86_64.tar.gz&r=1" | tar xz -C "$work"
"$work/eclipse/eclipse" -nosplash -application org.eclipse.equinox.p2.director \
  -repository "file:$here/../site/target/repository" -installIU ai.automatio.eclipse.feature.feature.group

python3 "$here/stand_in.py" > pictures/requests.log &
printf 'org.eclipse.ui/showIntro=false\n' > "$work/start.ini"
printf '# Desk notes\n\nThe office needs three standing desks for people of different heights.\n' > "$work/docs/desk-notes.md"
"$work/eclipse/eclipse" -nosplash -data "$work/ws" -pluginCustomization "$work/start.ini" --launcher.openFile "$work/docs/desk-notes.md" \
  -vmargs -Dautomatio.api.url=http://127.0.0.1:8765 > pictures/eclipse.log 2>&1 &

while sleep 1; do pkill firefox || true; done & # Eclipse opens a sponsoring page over itself on its first start
trap 'kill $(jobs -p) || true' EXIT

shot() { import -window root "pictures/$1.png"; }
command_() { # runs a command with Quick Access
  xdotool key --clearmodifiers ctrl+3; sleep 3
  xdotool type --delay 40 "$1"; sleep 4
  shot "find-$2"
  xdotool key Return; sleep 4
}
for _ in $(seq 1 60); do
  xdotool search --name 'Eclipse IDE' > /dev/null 2>&1 && break
  sleep 3
done
sleep 25; shot 1-open
xdotool search --name 'Eclipse IDE' windowactivate --sync windowsize 1400 900 windowmove 0 0; sleep 3
xdotool mousemove 498 98 click 1; sleep 3; shot 1b-front # closes the sponsoring page, which takes every key press
command_ 'Set Automatio API Key' key
shot 2-key
xdotool type --delay 40 'test-key'; xdotool key Return; sleep 8
shot 3-key-saved
xdotool key Return; sleep 4
if xdotool search --name 'Password Hint'; then # Eclipse asks once, after the first secret it stores
  xdotool search --name 'Password Hint' windowactivate --sync key Escape; sleep 3
fi
shot 3b-ready
command_ 'Run Automatio Task' run
xdotool type --delay 20 'Compare the prices and heights of three standing desks'; sleep 2
shot 4-typed
xdotool key ctrl+Return; sleep 6
shot 5-working
sleep 16
shot 6-done
xdotool key --clearmodifiers ctrl+shift+w; sleep 2 # close the editors, so that only the result is open
shot 7-list
grep -q 'three standing desks' pictures/requests.log
xdotool mousemove 545 836 click --repeat 2 --delay 120 1; sleep 6 # the first task in the list
xdotool mousemove 1200 500; sleep 2; shot 8-result
cp "$work/ws/.metadata/.log" pictures/workspace.log || true
if grep -B 12 'at ai\.automatio' pictures/workspace.log; then echo 'The plug-in threw an error'; exit 1; fi
