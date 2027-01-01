set -eu
cd "$(dirname "$0")/.."
mkdir -p build/checkweb
cp assets/* build/checkweb/
echo '<script>' >>build/checkweb/index.html
cat tests/wired.js >>build/checkweb/index.html
echo '</script>' >>build/checkweb/index.html
"${BROWSER:-/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge}" --user-data-dir="$PWD/build/browser" --headless=new --virtual-time-budget=12000000 --disable-background-networking --no-first-run --disable-gpu --dump-dom "file://$PWD/build/checkweb/index.html" >build/result.html
grep -oE '<pre>.{0,130}' build/result.html
grep -q '<pre>PASS wired' build/result.html
