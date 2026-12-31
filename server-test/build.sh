#!/usr/bin/env bash
# Builds PixaLib, the example and the test plugin, all three from this checkout
set -euo pipefail
cd "$(dirname "$0")/.."

./mvnw -B -ntp -q -pl paper -am clean package
jar=$(ls paper/target/PixaLib-*.jar | grep -v sources)
mkdir -p server-test/target
cat > server-test/target/pixalib.pom <<'POM'
<project>
	<modelVersion>4.0.0</modelVersion>
	<groupId>com.github.PIXADEV-STUDIO.PixaLib</groupId>
	<artifactId>pixalib</artifactId>
	<version>dev</version>
</project>
POM
./mvnw -B -ntp -q -N install:install-file -Dfile="$jar" -DpomFile=server-test/target/pixalib.pom

for plugin in example server-test; do
	./mvnw -B -ntp -q -f "$plugin/pom.xml" -Dpixalib.version=dev clean package
done
