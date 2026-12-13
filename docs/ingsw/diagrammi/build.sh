#!/bin/sh
# Compila i diagrammi indicati (o tutti) e ne genera un'anteprima PNG in anteprime/.
cd "$(dirname "$0")" || exit 1
mkdir -p anteprime
files="$*"
[ -z "$files" ] && files=$(ls *.tex | grep -v '^stile.tex$')
for f in $files; do
  b=${f%.tex}
  pdflatex -interaction=nonstopmode -halt-on-error "$b.tex" > "anteprime/$b.log" 2>&1 || { echo "ERRORE $b"; grep -m5 -A3 '^!' "anteprime/$b.log"; continue; }
  pdftoppm -png -r 110 -singlefile "$b.pdf" "anteprime/$b"
  echo "ok $b"
done
rm -f *.aux *.log
