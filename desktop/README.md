# Ghand Sheckan for desktop computers

One executable with the Xray core built in: a local proxy (HTTP and SOCKS) for every program on the
computer, the system proxy switched on and off with the connection, and the app's own screen served
in the browser. Settings are kept in one JSON file in the user's settings folder.

## Build

Needs Go; the `go` line of `go.mod` says which version.

    go build -trimpath -ldflags="-s -w" -o ghand-sheckan .
    GOOS=windows GOARCH=amd64 go build -trimpath -ldflags="-s -w" -o GhandSheckan.exe .
    GOOS=windows GOARCH=386   go build -trimpath -ldflags="-s -w" -o GhandSheckan.exe .

The Windows 7 packages use the last toolchain that supports Windows 7 (Go 1.20) with an older core,
through the second module file:

    GOOS=windows GOARCH=amd64 go build -tags xraylegacy -modfile=go_win7.mod -o GhandSheckan.exe .

`scripts/build-desktop.sh <out-dir>` runs all five builds and writes the zips.

The screen (`web/index.html`) follows the phone app's design and is served in Persian by default;
the EN button or the F2 key switches it to English. It embeds the Vazirmatn font (SIL Open Font License 1.1,
`web/OFL-Vazirmatn.txt`).

## Check

    go test ./...

The tests start a server on a local port and go through it to the ordinary internet.
