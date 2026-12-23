#!/bin/bash
# Mengembalikan file PNG asli dari salinan .png.b64 di repo ini.
# (Aset gambar disimpan ter-encode base64 karena jalur push yang dipakai
#  hanya menerima file teks UTF-8.)
set -euo pipefail
cd "$(dirname "$0")"
count=0
# Gabungkan kembali file .b64 yang dipecah karena batas ukuran push.
for first in $(find . -name "*.png.b64.part-aa" | sort); do
  base="${first%.part-aa}"
  cat "$base".part-* > "$base"
  rm -f "$base".part-*
done
while IFS= read -r -d '' f; do
  out="${f%.b64}"
  mkdir -p "$(dirname "$out")"
  base64 -d "$f" > "$out"
  count=$((count+1))
done < <(find . -name '*.png.b64' -print0)
echo "Berhasil memulihkan $count file PNG."
