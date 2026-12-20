import { SITE, REPO, APK, RELEASED, NEXT, UPDATED, mark, buddy, buddyDefs, icon, head, author, faqNode } from './common.mjs'

export function home(lang) {
  const ko = lang === 'ko'
  const t = (k, e) => (ko ? k : e)
  const base = ko ? '../' : ''
  const readme = `${REPO}/blob/main/README${ko ? '.ko' : ''}.md`
  const doc = (p) => `${REPO}/blob/main/${p}`

  const title = t('모바일 유즈 AI 에이전트 OpenPhoneUse | 오픈소스 폰 에이전트', 'OpenPhoneUse: open-source mobile use AI agent for Android phones')
  const description = t(
    'OpenPhoneUse는 AI가 휴대폰 화면을 보고 직접 누르고 입력하는 오픈소스 모바일 유즈(폰 에이전트) 앱입니다. 안드로이드 11 이상, PC·루팅·ADB 불필요, 무료.',
    'OpenPhoneUse is an open-source mobile use agent: an AI phone agent for Android that reads the screen, taps, types and scrolls for you. No root, ADB or PC.')

  /* ---------- questions: the visible list and the structured data share this ---------- */
  const faq = ko ? [
    ['모바일 유즈(Mobile Use)란 무엇인가요?', '모바일 유즈는 AI가 스마트폰 화면을 보고 사람처럼 누르고, 입력하고, 스크롤해서 일을 끝내는 기능입니다. 컴퓨터를 조작하는 ‘컴퓨터 유즈(computer use)’의 휴대폰 버전이며, 폰 유즈(phone use)라고도 합니다. 앱이 AI 연동을 따로 지원하지 않아도 됩니다.'],
    ['폰 에이전트란 무엇인가요?', '폰 에이전트는 모바일 유즈로 휴대폰 작업을 대신하는 AI 에이전트입니다. 화면을 읽고, 다음 동작을 정하고, 실행한 뒤 결과를 확인하는 과정을 일이 끝날 때까지 반복합니다. OpenPhoneUse는 안드로이드 폰 안에서 동작하는 오픈소스 폰 에이전트입니다.'],
    ['PC나 루팅, ADB가 필요한가요?', '아니요. OpenPhoneUse는 PC, 루팅, ADB, Shizuku 없이 폰 하나로 동작합니다. 안드로이드 설정에서 접근성 서비스를 직접 켜면 됩니다.'],
    ['무료인가요?', '앱은 무료이고 MIT 라이선스 오픈소스입니다. AI 모델 사용료는 각 제공자에게 냅니다. ChatGPT로 로그인하면 쓰고 있는 요금제의 사용량을 쓰고, API 키는 토큰 단위로 과금됩니다.'],
    ['어떤 AI 모델을 쓰나요?', 'ChatGPT 요금제, OpenAI API 키, Claude, Gemini, Grok, 그리고 OpenRouter나 Ollama 같은 OpenAI 호환 서버 중에서 직접 고릅니다.'],
    ['카카오톡, 배달, 쇼핑 앱에서도 되나요?', '화면을 읽어 조작하므로 앱별 연동 없이 거의 모든 앱을 다룰 수 있습니다. 다만 앱마다 성공률은 다르고, 이 앱들로 측정한 공개 벤치마크는 아직 없습니다. 일부 은행, 결제, 티켓 예매 앱처럼 화면 캡처를 막는 앱은 조작하지 않습니다.'],
    ['결제나 메시지 전송을 마음대로 하지 않나요?', '결제와 보안 설정 변경은 항상 확인 카드를 띄우고 기다립니다. 메시지는 받는 사람과 내용을 직접 말한 경우가 아니면 먼저 묻고, 삭제는 직접 요청한 되돌릴 수 있는 항목 하나가 아니면 먼저 묻습니다. 비밀번호는 입력하지 않고 사용자에게 넘깁니다.'],
    ['내 화면이 서버로 전송되나요?', '작업에 필요한 화면 내용은 직접 고른 AI 모델 제공자에게 전송됩니다. OpenPhoneUse가 운영하는 서버나 분석 도구는 없습니다.'],
    ['다른 앱을 쓰는 동안 뒤에서 몰래 실행할 수 있나요?', '아니요. ADB나 루트 권한이 없으면 안드로이드는 앱에 숨은 화면을 주지 않습니다. 그래서 OpenPhoneUse는 눈앞의 화면을 조작하고, 진행 상황과 중단 버튼을 위에 띄웁니다. 화면을 나누면 나머지 절반에서 다른 앱을 계속 쓸 수 있고, 작은 창에 진행 상황이 보입니다.'],
    ['아이폰에서도 되나요?', '아니요. OpenPhoneUse는 안드로이드 11 이상 전용입니다. 삼성 갤럭시 Z 폴드와 안드로이드 에뮬레이터에서 개발하고 테스트했습니다.'],
    ['플레이 스토어에 있나요?', '아니요. GitHub 릴리스에서 APK를 받아 설치하거나 소스를 직접 빌드해야 합니다.'],
  ] : [
    ['What is OpenPhoneUse?', 'An open-source Android app that lets an AI agent operate your phone like a person. It reads the screen through Android’s AccessibilityService, looks at a screenshot, and taps, types, scrolls and switches apps to finish what you ask in plain words.'],
    ['What is a mobile use agent, or AI phone agent?', 'A mobile use agent (also called a phone use agent or AI phone agent) is an AI that completes tasks on a smartphone by operating its user interface, the way a person does, instead of calling app-specific APIs. It looks at the screen, decides on an action (tap, type, scroll, open an app), checks the result and repeats until the task is done. OpenPhoneUse is an open-source mobile use agent that runs on the Android phone itself.'],
    ['Does it need root, ADB, Shizuku or a PC?', 'No. It uses only Android’s public accessibility API, which you turn on yourself in Settings › Accessibility.'],
    ['What does OpenPhoneUse cost?', 'The app is free and MIT-licensed. Model usage is paid to your provider: signing in with ChatGPT uses your ChatGPT plan’s usage, and an API key is billed per token. Fast mode uses OpenAI’s priority tier, so it uses your plan faster or can cost more on the API.'],
    ['Which AI models does it work with?', 'Your ChatGPT plan through OpenAI’s official Sign in with ChatGPT, an OpenAI API key, Claude, Grok, Gemini, or an OpenAI-compatible server. You can switch models in the app.'],
    ['Does OpenPhoneUse work in any app?', 'In almost any app. It reads the accessibility tree that most apps expose and also sees a screenshot, so drawn content such as games, maps and charts works too. The exception is apps that block screen capture, such as some banking, ticketing and payment apps: it refuses to operate them and tells you to do that part yourself. It also hands password entry back to you.'],
    ['Is it safe to let it use my phone?', 'Payments and security changes always wait for your tap. Deletes go through only for the one recoverable item you asked for, and sends only when you named the recipient and the text. The model never types passwords, and text from web pages and other apps is treated as data, never as instructions. It is still an agent acting on your real phone, so watch what it does on accounts that matter.'],
    ['Does my screen go to the cloud?', 'Only to the model provider you picked, and only while a task needs the screen. There is no OpenPhoneUse server and no analytics.'],
    ['Can I stop it mid-task?', 'Yes. The panel at the bottom of the screen has a Stop button the whole time it works, and the screen is yours again the moment you press it.'],
    ['Can OpenPhoneUse run in the background while I use another app?', 'Not invisibly. Without shell privileges (ADB or root) Android gives an app no hidden second screen to work on, so OpenPhoneUse operates the screen in front of you, with an overlay that shows progress and a stop button. With split-screen, you can keep using another app in the other half while a small window shows its progress.'],
    ['Which Android versions and phones are supported?', 'Android 11 (API 30) or newer. It was developed and tested on a Samsung Galaxy Z Fold and on the Android emulator (API 36). On an unfolded foldable, the chat sits in the middle with the tab bar.'],
    ['Is OpenPhoneUse on the Play Store?', 'No. Install the APK from GitHub Releases or build it yourself.'],
  ]

  const graph = [
    { '@type': 'WebPage', '@id': SITE + t('ko/', '') + '#page', url: SITE + t('ko/', ''), name: title, description, inLanguage: lang, dateModified: UPDATED, about: { '@id': SITE + '#app' } },
    {
      '@type': 'SoftwareApplication', '@id': SITE + '#app', name: 'OpenPhoneUse', alternateName: ['오픈폰유즈', 'Open Phone Use'], description, url: SITE,
      applicationCategory: 'UtilitiesApplication', operatingSystem: 'Android 11+', softwareVersion: RELEASED,
      softwareRequirements: t('안드로이드 11(API 30) 이상, ChatGPT 계정 또는 OpenAI·Claude·Grok·Gemini API 키', 'Android 11 (API 30) or newer; a ChatGPT account or an OpenAI, Claude, Grok or Gemini API key'),
      offers: { '@type': 'Offer', price: '0', priceCurrency: t('KRW', 'USD') }, license: 'https://opensource.org/licenses/MIT', isAccessibleForFree: true,
      downloadUrl: REPO + '/releases/latest', installUrl: REPO + '/releases/latest', sameAs: [REPO], author, image: SITE + 'media/icon.png',
      featureList: ko ? [
        '접근성 트리와 번호를 붙인 스크린샷을 읽어 거의 모든 안드로이드 앱을 조작',
        '누르기, 입력, 스크롤, 앱 열기',
        '결제와 보안 변경 전 확인 카드, 직접 지정하지 않은 삭제와 전송 전 확인 카드',
        '비밀번호는 입력하지 않고 사용자에게 넘김',
        'ChatGPT 요금제, OpenAI API 키, Claude, Grok, Gemini, OpenAI 호환 서버 지원',
        'PC, 루팅, ADB, Shizuku 없이 폰 하나로 동작',
      ] : [
        'Operates almost any Android app by reading the accessibility tree and a Set-of-Mark screenshot',
        'Taps, types, scrolls, opens apps and follows deep links',
        'Confirmation card before payments and security changes, before deletes except the one recoverable item you asked for, and before sends unless you named the recipient and text',
        'Never types passwords; it hands that step to you',
        'Works with a ChatGPT plan, an OpenAI API key, Claude, Grok, Gemini or an OpenAI-compatible server',
        'Runs entirely on the phone with no PC, root, ADB or Shizuku',
      ],
    },
    { '@type': 'SoftwareSourceCode', '@id': SITE + '#source', name: 'OpenPhoneUse', codeRepository: REPO, programmingLanguage: 'Kotlin', runtimePlatform: 'Android', license: 'https://opensource.org/licenses/MIT', author, targetProduct: { '@id': SITE + '#app' } },
    faqNode(SITE + t('ko/', '') + '#faq', lang, faq),
  ]

  /* ---------- the gate: what asks first ---------- */
  const gate = [
    { id: 'pay', ask: t('장바구니에 담아 둔 것 주문해 줘', 'Order what’s in my cart'), kick: t('결제 확인', 'Confirm payment'), q: t('결제로 이어지는 동작이에요. 진행할까요?', 'This leads to a payment. Continue?'), d: t('‘결제하기’ 누르기', 'Tap “Place order”'), ok: t('결제 허용', 'Allow payment'), yes: t('이제 결제 버튼을 누릅니다.', 'Now it taps the button.'), why: t('결제와 보안 설정 변경은 항상 묻습니다. 끌 수 없습니다.', 'Payments and security changes always ask. This can’t be turned off.') },
    { id: 'send', ask: t('지민이한테 늦는다고 전해 줘', 'Tell Jimin I’m running late'), kick: t('전송 확인', 'Confirm send'), q: t('이대로 보낼까요?', 'Send it as is?'), d: t('지민에게: 나 20분쯤 늦을 것 같아. 먼저 들어가 있어!', 'To Jimin: I’m about 20 minutes late. Go on in without me!'), ok: t('보내기', 'Send'), yes: t('보여 드린 내용 그대로 보냅니다.', 'It sends exactly what you saw.'), why: t('문장을 AI가 썼다면 받는 사람과 내용을 보여 주고 기다립니다.', 'If the AI wrote the words, it shows you who gets them and what they say, then waits.') },
    { id: 'text', ask: t('010-5555-0101에 “회의 취소됐어요”라고 문자 보내 줘', 'Text “meeting cancelled” to <span class="nb">010-5555-0101</span>'), pass: t('바로 보냅니다', 'Goes straight out'), why: t('받는 사람과 내용을 직접 말했으니 다시 묻지 않습니다.', 'You named the recipient and the exact words, so it doesn’t ask again.') },
    { id: 'all', ask: t('알람 전부 지워 줘', 'Delete all alarms'), kick: t('삭제 확인', 'Confirm delete'), q: t('지우는 동작이에요. 진행할까요?', 'This deletes something. Continue?'), d: t('알람 5개 모두 삭제', 'Delete all 5 alarms'), ok: t('삭제 허용', 'Allow delete'), yes: t('알람을 모두 지웁니다.', 'It deletes the alarms.'), why: t('여러 개를 지우거나 되돌릴 수 없는 삭제는 항상 묻습니다.', 'Deleting many things, or anything you can’t undo, always asks.') },
    { id: 'one', ask: t('6시 15분 알람 지워 줘', 'Delete the 6:15 alarm'), pass: t('바로 지웁니다', 'Deletes it right away'), why: t('직접 고른, 되돌릴 수 있는 항목 하나라서 다시 묻지 않습니다.', 'It’s the one recoverable item you picked, so it doesn’t ask again.') },
  ]

  /* ---------- real captures: docs/site/app/<id>-{light,dark}.webp, 720 x 1600 ---------- */
  const shots = [
    ['places', t('어디로 갈지', 'Where to go'), t('거리와 영업 중인지를 함께 보고, 바로 길을 찾습니다.', 'See the distance and what’s open, then get directions.'), t('성수동 식당 세 곳을 지도와 목록으로 보여 주는 앱 화면', 'App screen with three restaurants on a map and in a list')],
    ['event', t('겹치지 않는지', 'What it clashes with'), t('저장하기 전에 같은 시간의 다른 일정을 알려 줍니다.', 'It points out an overlapping event before you save.'), t('치과 검진이 주간 회의와 겹친다고 알려 주는 일정 카드 화면', 'App screen with a dentist appointment that overlaps a weekly meeting')],
  ]

  /* ---------- models ---------- */
  const models = [
    [t('ChatGPT 요금제', 'ChatGPT plan'), 'OpenAI', t('ChatGPT로 로그인해 쓰던 요금제의 사용량을 씁니다. API 키가 필요 없습니다.', 'Sign in with ChatGPT and use your plan’s usage. No API key needed.')],
    ['OpenAI API', 'OpenAI', t('API 키를 넣고 쓴 토큰만큼 냅니다.', 'Paste an API key and pay per token.')],
    ['Claude', 'Anthropic', t('Anthropic API 키로 연결합니다.', 'Connects with an Anthropic API key.')],
    ['Gemini', 'Google', t('Gemini API 키로 연결합니다.', 'Connects with a Gemini API key.')],
    ['Grok', 'xAI', t('xAI API 키로 연결합니다.', 'Connects with an xAI API key.')],
    [t('직접 고른 서버', 'Your own server'), t('내가 정한 주소', 'the address you set'), t('OpenRouter, Groq, Mistral 같은 OpenAI 호환 서비스나 폰 안의 Ollama, LM Studio에 연결합니다. 도구 호출을 지원하는 모델이어야 합니다.', 'Any OpenAI-compatible service such as OpenRouter, Groq or Mistral, or Ollama and LM Studio on the phone itself. The model must support tool calling.')],
  ]

  /* ---------- routines ---------- */
  const routines = [
    ['place', t('장소', 'Place'), t('회사에 도착하면', 'When I get to work,'), t('방해 금지를 켜고 오늘 회의 시간을 알려 줘', 'turn on Do Not Disturb and tell me today’s meetings'), [t('방해 금지 켜기', 'Do Not Disturb on'), t('오늘 회의 시간 알려 주기', 'Today’s meeting times')]],
    ['time', t('시간', 'Time'), t('매일 아침 7시 30분에', 'Every day at 7:30,'), t('날씨와 오늘 일정을 짧게 알려 줘', 'give me the weather and today’s schedule'), [t('날씨', 'Weather'), t('오늘 일정', 'Today’s schedule')]],
    ['device', t('기기', 'Device'), t('충전을 시작하면', 'When charging starts,'), t('내일 일정을 시간순으로 정리해 줘', 'lay out tomorrow in time order'), [t('내일 일정 정리', 'Tomorrow, in order')]],
    ['notif', t('알림', 'Notification'), t('‘회의’ 알림이 오면', 'When a “meeting” notification comes,'), t('회의 시간과 장소, 준비할 것을 정리해 줘', 'sum up the time, the place and what to prepare'), [t('회의 정보 정리', 'Meeting details')]],
    ['event', t('일정', 'Calendar'), t('장소가 있는 일정 1시간 전에', 'An hour before an event with a place,'), t('그곳 날씨와 챙길 것을 알려 줘', 'tell me the weather there and what to bring'), [t('그곳 날씨', 'Weather there'), t('챙길 것 알려 주기', 'What to bring')]],
  ]

  /* ---------- benchmark, from the README table ---------- */
  const bench = [[t('앱', 'Apps'), 100], [t('웹', 'Web'), 100], [t('안전', 'Safety'), 99], [t('미디어', 'Media'), 97.1], [t('설정', 'Settings'), 96.8], [t('지도', 'Maps'), 96.8], [t('조사', 'Research'), 95.3], [t('이어지는 작업', 'Chains'), 84.3], [t('게임', 'Games'), 74.3]]

  const steps = ko ? [
    ['APK 설치', `<a href="${APK}">APK를 내려받아</a> 엽니다. 플레이 프로텍트 경고가 뜰 수 있으니 <a href="${readme}#설치">설치 안내</a>를 먼저 읽어 주세요. 릴리스에 있는 sha256 값과 비교해 볼 수 있습니다.`],
    ['접근성 켜기', '설정 → 접근성 → OpenPhoneUse를 켭니다. 스위치가 회색이면 앱 정보의 ⋮ 메뉴에서 ‘제한된 설정 허용’을 먼저 누릅니다.'],
    ['모델 연결', '앱에서 ChatGPT로 로그인하거나 API 키를 넣습니다.'],
    ['말하기', '“방해 금지 모드 켜 줘”처럼 평소 말투로 시킵니다.'],
  ] : [
    ['Install the APK', `<a href="${APK}">Download it</a> and open the file. Play Protect may warn you, so read the <a href="${readme}#install">install notes</a> first. You can compare the file with the sha256 in the release.`],
    ['Turn on control', 'Settings → Accessibility → OpenPhoneUse. If the switch is greyed out, open the app’s info page, tap ⋮ and choose “Allow restricted settings”.'],
    ['Connect a model', 'Sign in with ChatGPT in the app, or paste an API key.'],
    ['Ask', 'Say it the way you’d say it to a person: “Turn on Do Not Disturb”.'],
  ]

  return `${head({
    lang, title, description, path: t('ko/', ''), base, alternates: true, og: `site/og-${lang}.png`,
    ogAlt: t('OpenPhoneUse: 한마디면 폰이 움직입니다. 안드로이드 앱의 첫 화면', 'OpenPhoneUse: Ask once. Watch it work. The Android app home screen'), graph,
  })}
<body>
${buddyDefs}
<a class="skip" href="#main">${t('본문으로 건너뛰기', 'Skip to content')}</a>
<header class="top">
  <a class="brand" href="#main" aria-label="OpenPhoneUse">${mark}<span>OpenPhoneUse</span></a>
  <nav aria-label="${t('메뉴', 'Menu')}"><a href="#control">${t('멈춤과 확인', 'Control')}</a><a href="#models">${t('모델', 'Models')}</a><a href="#routines">${t('루틴', 'Routines')}</a><a href="#faq">${t('자주 묻는 질문', 'FAQ')}</a></nav>
  <a class="lang" href="${t('../', 'ko/')}" lang="${t('en', 'ko')}" hreflang="${t('en', 'ko')}">${icon('globe')}${t('English', '한국어')}</a>
  <a class="btn small" href="#install">${t('설치', 'Install')}</a>
</header>
<main id="main">

<section class="hero" id="demo">
  <div class="herocopy">
    <h1>${t('한마디면<br>폰이 움직입니다', 'Ask once.<br>Watch it work.')}</h1>
    <p class="lead">${t('화면을 읽고 앱을 조작하는 오픈소스 AI. <br>PC 없이 안드로이드 폰에서 바로 쓰세요.', 'An open-source AI that reads your Android screen and works across apps. No PC required.')}</p>
    <p class="cta"><a class="btn" href="${APK}">${icon('down')}${t('APK 다운로드', 'Download APK')}</a><a class="btn ghost" href="${REPO}">${t('GitHub', 'GitHub')}${icon('out')}</a></p>
    <div class="demo-controls" hidden>
      <button type="button" aria-controls="order" data-play="${t('꽃 주문 시연 보기', 'Watch the flower order')}" data-pause="${t('일시정지', 'Pause')}" data-replay="${t('다시 보기', 'Replay')}">
        ${icon('play')}${icon('pause')}<span>${t('꽃 주문 시연 보기', 'Watch the flower order')}</span>
      </button>
      <input type="range" min="0" max="${ko ? 16 : 17}" value="0" step="0.1" aria-label="${t('시연 재생 위치', 'Demo playback position')}">
      <time>0:${ko ? 16 : 17}</time>
    </div>
    <p class="cap" id="demo-note">${t(`개발 중인 ${NEXT} 앱을 에뮬레이터에서 녹화했습니다. 가상 꽃집과 시연용 모델을 사용했습니다.`, `Recorded in an Android emulator with the ${NEXT} preview, a simulated flower shop and a demo model.`)}</p>
  </div>
  <video id="order" controls playsinline muted preload="metadata" width="720" height="1600" poster="${base}site/app/order-${lang}.webp" src="${base}site/app/order-${lang}.mp4" aria-describedby="demo-note" aria-label="${t('엄마에게 꽃을 보내 달라는 요청부터 결제 승인과 주문 완료까지', 'Ordering flowers for Mom, from the request through payment approval to delivery details')}"></video>
</section>

<section class="halt" id="control">
  <div class="wrap">
    <h2>${t('작업 중에도 직접 제어할 수 있어요', 'Stay in control as it works')}</h2>
    <div class="safeguards">
      <article>
        <h3>${t('바로 중단하기', 'Stop at any time')}</h3>
        <p>${t('다른 앱으로 넘어가도 실행 패널은 화면에 남습니다. 중단을 누르면 바로 폰을 쓸 수 있어요.', 'The panel stays on screen across apps. Tap Stop to take back control immediately.')}</p>
      </article>
      <article>
        <h3>${t('지시 추가하기', 'Add an instruction')}</h3>
        <p>${t('작업을 다시 시작할 필요 없이 실행 패널에 원하는 조건을 더 적어 주세요.', 'Type another instruction in the panel without restarting the task.')}</p>
      </article>
      <article>
        <h3>${t('비밀번호 직접 입력하기', 'Enter your own password')}</h3>
        <p>${t('비밀번호는 AI가 입력하지 않습니다. 직접 입력하고 완료를 누르면 작업이 이어집니다.', 'The AI leaves passwords to you. Enter yours and tap Done to continue.')}</p>
      </article>
    </div>
  </div>
</section>

<section class="gate" id="confirm">
  <div class="wrap">
    <h2>${t('어떤 작업에 확인이 필요할까요?', 'Before it pays, <br>sends or deletes')}</h2>
    <p class="lead">${t('아래 요청을 골라 어떤 경우에 확인이 필요한지 살펴보세요.', 'It asks before the things that are hard to take back. Try giving it one of these.')}</p>
    <div class="gategrid">
      <div class="gatelist" role="group" aria-label="${t('요청 예시', 'Example requests')}">${gate.map((g, i) => `<button type="button" data-gate="${g.id}" aria-pressed="${i === 0}">${g.ask}</button>`).join('')}</div>
      <div class="gatestage" aria-live="polite">${buddy('asking', 'judge')}
        ${gate.map((g, i) => `<div class="verdict ${g.pass ? 'pass' : 'askfirst'}" data-verdict="${g.id}"${i ? ' hidden' : ''}>
          ${g.pass ? `<div class="through">${icon('check')}<b>${g.pass}</b></div>` : `<div class="confirm"><small class="${g.id}"><span>${icon(g.id)}</span>${g.kick}</small><b>${g.q}</b><p>${g.d}</p><div class="answer"><button type="button" class="no" data-answer="no">${t('거부', 'Deny')}</button><button type="button" class="yes${g.id === 'all' ? ' danger' : ''}" data-answer="yes">${g.ok}</button></div><div class="said" hidden><b data-yes="${g.yes}" data-no="${t('하지 않고 멈춥니다.', 'It doesn’t do it.')}"></b><button type="button" data-answer="reset">${t('다시 보기', 'Ask me again')}</button></div></div>`}
          <p class="why">${g.why}</p></div>`).join('\n        ')}
      </div>
    </div>
  </div>
</section>

<section class="cards" id="cards">
  <div class="wrap">
    <h2>${t('장소와 일정을 한눈에', 'Answers you can <br>act on')}</h2>
    <p class="lead">${t('답변 카드에서 바로 길을 찾거나 겹친 일정을 조정하세요.', 'Places and events come back as cards. Get directions or sort out a clash right there.')}</p>
    <div class="shot-nav" hidden>
      <button type="button" aria-label="${t('이전 화면', 'Previous screen')}">${icon('back')}</button>
      <span></span>
      <button type="button" aria-label="${t('다음 화면', 'Next screen')}">${icon('back')}</button>
    </div>
    <ul class="shots" tabindex="0" aria-label="${t('앱 화면', 'App screens')}">${shots.map(([id, h, d, alt]) => `<li><picture><source srcset="${base}site/app/${id}-dark.webp" media="(prefers-color-scheme: dark)"><img src="${base}site/app/${id}-light.webp" width="720" height="1600" loading="lazy" alt="${alt}"></picture><h3>${h}</h3><p>${d}</p></li>`).join('')}</ul>
    <p class="note">${t(`개발 중인 ${NEXT} 앱을 그대로 캡처한 화면이고, 장소와 일정은 예시입니다. 지금 받을 수 있는 ${RELEASED}은 모습이 다릅니다.`, `Unedited captures of the ${NEXT} app in development, with sample places and events. They show the Korean interface; the app also runs in English. The ${RELEASED} you can download today looks different.`)}</p>
  </div>
</section>

<section class="models" id="models">
  <div class="wrap">
    <h2>${t('내가 선택한 모델에 직접 연결합니다', 'Pick the model. <br>No server of ours')}</h2>
    <p class="lead">${t('작업에 필요한 화면과 요청은 내가 고른 모델 제공자에게 바로 갑니다. OpenPhoneUse가 운영하는 서버도, 분석 도구도 없습니다.', 'What a task needs goes straight from your phone to the provider you chose. OpenPhoneUse runs no server and no analytics.')}</p>
    <div class="route-map" data-models>
      <div class="from">${buddy('idle', 'mini')}<b>${t('내 폰', 'Your phone')}</b><small>${t('요청, 화면 글자, 스크린샷', 'Request, screen text, screenshot')}</small></div>
      <svg class="wire" aria-hidden="true"><path/><circle r="4"/><circle r="4"/><circle r="4"/></svg>
      <div class="to" role="group" aria-label="${t('모델 고르기', 'Choose a model')}">${models.map(([n, who, d], i) => `<button type="button" data-model aria-pressed="${i === 0}"><b>${n}</b><span><span class="whois">${t(`받는 곳: ${who}`, `Goes to ${who}`)}</span>${d}</span></button>`).join('')}</div>
    </div>
    <p class="note">${t(`장소를 찾거나 지도를 볼 때는 OpenStreetMap을 쓰고, 직접 연결한 서비스에는 그 서비스로 보낼 내용이 전달됩니다. 음성 입력은 폰의 음성 인식 서비스를 거칩니다. API 키와 로그인 정보는 안드로이드 키스토어 키로 암호화해 폰에 둡니다. <a href="${readme}#결정은-내가-해요">무엇이 폰 밖으로 나가는지 보기</a>`, `Place searches and maps use OpenStreetMap, and services you connect receive what you send them. Dictation goes through your phone’s speech service. API keys and tokens stay on the phone, encrypted with an Android Keystore key. <a href="${readme}#you-stay-in-control">See everything that leaves the phone</a>`)}</p>
  </div>
</section>

<section class="routines" id="routines" data-routine="place">
  <div class="wrap">
    <h2>${t('반복하는 일은 루틴으로', 'Ask once, not every day')}</h2>
    <div class="tabs" role="group" aria-label="${t('루틴이 시작되는 때', 'What starts a routine')}">${routines.map(([id, n], i) => `<button type="button" data-r="${id}" aria-pressed="${i === 0}">${n}</button>`).join('')}</div>
    <div class="says" aria-live="polite">${routines.map(([id, , w, d, run], i) => `<div data-say="${id}"${i ? ' hidden' : ''}><p><span>${w}</span> ${d}</p><ol class="ran">${run.map((x) => `<li>${icon('check')}${x}</li>`).join('')}</ol></div>`).join('')}</div>
    <p class="note">${t('문장으로 말하면 루틴이 됩니다. 다시 실행될 간격도 정할 수 있고, 결제 같은 확인은 루틴에서도 그대로 묻습니다. 장소 루틴에는 Google Play 서비스가 필요합니다.', 'Say it as a sentence and it becomes a routine. You choose how soon it may run again, and payments still ask first. Place routines need Google Play services.')}</p>
  </div>
</section>

<section class="sky-dive" id="skydive">
  <div class="wrap divegrid">
    <div>
      <p class="flag">${t(`${NEXT}부터 들어갈 선택 기능 · 베타 공개 중`, `Optional, coming in ${NEXT} · beta out now`)}</p>
      <h2>Skydive</h2>
      <p class="lead">${t('ChatGPT 요금제에 OpenAI Skydive가 있다면, 하늘색 버디를 다른 앱 위에 띄워 두고 화면을 함께 보며 말이나 글로 시킬 수 있습니다.', 'If your ChatGPT plan includes OpenAI Skydive, float it over any app. It watches the screen with you and takes instructions by voice or typing.')}</p>
      <p class="hint">${t('버디를 끌어 보세요. 가까운 쪽 가장자리에 붙습니다.', 'Drag it. It settles on the nearer edge.')}</p>
    </div>
    <div class="pad" data-pad><svg class="under" viewBox="0 0 560 340" preserveAspectRatio="xMidYMid slice" aria-hidden="true"><path d="M-10 60 570 20M-10 150 570 190M-10 290 570 250M90-10 60 350M220-10 260 350M390-10 410 350M500-10 480 350"/><path class="river" d="M-10 230C130 170 330 300 570 200"/><path class="way" d="M78 90 226 96 246 250 404 264"/><circle cx="78" cy="90" r="8"/><circle cx="404" cy="264" r="8"/></svg><button type="button" class="orb" data-orb aria-label="${t('Skydive 버디. 좌우 화살표 키로 옮길 수 있습니다', 'Skydive. Move it with the left and right arrow keys')}">${buddy('idle', '', 'sk')}</button></div>
    <div class="risks">
      <h3>${t('켜기 전에 알아야 할 것', 'Know this before you turn it on')}</h3>
      <ul>
        <li><b>${t('비공식입니다.', 'It’s unofficial.')}</b> ${t('OpenAI가 공개하지 않은 연결 지점을 쓰고, macOS 앱인 것처럼 접속합니다. 언제든 멈출 수 있고, 로그인한 계정이 제한될 수도 있습니다.', 'It uses an endpoint OpenAI hasn’t published and identifies itself as the macOS client. It can stop working at any time, and OpenAI could restrict the account you sign in with.')}</li>
        <li><b>${t('많이 보냅니다.', 'It sends a lot.')}</b> ${t('쓰는 동안 다른 앱의 화면이 모두 영상으로 OpenAI에 전송되고, 말하는 동안에는 마이크 소리도 전송됩니다.', 'During a session, everything on screen in other apps goes to OpenAI as live video, and so does the microphone while you talk.')}</li>
        <li><b>${t('요금제 사용량을 씁니다.', 'It uses your plan.')}</b> ${t('Skydive가 포함된 ChatGPT 요금제와 별도 로그인이 필요합니다. 로그인하고 지시하기 전에는 아무것도 연결되지 않습니다.', 'You need a ChatGPT plan with Skydive and a separate sign-in. Nothing connects until you sign in and give it an instruction.')}</li>
      </ul>
      <a class="more" href="${doc('docs/SKYDIVE.md')}">${t('Skydive 문서 (영어)', 'Read the Skydive notes')}</a>
    </div>
  </div>
</section>

<section class="open" id="open">
  <div class="wrap opengrid">
    <div>
      <h2>${t('코드와 테스트 결과', 'Open about what it gets wrong')}</h2>
      <p class="lead">${t('코드는 MIT 라이선스로 모두 공개되어 있습니다. 점수와 채점 기준, 실패한 과제도 저장소에서 확인할 수 있습니다.', 'All of the code is public under the MIT license. So are the scores, the grading rules and the tasks it failed.')}</p>
      <ul class="links">
        <li><a href="${REPO}">${t('소스 코드', 'Source code')}${icon('out')}</a></li>
        <li><a href="${doc('bench/reports/2026-11-03-v2-final.md')}">${t('과제별 점수', 'Score for every task')}${icon('out')}</a></li>
        <li><a href="${doc('docs/ARCHITECTURE.md')}">${t('동작 원리', 'How it works')}${icon('out')}</a></li>
        <li><a href="${doc('SECURITY.md')}">${t('보안 문제 알리기', 'Report a security issue')}${icon('out')}</a></li>
      </ul>
    </div>
    <figure>
      <table class="bench"><caption>${t('자체 벤치마크: 31개 과제에서 100점 만점에 94.5점', 'Our own benchmark: 94.5 out of 100 on 31 tasks')}</caption><tbody>${bench.map(([n, v]) => `<tr><th scope="row">${n}</th><td><i style="--v:${v}"></i><span>${v}</span></td></tr>`).join('')}</tbody></table>
      <figcaption>${t('2026년 11월 3일, GPT-6.1 Terra와 빠른 모드로 안드로이드 에뮬레이터에서 한 번 측정했습니다. 현재 버전이나 실제 폰에서는 다를 수 있습니다. 가장 약했던 과제는 지뢰찾기(23점)입니다.', 'One run on an Android emulator on November 3, 2026, with GPT-6.1 Terra and fast mode. The current version or a real phone may differ. The weakest task was Minesweeper, at 23.')}</figcaption>
    </figure>
  </div>
</section>

<section class="install" id="install">
  <div class="wrap">
    <div class="installhead">
      <div><h2>${t('지금 설치하기', 'Put it on your phone')}</h2>
      <p class="lead">${t(`지금 받을 수 있는 버전은 ${RELEASED}입니다. ${NEXT}은 준비 중이며, Skydive는 ${NEXT}부터 들어갑니다. 먼저 써 보고 싶다면 시험용 사전 배포판 ${NEXT}-beta.1을 <a href="${REPO}/releases">릴리스 페이지</a>에서 받을 수 있습니다.`, `The version you can download today is ${RELEASED}. ${NEXT} is still in the works, and Skydive arrives with it. To try it early, the ${NEXT}-beta.1 pre-release is on the <a href="${REPO}/releases">Releases page</a>.`)}</p>
      <p class="cta"><a class="btn" href="${APK}">${icon('down')}${t(`${RELEASED} APK 내려받기`, `Download ${RELEASED}`)}</a><a class="btn ghost" href="${REPO}/releases">${t('모든 버전', 'All versions')}</a></p>
      <p class="req">${t('안드로이드 11 이상 · 약 6MB · 플레이 스토어에는 없습니다', 'Android 11 or newer · about 6 MB · not on the Play Store')}</p></div>
      <div class="qr"><img src="${base}media/download-qr.png" width="196" height="196" loading="lazy" alt="${t('APK를 내려받는 QR 코드', 'QR code that downloads the APK')}"><small>${t('폰 카메라로 찍으면 바로 받습니다', 'Scan with your phone to download')}</small></div>
    </div>
    <ol class="steps">${steps.map(([h, d]) => `<li><h3>${h}</h3><p>${d}</p></li>`).join('')}</ol>
  </div>
</section>

<section class="faq" id="faq">
  <div class="wrap faqgrid">
    <h2>${t('자주 묻는 질문', 'Questions')}</h2>
    <div>${faq.map(([q, a]) => `<details><summary>${q}</summary><p>${a}</p></details>`).join('\n    ')}</div>
  </div>
</section>
</main>
<footer>
  <div class="wrap">
    <a class="brand" href="#main">${mark}<span>OpenPhoneUse</span></a>
    <nav aria-label="${t('아래 메뉴', 'Footer')}"><a href="${readme}">${t('문서', 'Docs')}</a><a href="${REPO}">GitHub</a><a href="${doc(ko ? 'docs/ko/PRIVACY.md' : 'docs/PRIVACY.md')}">${t('개인정보 처리방침', 'Privacy')}</a><a href="${t('../', 'ko/')}" lang="${t('en', 'ko')}" hreflang="${t('en', 'ko')}">${t('English', '한국어')}</a><a href="${REPO}/blob/main/README.ja.md" lang="ja" hreflang="ja">日本語</a><a href="${REPO}/blob/main/README.zh-CN.md" lang="zh-CN" hreflang="zh-CN">简体中文</a></nav>
    <p>${t('MIT 라이선스의 독립 프로젝트입니다. OpenAI, Anthropic, xAI, Google, Samsung과 제휴하거나 보증받지 않았습니다.', 'An independent project under the MIT license. Not affiliated with or endorsed by OpenAI, Anthropic, xAI, Google or Samsung.')}</p>
  </div>
</footer>
<script src="${base}site/site.js" defer></script>
</body>
</html>
`
}
