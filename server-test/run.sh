#!/usr/bin/env bash
# Runs the tests on a new Paper server: server-test/run.sh 1.21, or "latest". Run build.sh first.
# It accepts the Minecraft EULA (https://aka.ms/MinecraftEULA) for this server.
set -euo pipefail
cd "$(dirname "$0")"

api=https://fill.papermc.io/v3/projects/paper
agent="server-test/1.0"
papi=2.12.3
papi_sum=fde03259f5af6938f3c33eeb4d814000a1adabf1d2304ce14970be81f609a437
version=$1

if [[ "${CI:-}" == true && -z "${MYSQL_PORT:-}" ]]; then
	echo "MYSQL_PORT is not set"
	exit 1
fi

if [[ "$version" == latest ]]; then
	version=$(curl -fsSL -A "$agent" "$api" | jq -r '[.versions[][] | select(test("-") | not)][0]')
fi

rm -rf target/server
mkdir -p target/server/plugins
cp ../example/target/ExampleShop.jar target/ServerTest.jar target/server/plugins/
cd target/server

read -r url sum < <(curl -fsSL -A "$agent" "$api/versions/$version/builds/latest" | jq -r '.downloads["server:default"] | "\(.url) \(.checksums.sha256)"')
echo "Paper $version: ${url##*/}"
curl -fsSL -A "$agent" -o paper.jar "$url"
echo "$sum  paper.jar" | sha256sum --check --quiet
curl -fsSL -o plugins/PlaceholderAPI.jar "https://github.com/PlaceholderAPI/PlaceholderAPI/releases/download/$papi/PlaceholderAPI-$papi.jar"
echo "$papi_sum  plugins/PlaceholderAPI.jar" | sha256sum --check --quiet

printf 'online-mode=false\nserver-ip=127.0.0.1\nlevel-type=flat\n' > server.properties
timeout 300 java -Xmx2G -Dcom.mojang.eula.agree=true -jar paper.jar --nogui < /dev/null | tee server.log

result=plugins/ServerTest/result.txt
[[ -f $result ]] || { echo "The tests did not finish"; exit 1; }
cat "$result"
grep -q '^passed' "$result"

if grep -E '(com\.example\.shop|pl\.pixadev)\..*\.java' server.log; then
	echo "The log has errors"
	exit 1
fi
