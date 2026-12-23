#!/bin/sh
set -eu
cd "$(dirname "$0")"
mkdir -p build
if [ ! -f build/compilation ] || [ -n "$(find src tests -name '*.java' -newer build/compilation -print)" ] || [ "${1:-}" = compiler ]; then
    find src tests -name '*.java' > build/sources.txt
    javac --release 17 -encoding UTF-8 -d build @build/sources.txt
    touch build/compilation
fi
commande=${1:-demo}
if [ "$#" -gt 0 ]; then shift; fi
case "$commande" in
    compiler) echo "Compilation terminée." ;;
    demo) exec java -cp build parking.Demo "$@" ;;
    serveur) exec java -cp build parking.serveur.Serveur ;;
    agent) exec java -cp build parking.agent.Agent "$@" ;;
    client) exec java -cp build parking.client.Client ;;
    test) exec java -Djava.awt.headless=true -cp build parking.Tests "$@" ;;
    test-reseau) exec java -cp build parking.TestReseau ;;
    *) echo "Usage : ./parking.sh {demo [pause]|serveur|agent ID [débutMs duréeMs]|client|compiler|test|test-reseau}" >&2; exit 1 ;;
esac
