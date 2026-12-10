FROM public.ecr.aws/docker/library/alpine:edge
# Android Translation Layer is only in edge/testing, whose versions move too fast to pin.
# The optional ca secret trusts TLS-inspecting proxies, as in cloud agent sessions.
# hadolint ignore=DL3018
RUN --mount=type=secret,id=ca,target=/etc/ssl/certs/ca-certificates.crt \
    echo https://dl-cdn.alpinelinux.org/alpine/edge/testing >>/etc/apk/repositories \
    && apk add --no-cache android-translation-layer at-spi2-core dbus gcc musl-dev py3-gobject3 \
        weston weston-backend-headless weston-shell-kiosk
COPY bionic.c /usr/src/
RUN gcc -shared -fPIC -O2 -o /usr/lib/libbionic.so /usr/src/bionic.c
