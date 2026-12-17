# Website source

```bash
node docs/site-src/build.mjs
python3 -m http.server 4178 --directory docs   # http://localhost:4178/ and /ko/
```

The build writes `docs/index.html`, `docs/ko/index.html` and `docs/ko/click-vs-openphoneuse/index.html`. Edit the files here, not the generated pages. Styles and scripts are `docs/site/site.css` and `site.js`.

- **Colours:** the variables at the top of `site.css`.
- **App captures:** `docs/site/app/<id>-light.webp` and `-dark.webp`, 720 × 1600, listed in `shots` in `home.mjs`. To replace one: `cwebp -q 82 -resize 720 1600 places.png -o docs/site/app/places-light.webp`. Keep the OpenStreetMap credit visible on maps.
- **Drawn screens:** the hero's are the `screens` object in `home.mjs`, one entry per step; a capture can replace any of them as `<div class="scr"><img src="…" alt=""></div>` (284 × 608). The running panel is `.dock` (`.still` is the opened one), the confirmation card is `.confirm`, the password handoff is `.handoff`. They follow `overlay/OverlayUi.kt` in the app.
- **Character:** `buddy()` in `common.mjs` follows `drawBuddy` in the app's `ui/theme/Buddy.kt`.
- **Icon:** the build writes `icon.svg` here; open it at 512 × 512 and capture it as `docs/media/icon.png`.
- **Version:** `RELEASED` and `NEXT` in `common.mjs`. When 1.0.0 is out, also reword the Skydive label and the install line in `home.mjs`.
- **Share images:** `og.html`.
