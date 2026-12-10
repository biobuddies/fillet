# shellcheck shell=sh
# Launch felipy.apk headless under dbus-run-session, then print its accessibility tree
set -o errexit -o nounset
export ANDROID_APP_DATA_DIR=/tmp/atl GSK_RENDERER=cairo WAYLAND_DISPLAY=wayland-1 \
    XDG_RUNTIME_DIR=/tmp/xdg
mkdir "$ANDROID_APP_DATA_DIR" && mkdir -m 700 "$XDG_RUNTIME_DIR"
weston --backend=headless --renderer=pixman --shell=kiosk --socket="$WAYLAND_DISPLAY" \
    >/felipy/build/weston.log 2>&1 &
/usr/libexec/at-spi-bus-launcher --launch-immediately &
until [ -S "$XDG_RUNTIME_DIR/$WAYLAND_DISPLAY" ]; do sleep 0.1; done
# ART aborts on an APK directly under / or a top-level directory such as /root
LD_PRELOAD=/usr/lib/libbionic.so android-translation-layer /felipy/build/felipy.apk \
    -l es/biobuddi/felipy/MainActivity >/felipy/build/atl.log 2>&1 &
python3 /felipy/atl/atspi.py
