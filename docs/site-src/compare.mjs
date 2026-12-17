// The Korean comparison with Click. The facts and their date come from the original page; check them again before changing UPDATED.
import { SITE, REPO, APK, RELEASED, mark, buddyDefs, icon, head, author, faqNode } from './common.mjs'

const PATH = 'ko/click-vs-openphoneuse/'
const CHECKED = '2026-12-17'
const title = '클릭(Click) vs OpenPhoneUse: 모바일 유즈 AI 앱 비교'
const description = '모바일 유즈 AI 앱 클릭(Click)과 오픈소스 대안 OpenPhoneUse를 설치, 비용, AI 모델, 전화 기능, 확인 절차, 오픈소스 여부로 비교했습니다. 2026년 12월 17일 기준.'

const rows = [
  ['하는 일', '안드로이드 앱 화면을 보고 대신 조작', '휴대폰 앱을 대신 조작, 전화 걸기·받기, 웹페이지 생성'],
  ['지원 기기', '안드로이드 11 이상', '갤럭시(구글 플레이). 아이폰은 출시 소식 신청'],
  ['설치', 'GitHub에서 APK 직접 설치', '구글 플레이'],
  ['화면 조작 방식', '안드로이드 접근성 서비스 + 스크린샷', '안드로이드 접근성 서비스 + 필요할 때 화면 캡처'],
  ['비용', '앱 무료. AI 사용료는 내 ChatGPT 요금제나 API 키로 부담', '무료. 일일 사용 한도 있음'],
  ['AI 모델', 'ChatGPT, Claude, Gemini, Grok, OpenAI 호환 서버 중 직접 선택', '“최신 AI 모델”. 모델 이름은 안내 없음'],
  ['전화번호·통화', '없음', '사용자별 070 번호로 발신·수신'],
  ['소스 공개', '공개(MIT 라이선스)', '안내 없음'],
  ['개발사 서버', '없음. 화면은 내가 고른 모델 제공자에게 전송', '클라우드 처리 선택지 있음(앱 연동을 지원하는 업무)'],
  ['결제 전 확인', '항상 확인', '돈이 드는 작업은 실행 전에 확인'],
  ['작업 중 중지', '가능', '가능'],
  ['잠금 상태에서 작업', '화면을 조작하는 작업은 불가', '잠금 해제 방법을 등록하면 가능'],
  ['비밀번호', '입력하지 않고 사용자에게 넘김', '금융 앱 등의 비밀번호·생체 인증은 사용자가 직접'],
  ['외부 보안 심사', '받지 않음. 소스를 직접 검토 가능', 'SOC 2 Type II, Google CASA'],
  ['공개 벤치마크', '94.5/100(31개 과제, 에뮬레이터 1회, 2026년 11월 3일)', '안내 없음'],
]
const faq = [
  ['클릭의 오픈소스 대안이 있나요?', '네. OpenPhoneUse는 클릭처럼 안드로이드에서 모바일 유즈를 하는 AI 앱이며, MIT 라이선스로 소스를 공개합니다. 다만 070 전화번호와 통화 기능은 없고, AI 모델은 ChatGPT 요금제나 API 키로 직접 연결해야 합니다.'],
  ['클릭과 OpenPhoneUse 중 무엇이 더 저렴한가요?', '모델 사용료까지 따지면 클릭이 더 저렴할 수 있습니다. 클릭은 일일 한도 안에서 무료이고, OpenPhoneUse는 앱은 무료지만 AI 사용료를 모델 제공자에게 냅니다. 이미 ChatGPT 요금제를 쓰고 있다면 그 사용량으로 OpenPhoneUse를 쓸 수 있습니다.'],
  ['아이폰에서 쓸 수 있는 앱은 어느 쪽인가요?', '2026년 12월 17일 기준으로 둘 다 아이폰에서 바로 설치할 수 없습니다. 클릭은 아이폰 출시 소식 신청을 받고 있고, OpenPhoneUse는 안드로이드 전용입니다.'],
]

export function compare() {
  const url = SITE + PATH
  const graph = [
    { '@type': 'WebPage', '@id': url, url, name: title, description, inLanguage: 'ko', dateModified: CHECKED, about: { '@id': SITE + '#app' }, author, breadcrumb: { '@id': url + '#breadcrumb' } },
    { '@type': 'BreadcrumbList', '@id': url + '#breadcrumb', itemListElement: [
      { '@type': 'ListItem', position: 1, name: 'OpenPhoneUse', item: SITE + 'ko/' },
      { '@type': 'ListItem', position: 2, name: '클릭과 비교', item: url },
    ] },
    faqNode(url + '#faq', 'ko', faq),
  ]
  return `${head({ lang: 'ko', title, description, path: PATH, base: '../../', og: 'site/og-ko.png', ogAlt: 'OpenPhoneUse: 한마디면 폰이 움직입니다. 폰 화면 안에서 AI가 앱을 조작하는 모습', graph })}
<body>
${buddyDefs}
<a class="skip" href="#main">본문으로 건너뛰기</a>
<header class="top">
  <a class="brand" href="../">${mark}<span>OpenPhoneUse</span></a>
  <nav aria-label="메뉴"><a href="../#control">멈춤과 확인</a><a href="../#models">모델</a><a href="../#routines">루틴</a><a href="../#faq">질문</a><a href="${REPO}">GitHub</a></nav>
  <a class="lang" href="../../" lang="en" hreflang="en">English</a>
  <a class="btn small" href="../#install">설치</a>
</header>
<main id="main" class="doc">
  <nav class="crumb" aria-label="현재 위치"><a href="../">OpenPhoneUse</a> › 클릭과 비교</nav>
  <h1>클릭(Click)과 OpenPhoneUse 비교</h1>
  <p class="lead">둘 다 안드로이드 화면을 AI가 직접 조작하는 모바일 유즈 앱입니다. 설치가 쉽고 전화까지 맡기려면 클릭, AI 모델을 직접 고르고 소스를 확인하려면 OpenPhoneUse가 맞습니다.</p>
  <p class="fine">이 글은 OpenPhoneUse 개발자가 썼습니다. 클릭에 대한 내용은 2026년 12월 17일 <a href="https://clickapp.io/">클릭 홈페이지</a>와 <a href="https://play.google.com/store/apps/details?id=com.trymiller.mobile&amp;hl=ko">구글 플레이 소개</a>에서 확인했고, 직접 성능을 시험해 비교하지는 않았습니다. “안내 없음”은 두 곳에서 해당 내용을 찾지 못했다는 뜻입니다.</p>
  <section id="table">
    <h2>한눈에 비교</h2>
    <table class="vs">
      <thead><tr><th scope="col">항목</th><th scope="col">OpenPhoneUse</th><th scope="col">클릭(Click)</th></tr></thead>
      <tbody>${rows.map(([h, a, b]) => `
        <tr><th scope="row">${h}</th><td data-n="OpenPhoneUse">${a}</td><td data-n="클릭(Click)">${b}</td></tr>`).join('')}
      </tbody>
    </table>
  </section>
  <div class="fit">
    <section id="choose-openphoneuse">
      <h2>OpenPhoneUse가 맞는 경우</h2>
      <ul>
        <li>이미 ChatGPT 요금제를 쓰고 있거나 Claude, Gemini, Grok API 키가 있을 때</li>
        <li>화면을 읽는 앱의 소스를 직접 확인하거나 고쳐 쓰고 싶을 때</li>
        <li>개발사 서버를 거치지 않고 내가 고른 모델 제공자와 바로 연결하고 싶을 때</li>
        <li>갤럭시가 아닌 안드로이드 11 이상 폰을 쓸 때(기종별로 동작이 다를 수 있습니다)</li>
      </ul>
    </section>
    <section id="choose-click">
      <h2>클릭이 맞는 경우</h2>
      <ul>
        <li>플레이 스토어에서 바로 설치하고 싶을 때</li>
        <li>API 키나 AI 요금제 없이 무료로 쓰고 싶을 때</li>
        <li>070 번호로 전화를 걸고 받는 일까지 맡기고 싶을 때</li>
        <li>자는 동안처럼 폰이 잠긴 상태에서도 일을 맡기고 싶을 때</li>
        <li>SOC 2 같은 외부 보안 심사가 필요할 때</li>
      </ul>
    </section>
  </div>
  <section id="faq">
    <h2>자주 묻는 질문</h2>
    ${faq.map(([q, a]) => `<details open><summary>${q}</summary><p>${a}</p></details>`).join('\n    ')}
  </section>
  <p class="cta" style="margin-top:56px"><a class="btn" href="${APK}">${icon('down')}${RELEASED} APK 내려받기</a><a class="btn ghost" href="${REPO}/blob/main/README.ko.md#설치">설치 방법</a></p>
  <p class="fine" style="margin-top:28px">틀리거나 바뀐 내용이 있으면 <a href="${REPO}/issues">GitHub 이슈</a>로 알려 주세요. 클릭은 주식회사 메모리랩스의 서비스입니다.</p>
</main>
<footer>
  <div class="wrap">
    <a class="brand" href="../">${mark}<span>OpenPhoneUse</span></a>
    <nav aria-label="아래 메뉴"><a href="../">한국어 홈</a><a href="../../" lang="en" hreflang="en">English</a><a href="${REPO}/blob/main/README.ko.md">문서</a><a href="${REPO}/blob/main/SECURITY.md">보안 문제 알리기</a></nav>
    <p>MIT 라이선스의 독립 프로젝트입니다. OpenAI, Anthropic, xAI, Google, Samsung, 주식회사 메모리랩스와 제휴하거나 보증받지 않았습니다.</p>
  </div>
</footer>
</body>
</html>
`
}
