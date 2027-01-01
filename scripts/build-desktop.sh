#!/usr/bin/env bash
# Builds the five desktop packages of Ghand Sheckan (Linux x64, Windows 10+ x64/x86, Windows 7 x64/x86)
# and writes the zips to the given folder. Usage: scripts/build-desktop.sh <out-dir>
set -euo pipefail
cd "$(dirname "$0")/../desktop"
OUT="${1:?usage: build-desktop.sh <out-dir>}"
mkdir -p "$OUT"
export GOTOOLCHAIN=local GOFLAGS=-mod=mod GOCACHE="${GOCACHE:-/tmp/gocache}" GOPROXY="${GOPROXY:-https://proxy.golang.org,direct}"
export GOPATH="${GOPATH:-$HOME/go}" GOMODCACHE="${GOPATH:-$HOME/go}/pkg/mod"
MODERN="${GO_MODERN:-$GOPATH/pkg/mod/golang.org/toolchain@v0.0.1-go1.26.0.linux-amd64/bin/go}"
WIN7="${GO_WIN7:-/tmp/go120/bin/go}"
VER="$(sed -n 's/^const version = "\(.*\)"$/\1/p' main.go)"
[ -n "$VER" ] || { echo "version not found in main.go" >&2; exit 1; }

# Go 1.20 is the last toolchain that still runs on Windows 7; fetch it once when it is missing.
if [ ! -x "$WIN7" ]; then
  rm -rf /tmp/go120 /tmp/go120.tgz
  curl -fsSL -o /tmp/go120.tgz https://go.dev/dl/go1.20.14.linux-amd64.tar.gz
  mkdir -p /tmp/go120 && tar -xzf /tmp/go120.tgz -C /tmp/go120 --strip-components=1
  rm -f /tmp/go120.tgz
fi

STAGE="$(mktemp -d /tmp/ghand-stage.XXXXXX)"
trap 'rm -rf "$STAGE"' EXIT
"$MODERN" build -trimpath -ldflags "-s -w" -o "$STAGE/linux/GhandSheckan" .
GOOS=windows GOARCH=amd64 "$MODERN" build -trimpath -ldflags "-s -w" -o "$STAGE/win10-x64/GhandSheckan.exe" .
GOOS=windows GOARCH=386 "$MODERN" build -trimpath -ldflags "-s -w" -o "$STAGE/win10-x86/GhandSheckan.exe" .
GOOS=windows GOARCH=amd64 "$WIN7" build -trimpath -ldflags "-s -w" -tags xraylegacy -modfile=go_win7.mod -o "$STAGE/win7-x64/GhandSheckan.exe" .
GOOS=windows GOARCH=386 "$WIN7" build -trimpath -ldflags "-s -w" -tags xraylegacy -modfile=go_win7.mod -o "$STAGE/win7-x86/GhandSheckan.exe" .

for d in linux win10-x64 win10-x86 win7-x64 win7-x86; do
  case "$d" in
    linux) note="This package is for Linux (x64). Run ./GhandSheckan in a terminal." ;;
    win10-x64) note="This package is for Windows 10 and newer, 64-bit." ;;
    win10-x86) note="This package is for Windows 10 and newer, 32-bit." ;;
    win7-x64) note="This package is for Windows 7, 8 and 8.1, 64-bit. It has not been tested on a real Windows 7." ;;
    win7-x86) note="This package is for Windows 7, 8 and 8.1, 32-bit. It has not been tested on a real Windows 7." ;;
  esac
  cat > "$STAGE/$d/README.txt" <<EOF
Ghand Sheckan for desktop computers — version $VER
==================================================

فارسی
-----
۱. فایل GhandSheckan.exe (در ویندوز) یا GhandSheckan (در لینوکس) را اجرا کنید. نصب لازم نیست.
۲. برنامه یک پنجره‌ی سیاه باز می‌کند و صفحه‌ی خود را در مرورگر نشان می‌دهد
   (نشانی آن http://127.0.0.1:17990 است).
۳. در بخش «سرورها» لینک ساب‌اسکریپشن خود را بگذارید یا با دکمه‌ی «+» یک کانفیگ
   (لینک، کیوآر کد از فایل، کلیپ‌بورد یا فایل) اضافه کنید. پس از افزودن ساب، همان گروه
   خودکار انتخاب می‌شود و دکمه‌ی اتصال از سرورهای همان ساب استفاده می‌کند.
۴. روی دکمه‌ی بزرگ بزنید. برنامه سرورها را از نظر سرعت واقعی می‌سنجد، به سریع‌ترین وصل می‌شود
   و پروکسی سیستم را روشن می‌کند تا مرورگر و برنامه‌ها از آن استفاده کنند.
۵. برای پایان، پنجره‌ی سیاه را با Enter ببندید یا در صفحه روی «خروج از برنامه» بزنید؛
   پروکسی سیستم به حالت قبل برمی‌گردد.

نکته‌ها:
- $note
- صفحه‌ی برنامه همان زبان طراحی نسخه‌ی موبایل است و فارسی است؛ با دکمه‌ی EN (یا کلید F2) انگلیسی می‌شود.
- اگر صفحه در مرورگر باز نشد، نشانی http://127.0.0.1:17990 را دستی در مرورگر (کروم یا فایرفاکس) بزنید.
- فهرست «کانفیگ‌های رایگان» از یک سرویس بیرونی گرفته می‌شود و در اختیار سازنده‌ی برنامه نیست.
- تنظیمات در فایل config.json در پوشه‌ی تنظیمات کاربر نگه داشته می‌شود.

English
-------
1. Run GhandSheckan.exe (Windows) or GhandSheckan (Linux). Nothing is installed.
2. It opens a console window and shows its screen in your browser at http://127.0.0.1:17990.
3. On the Servers tab, paste your subscription link, or press "+" to add one config (link, QR image,
   clipboard or file). Right after a subscription is added, its group is selected and the connect
   button uses that subscription's servers.
4. Press the big button. The app measures each server's real delay, connects to the fastest
   working one and turns on the system proxy for your browser and apps.
5. To stop, press Enter in the console window or use "Exit the app" on the screen; the system
   proxy is restored.

Notes:
- $note
- The screen follows the phone app's design and is in Persian; the EN button (or the F2 key) switches it to English.
- If the screen does not open, type http://127.0.0.1:17990 in Chrome or Firefox.
- The "Free configs" list comes from a third-party service that is not controlled by the developer.
- Settings are kept in config.json in your user settings folder.
EOF
done

( cd "$STAGE/linux" && zip -q -9 "$OUT/GhandSheckan_Desktop_${VER}_Linux_x64.zip" GhandSheckan README.txt )
( cd "$STAGE/win10-x64" && zip -q -9 "$OUT/GhandSheckan_Desktop_${VER}_Windows10_x64.zip" GhandSheckan.exe README.txt )
( cd "$STAGE/win10-x86" && zip -q -9 "$OUT/GhandSheckan_Desktop_${VER}_Windows10_x86.zip" GhandSheckan.exe README.txt )
( cd "$STAGE/win7-x64" && zip -q -9 "$OUT/GhandSheckan_Desktop_${VER}_Windows7_x64.zip" GhandSheckan.exe README.txt )
( cd "$STAGE/win7-x86" && zip -q -9 "$OUT/GhandSheckan_Desktop_${VER}_Windows7_x86.zip" GhandSheckan.exe README.txt )
ls -la "$OUT"/GhandSheckan_Desktop_"${VER}"_*.zip
