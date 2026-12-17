// Builds docs/index.html, docs/ko/index.html and docs/ko/click-vs-openphoneuse/index.html.
//   node docs/site-src/build.mjs
// Both languages come from one template: t('한국어', 'English'), the same idea as tr() in the app.
import { mkdirSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { home } from './home.mjs'
import { compare } from './compare.mjs'
import { favicon, appIcon } from './common.mjs'

const docs = join(dirname(fileURLToPath(import.meta.url)), '..')
const write = (path, html) => {
  mkdirSync(dirname(join(docs, path)), { recursive: true })
  writeFileSync(join(docs, path), html.replace(/^[ \t]+$/gm, '').replace(/\n{2,}/g, '\n'))
  console.log('wrote docs/' + path)
}
write('site/favicon.svg', favicon)
write('site-src/icon.svg', appIcon)
write('index.html', home('en'))
write('ko/index.html', home('ko'))
write('ko/click-vs-openphoneuse/index.html', compare())
