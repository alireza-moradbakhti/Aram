# Store assets

Everything a store listing needs, kept in one place. None of it is bundled in
the APK; the launcher icon itself lives in `app/src/main/res`.

| Asset | Path | Requirement |
|---|---|---|
| App icon | `graphics/icon-512.png` | 512×512 PNG, 32-bit, no transparency |
| Feature graphic | `graphics/feature-graphic.png` | 1024×500 PNG |
| Phone screenshots | `screenshots/01…05-*.png` | 1080×1920 PNG, 2–8 images |
| Short description | `listing/short-description.txt` | ≤ 80 characters |
| Full description | `listing/full-description.txt` | ≤ 4000 characters |

The SVGs next to the PNGs are the sources for the icon and the feature graphic.

## Regenerating the graphics

Both are static SVG rendered at 1× with headless Chrome:

```bash
CHROME="C:/Program Files/Google/Chrome/Application/chrome.exe"
"$CHROME" --headless=new --disable-gpu --hide-scrollbars \
  --force-device-scale-factor=1 --window-size=1024,500 \
  --screenshot=store/graphics/feature-graphic.png \
  "file:///<repo>/store/graphics/feature-graphic.svg"
```

Use `--window-size=512,512` for `icon-512.png`.

## Regenerating the screenshots

The screenshots are renders of the real Compose screens (sample IRR data, no
personal information), produced by `app/src/test/.../store/StoreScreenshotTest`
through Robolectric's native graphics. They are gated so normal test runs never
rewrite committed files:

```bash
STORE_SHOTS=true ./gradlew :app:testAlphaDebugUnitTest --tests '*StoreScreenshotTest'
```

The test writes 1080×1920 PNGs into this directory. Re-run it after visual
changes, then check both themes. For a store submission, a capture on a real
device is preferred if the listing needs status-bar context.
