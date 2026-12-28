# Fetches the downloaded originals (1.1 GB, all CC0) that the make_*.py scripts need. Not needed for Java changes.
set -e; cd "$(dirname "$0")/.."; mkdir -p assets-src; T=$(mktemp -d); gh release download sources --dir "$T"
for f in "$T"/*.tar; do tar -xf "$f" -C assets-src; done; rm -r "$T"; du -sh assets-src
