# Website source

```bash
node docs/site-src/build.mjs
python3 -m http.server 4178 --directory docs   # http://localhost:4178/ and /ko/
```

The build writes `docs/index.html`, `docs/ko/index.html` and `docs/ko/click-vs-openphoneuse/index.html`. Edit the files here, not the generated pages. Styles and scripts are `docs/site/site.css` and `site.js`.

- **Colours:** the variables at the top of `site.css`.
- **App screens:** drawn in HTML. The hero's are the `screens` object in `home.mjs`, one entry per step; a capture can replace any of them as `<div class="scr"><img src="…" alt=""></div>` (284 × 608). The running panel is `.dock`, the confirmation card is `.confirm`, the password handoff is `.handoff`.
- **Character:** `buddy()` in `common.mjs` follows `drawBuddy` in the app's `ui/theme/Buddy.kt`.
- **Version:** `RELEASED` and `NEXT` in `common.mjs`. When 1.0.0 is out, also reword the Skydive label and the install line in `home.mjs`.
- **Share images:** `og.html`.
