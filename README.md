# fillet

Android form filler: an [autofill service](https://developer.android.com/identity/autofill/autofill-services)
offering hard-coded profiles, so far one, The American Church in Paris.

## Associations

Each profile lists association globs, matched against `https://example.org` for web pages
(scheme and domain; Android reports no path) or `android-app://org.example` for apps:

| Scope    | Glob                                                       |
| -------- | ---------------------------------------------------------- |
| All      | `*`                                                        |
| Multiple | `{https://example.org,android-app://org.example}`          |
| Multiple | `https://*.example.org`, `http{,s}://example.[co][ro][gm]` |
| One      | `android-app://org.example`                                |

`*` matches any run, `/` included; `?` one character; `[a-z]` and `[!a-z]` sets; `\` escapes.

## Install

```bash
mise build
adb install build/fillet.apk
```

Then run `adb shell am start -n es.biobuddi.fillet/.EnableActivity`, which offers to make Fillet
the autofill service. Chrome also needs Settings,
Autofill services, Autofill using another service.

## Places

Opening Fillet announces nearby places as now-playing media: title, then artist after
`^`, `>`, `v`, or `<` (ahead, right, behind, left), then album. Lock screens, watches, and
Bluetooth car displays show it. Each place holds at least 10 seconds, then rests 2 minutes so
others get turns; picks favor where you will be in 5 seconds. Pause or stop from any media
control ends it.

Bring a CSV by pasting, opening a file, or Google Sheets' Share and export, Send a copy, CSV:

| Column                  | Fallback                                     |
| ----------------------- | -------------------------------------------- |
| `Title`                 | `Names`                                      |
| `Artist`                | address                                      |
| `Album`                 | `Kids`, `Pets`, and `Notes`, joined with `·` |
| `Latitude`, `Longitude` | address, located once by Android's Geocoder  |
| `Address`               | `Number` and `Street`                        |

Fillet keeps the CSV and located coordinates on the phone; Geocoder searches near your last
location.

The Places screen lists recent events, newest first: startup checks, imports, addresses Geocoder
could not locate, GPS fixes every 30 seconds, places shown, and crashes. Share diagnostics sends
the log as text.
