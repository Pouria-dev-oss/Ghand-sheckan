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

## Check

    go test ./...

The tests start a server on a local port and go through it to the ordinary internet.
