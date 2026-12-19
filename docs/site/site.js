/* OpenPhoneUse site. No dependencies, no requests, nothing stored. */
const $ = (s, el = document) => el.querySelector(s)
const $$ = (s, el = document) => [...el.querySelectorAll(s)]
const calm = matchMedia('(prefers-reduced-motion: reduce)').matches
const press = (group, on) => group.forEach((b) => b.setAttribute('aria-pressed', b === on))

/* ---------- hero: one phone, apps passing through it ---------- */
const hero = $('.hero')
if (hero) {
  const S = JSON.parse($('#strings').textContent)
  const stage = $('[data-stage]'), finger = $('.finger', stage), dock = $('[data-dock]')
  const phase = $('[data-phase]'), line = $('[data-line]'), stopBtn = $('[data-stop]'), stopText = $('span', stopBtn)
  const asks = $$('[data-ask]')
  const order = asks.map((b) => b.dataset.ask)
  let scene = order[0], at = 0, state = 'idle', run = 0, touched = false, visible = true

  // Waits that hold while the demo is off screen and end when the run is replaced.
  const wait = async (ms, id) => {
    for (let left = ms; left > 0; left -= 100) {
      await new Promise((r) => setTimeout(r, 100))
      if (id !== run) throw 'replaced'
      while (!visible || document.hidden) { await new Promise((r) => setTimeout(r, 200)); if (id !== run) throw 'replaced' }
    }
  }
  const faces = $$('.buddy', stage).filter((f) => !f.closest('.strip'))
  const say = (p, l, button, rest, mood) => { faces.forEach((f) => { f.dataset.mood = mood }); phase.textContent = p; line.textContent = l; stopText.textContent = button; dock.classList.toggle('rest', rest) }
  const strip = () => $(`[data-strip=${scene}]`)
  const show = (n) => {
    hero.style.setProperty('--step', n)
    strip().style.setProperty('--at', n)
    $$('.pane', strip()).forEach((p, i) => p.classList.toggle('now', i === n))
  }
  const point = (el, dx = 0) => {
    const a = stage.getBoundingClientRect(), b = el.getBoundingClientRect()
    finger.style.transform = `translate(${b.left - a.left + b.width * (.5 + dx)}px, ${b.top - a.top + b.height / 2}px)`
  }
  const reset = () => {
    hero.dataset.scene = scene
    hero.classList.remove('dusked')
    $$('[data-strip]').forEach((s) => { s.hidden = s !== strip() })
    $$('.did', strip()).forEach((e) => e.classList.remove('did'))
    finger.classList.remove('on', 'tap')
    press(asks, asks.find((b) => b.dataset.ask === scene))
  }
  async function play(from = 0) {
    const id = ++run
    state = 'running'
    if (!from) { reset(); show(0) }
    try {
      for (at = from; at < S.plan[scene].length; at++) {
        const step = S.plan[scene][at]
        if (step.done) {
          finger.classList.remove('on')
          show(step.s); state = 'done'; say(S.done, S.doneLine, S.again, true, 'happy')
          if (touched || scene === order.at(-1)) return
          await wait(4200, id)
          scene = order[order.indexOf(scene) + 1]
          return void play()
        }
        say(step.p, step.l, S.stop, false, at ? 'working' : 'thinking')
        show(step.s)
        await wait(at === 0 ? 1900 : 1000, id)
        const name = step.tap || step.drag || step.look
        const el = name && $(`.now [data-t=${name}]`, strip())
        if (!el) continue
        if (step.look) { finger.classList.remove('on'); el.classList.add('did'); await wait(1500, id); continue }
        finger.classList.remove('tap')
        point(el, step.drag ? .2 : 0); finger.classList.add('on')
        await wait(700, id)
        finger.classList.add('tap')
        if (step.drag) { point(el, -.4); await wait(100, id) }
        el.classList.add('did')
        if (step.dusk) hero.classList.add('dusked')
        await wait(1100, id)
      }
    } catch (e) { if (e !== 'replaced') throw e }
  }
  const choose = (k) => {
    touched = true; scene = k
    if (calm) { run++; finish() } else play()
  }
  function finish() {
    reset()
    $$('[data-t]', strip()).forEach((e) => e.classList.add('did'))
    if (scene === 'night') hero.classList.add('dusked')
    at = S.plan[scene].length - 1; state = 'done'
    show(S.plan[scene][at].s); say(S.done, S.doneLine, S.again, true, 'happy')
  }
  asks.forEach((b) => b.addEventListener('click', () => choose(b.dataset.ask)))
  stopBtn.addEventListener('click', () => {
    touched = true
    if (state === 'running') { run++; state = 'stopped'; finger.classList.remove('on'); say(S.stopped, S.stoppedLine, S.go, true, 'idle') }
    else if (state === 'stopped') play(at)
    else choose(scene)
  })
  new IntersectionObserver(([e]) => { visible = e.isIntersecting }, { threshold: .05 }).observe(stage)
  if (calm) finish(); else play()
}

/* ---------- stop ---------- */
const halt = $('[data-halt]')
if (halt) {
  const feed = $('[data-feed]'), note = $('[data-haltstate]')
  halt.addEventListener('click', () => {
    const held = feed.classList.toggle('held')
    halt.setAttribute('aria-pressed', held)
    $('.buddy', feed).dataset.mood = held ? 'idle' : 'working'
    $('span', halt).textContent = held ? halt.dataset.on : halt.dataset.off
    note.textContent = held ? note.dataset.held : note.dataset.run
  })
  new IntersectionObserver(([e]) => feed.classList.toggle('offscreen', !e.isIntersecting)).observe(feed)
}

/* ---------- confirm ---------- */
const gates = $$('[data-gate]'), judge = $('.judge')
const settle = (card, answer) => {
  const said = $('.said', card), text = $('b', said)
  $('.answer', card).hidden = !!answer
  said.hidden = !answer
  if (answer) text.textContent = text.dataset[answer]
}
gates.forEach((b) => b.addEventListener('click', () => {
  press(gates, b)
  $$('[data-verdict]').forEach((v) => { v.hidden = v.dataset.verdict !== b.dataset.gate })
  $$('.confirm').forEach((c) => settle(c))
  judge.dataset.mood = $('[data-verdict]:not([hidden])').classList.contains('pass') ? 'happy' : 'asking'
}))
$$('[data-answer]').forEach((b) => b.addEventListener('click', () => {
  const card = b.closest('.confirm'), answer = b.dataset.answer === 'reset' ? '' : b.dataset.answer
  settle(card, answer)
  judge.dataset.mood = { yes: 'happy', no: 'idle' }[answer] || 'asking'
  $(answer ? '.said button' : '.answer .no', card).focus({ preventScroll: true })
}))

/* ---------- models: a wire from the phone to the chosen provider ---------- */
const map = $('[data-models]')
if (map) {
  const buttons = $$('[data-model]', map), wire = $('.wire', map)
  const draw = () => {
    const box = map.getBoundingClientRect(), a = $('.mini', map).getBoundingClientRect()
    const b = $('[aria-pressed=true] > b', map).getBoundingClientRect()
    const x1 = a.right - box.left, y1 = a.top + a.height / 2 - box.top, x2 = b.left - box.left - 18, y2 = b.top + b.height / 2 - box.top
    const d = `M${x1} ${y1}C${x1 + (x2 - x1) * .55} ${y1} ${x1 + (x2 - x1) * .45} ${y2} ${x2} ${y2}`
    $('path', wire).setAttribute('d', d)
    $$('circle', wire).forEach((c) => { c.style.offsetPath = `path("${d}")` })
  }
  buttons.forEach((b) => b.addEventListener('click', () => { press(buttons, b); draw() }))
  new ResizeObserver(draw).observe(map)
  new IntersectionObserver(([e]) => wire.classList.toggle('run', e.isIntersecting)).observe(map)
}

/* ---------- routines ---------- */
const tabs = $$('[data-r]')
tabs.forEach((b) => b.addEventListener('click', () => {
  press(tabs, b)
  $('.routines').dataset.routine = b.dataset.r
  $$('[data-say]').forEach((p) => { p.hidden = p.dataset.say !== b.dataset.r })
}))

/* ---------- skydive orb: drag it, it settles on the nearer edge ---------- */
const orb = $('[data-orb]')
if (orb) {
  const pad = orb.parentElement, gap = 20
  let x = gap, y = 110, hold = null
  const move = () => { orb.style.setProperty('--x', x + 'px'); orb.style.setProperty('--y', y + 'px') }
  const maxX = () => pad.clientWidth - orb.offsetWidth - gap, maxY = () => pad.clientHeight - orb.offsetHeight - gap
  const clamp = (v, hi) => Math.max(gap, Math.min(hi, v))
  const dock = (right) => { orb.classList.add('settle'); x = right ? maxX() : gap; move() }
  orb.addEventListener('pointerdown', (e) => { orb.setPointerCapture(e.pointerId); orb.classList.remove('settle'); hold = [e.clientX - x, e.clientY - y] })
  orb.addEventListener('pointermove', (e) => { if (hold) { x = clamp(e.clientX - hold[0], maxX()); y = clamp(e.clientY - hold[1], maxY()); move() } })
  const release = () => { if (hold) { hold = null; dock(x > maxX() / 2) } }
  orb.addEventListener('pointerup', release)
  orb.addEventListener('pointercancel', release)
  orb.addEventListener('keydown', (e) => { if (e.key === 'ArrowLeft' || e.key === 'ArrowRight') { e.preventDefault(); dock(e.key === 'ArrowRight') } })
  new ResizeObserver(() => { if (!hold) dock(x > gap) }).observe(pad)
}
