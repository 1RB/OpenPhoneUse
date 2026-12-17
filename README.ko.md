<p align="center"><a href="README.md">English</a> · <b>한국어</b> · <a href="README.ja.md">日本語</a> · <a href="README.zh-CN.md">简体中文</a></p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/hero-ko-dark.webp">
    <img src="docs/media/readme/hero-ko-light.webp" alt="OpenPhoneUse: 말만 하세요. 폰이 알아서 해요. 내 앱을 대신 써 주는 안드로이드 AI 에이전트" width="100%">
  </picture>
</p>

<h1 align="center">OpenPhoneUse: 내 폰을 대신 조작하는 AI 에이전트</h1>

<p align="center">
  <b>OpenPhoneUse는 AI가 안드로이드 폰을 대신 조작해 주는 무료 오픈소스 앱이에요.</b><br>
  하고 싶은 일을 말하면 화면을 읽고, 누르고, 입력하고, 여러 앱을 오가며 끝까지 해내요.
</p>

<p align="center">
  <a href="https://github.com/joungminsung/OpenPhoneUse/releases/latest/download/OpenPhoneUse.apk"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/download-ko-dark.webp"><img src="docs/media/readme/download-ko-light.webp" alt="안드로이드용 OpenPhoneUse 내려받기" height="56"></picture></a>
</p>

<p align="center"><sub>안드로이드 11 이상 · PC, 루트, ADB 필요 없음 · <a href="#설치">설치 방법</a> · <a href="https://joungminsung.github.io/OpenPhoneUse/">웹사이트</a></sub></p>

<!-- RELEASE 1.0.0: 1.0.0을 공개하면 아래 안내를 지우세요. -->
> [!NOTE]
> 지금 내려받을 수 있는 버전은 0.0.10이에요. 이 페이지는 아직 나오지 않은 1.0.0을 설명해요. Skydive는 1.0.0부터 쓸 수 있고, 앱 화면도 달라져요.

## 한 번 말하면, 끝까지

| 이렇게 말하면 | 이렇게 해 줘요 |
|---|---|
| *"자기 전 세팅해 줘. 다크 모드, 방해 금지, 밝기는 제일 어둡게, 알람은 6시 40분."* | 한마디로 네 가지를 모두 맞춰 놔요. |
| *"에어팟 프로 3 가격을 아마존, 베스트바이, 월마트에서 비교해 줘."* | 링크가 달린 가격표와 가장 싼 곳을 알려 줘요. |
| *"아버지가 쓰실 폰이야. 글자랑 화면을 제일 크게 해 줘."* | 글자와 화면 크기를 최대로 키우고 굵은 글씨도 켜요. |
| *"서울역에서 강남역까지 대중교통으로 제일 빠른 길 알려 줘."* | 구글 지도에서 가장 빠른 경로와 대안, 출발할 시각을 정리해 줘요. |
| *"오늘 해 지기 30분 전에 알람 맞춰 줘."* | 일몰 시각을 찾아본 다음 알람을 맞춰요. |
| *"유튜브 알림이 너무 많이 와. 다 꺼 줘."* | 설정을 뒤질 필요 없이 꺼져 있어요. |

[에이전트를 시험할 때 쓰는 과제](docs/BENCHMARK.md)를 짧게 옮긴 거예요.

<!-- APP-CAPTURE 1 (리디자인한 1.0.0 실제 앱): 채팅에서 요청을 끝내고 답한 화면.
     파일: docs/media/readme/app-chat-ko-light.png, app-chat-ko-dark.png. docs/media/ko/의 1.0.0 이전 이미지는 쓰지 마세요. -->

## OpenPhoneUse가 좋은 이유

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/apps-ko-dark.webp"><img src="docs/media/readme/apps-ko-light.webp" alt="쓰던 앱 그대로" width="400"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/ask-ko-dark.webp"><img src="docs/media/readme/ask-ko-light.webp" alt="결제 전엔 꼭 물어봐요" width="400"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/models-ko-dark.webp"><img src="docs/media/readme/models-ko-light.webp" alt="AI는 내가 골라요" width="400"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/open-ko-dark.webp"><img src="docs/media/readme/open-ko-light.webp" alt="소스는 공개, 우리 서버는 없음" width="400"></picture>
</p>

- **쓰던 앱을 그대로 써요.** 사람처럼 화면을 보고 조작하니까, 앱이 따로 연동을 지원하지 않아도 돼요.
- **중요한 일은 먼저 물어봐요.** 결제는 내가 눌러야만 진행돼요. 하던 일은 언제든 멈출 수 있어요.
- **AI는 내가 골라요.** 쓰고 있는 ChatGPT 요금제로 로그인하거나 OpenAI, Claude, Gemini, Grok 또는 [다른 서비스](docs/MODELS.md)의 API 키를 넣으면 돼요.
- **처음부터 끝까지 공개돼 있어요.** 코드는 MIT 라이선스로 공개해요. OpenPhoneUse 계정도, 서버도, 분석 도구도 없어요.

말로도 시킬 수 있고, 알려 준 것을 기억하고, *"회사에 도착하면 무음으로 바꿔 줘"* 같은 루틴도 돌려요.

<!-- APP-CAPTURE 2 (1.0.0 실제 앱): 다른 앱에서 작업하는 동안 중지 버튼이 보이는 화면.
     파일: docs/media/readme/app-running-ko-light.png, app-running-ko-dark.png. -->

## 설치

<table>
<tr>
<td align="center" width="150"><a href="https://github.com/joungminsung/OpenPhoneUse/releases/latest/download/OpenPhoneUse.apk"><img src="docs/media/download-qr.png" alt="OpenPhoneUse APK를 내려받는 QR 코드" width="130"></a></td>
<td><b>폰에서:</b> <a href="https://github.com/joungminsung/OpenPhoneUse/releases/latest/download/OpenPhoneUse.apk">APK를 내려받으세요</a>.<br><b>컴퓨터에서:</b> 폰 카메라로 코드를 찍으세요.<br><sub>항상 최신 배포판을 받아요. <a href="https://github.com/joungminsung/OpenPhoneUse/releases">모든 버전과 체크섬</a></sub></td>
</tr>
</table>

1. **내려받은 파일을 열고** 안드로이드가 물으면 설치를 허용하세요.
2. **화면을 조작하게 해 주세요.** **설정 → 접근성 → OpenPhoneUse**를 켜세요.
3. **AI를 연결하세요.** 앱 설정에서 **ChatGPT로 계속하기**를 누르거나 API 키를 붙여 넣으세요.
4. **시켜 보세요.** 먼저 *"방해 금지 모드 켜 줘"* 라고 해 보세요.

<details>
<summary><b>스위치가 회색이거나 경고가 뜨나요?</b></summary>

- **접근성 스위치가 회색이에요.** 안드로이드 13 이상은 플레이 스토어 밖에서 설치한 앱의 이 스위치를 막아 두는 경우가 많아요. **설정 → 애플리케이션 → OpenPhoneUse → ⋮ → 제한된 설정 허용**을 누른 다음 다시 켜세요.
- **"앱 검사 권장됨"이나 "유해한 앱 차단됨"이 떠요.** Google Play 프로텍트가 띄울 수 있는 경고예요. 구글이 이유를 알려 주지는 않지만, OpenPhoneUse가 강한 권한을 요청하는 것은 사실이에요. 배포판의 `OpenPhoneUse.apk.sha256`과 파일을 비교하거나, 소스를 읽거나, [직접 빌드](CONTRIBUTING.md#set-up-your-machine)해 보고 판단하세요. 계속하려면 "무시하고 설치하기"를 누르고, Play 프로텍트는 켜 두세요.
- **"앱이 설치되지 않았습니다"가 떠요.** 예전 테스트 빌드가 있으면 먼저 지우세요.

</details>

## 결정은 내가 해요

**먼저 물어봐요**

- **결제와 보안 설정 변경:** 항상 물어봐요. 이 확인은 끌 수 없어요.
- **삭제:** 항상 물어봐요. 되돌릴 수 있는 항목 하나를 직접 지워 달라고 했을 때만 바로 지워요.
- **전송:** 받는 사람과 보낼 말을 그대로 알려 준 경우가 아니면 물어봐요. 설정에서 끌 수 있지만, 웹페이지처럼 외부의 글을 읽은 뒤에는 꺼 두어도 물어봐요.
- **비밀번호:** 대신 입력하지 않아요. 폰을 넘겨주고 기다려요.

<!-- APP-CAPTURE 3 (1.0.0 실제 앱): 결제 전에 확인을 받는 화면.
     파일: docs/media/readme/app-confirm-ko-light.png, app-confirm-ko-dark.png. -->

**접근성 권한은 이런 뜻이에요**

OpenPhoneUse가 화면의 내용을 읽고 대신 누를 수 있게 하는 권한이에요. 강한 권한이지만, 이 권한이 없으면 폰을 조작할 수 없어요. 안드로이드 설정에서 언제든 끌 수 있어요.

**폰 밖으로 나가는 것**

- **내가 고른 AI 제공자에게:** 내가 쓴 메시지, 작업하는 화면의 글자와 스크린샷, 그리고 작업에 필요한 사진, 파일 이름, 연락처, 일정, 문자, 알림, 위치, 저장된 기억 등이 전송돼요.
- **OpenStreetMap에:** 장소 검색어와 보고 있는 지도 영역이 전송돼요.
- **폰의 음성 인식 서비스에:** 음성 입력을 쓸 때 한 말이 전달돼요. 폰에 따라 온라인 서비스일 수 있어요.
- **직접 연결한 서비스에:** 그 서비스로 보내는 내용이 전송돼요.
- **우리에게:** 아무것도 오지 않아요. 서버가 없어요.

AI는 실수할 수 있고, 어떤 검사도 모든 것을 잡아내지는 못해요. 중요한 계정에서 작업할 때는 지켜봐 주세요. [안전 검사가 동작하는 방법](docs/ARCHITECTURE.md#safety) · [보안 문제 알리기](SECURITY.md)

## Skydive: 화면을 같이 보며 말로 시키기

쓰고 있는 ChatGPT 요금제에 OpenAI Skydive가 포함돼 있다면, 다른 앱 위에 띄워 두고 말이나 글로 시킬 수 있어요. 화면을 실시간으로 보면서 조작해요.

> [!WARNING]
> **OpenPhoneUse의 Skydive는 비공식 기능이에요.** OpenAI가 공개하지 않은 연결을 써요. 언제든 멈출 수 있고, **로그인한 계정을 OpenAI가 제한할 수도 있어요.** 쓰는 동안 다른 앱의 화면이 실시간 영상으로 OpenAI에 전송되고, 말하는 동안에는 마이크 소리도 전송돼요.

쓰지 않아도 되는 선택 기능이에요. 로그인하고 지시를 내리기 전에는 아무것도 연결되지 않아요. [Skydive를 쓰기 전에 읽어 보세요](docs/SKYDIVE.md)

## OpenPhoneUse, 클릭, ChatGPT dots, 피클 비교

OpenPhoneUse와 클릭(Click)은 내 폰에 있는 앱을 직접 조작해요. ChatGPT dots와 피클(Pickle)은 주로 클라우드에서 일해요.

<table>
<tr><th></th><th nowrap>OpenPhoneUse</th><th nowrap>클릭</th><th nowrap>ChatGPT dots</th><th nowrap>피클</th></tr>
<tr><th align="left" nowrap>하는 일</th><td nowrap>내 폰의 앱을 조작</td><td nowrap>내 폰의 앱을 조작,<br>전화 걸기와 받기</td><td nowrap>ChatGPT 안에서 늘<br>켜져 있는 비서</td><td nowrap>전화, 주문, 예약<br>대행</td></tr>
<tr><th align="left" nowrap>일하는 곳</th><td nowrap>내 폰 화면</td><td nowrap>내 폰 화면</td><td nowrap>전용 클라우드<br>컴퓨터. 허용하면<br>내 컴퓨터도</td><td nowrap>내 기기와 분리된<br>브라우저</td></tr>
<tr><th align="left" nowrap>받는 곳</th><td nowrap>GitHub의 APK</td><td nowrap>구글 플레이</td><td nowrap>모바일, 데스크톱,<br>웹의 ChatGPT</td><td nowrap>앱스토어, 구글<br>플레이</td></tr>
<tr><th align="left" nowrap>쓰는 AI</th><td nowrap>내가 선택</td><td nowrap>"최신 AI 모델"</td><td nowrap>OpenAI</td><td nowrap>안내 없음</td></tr>
<tr><th align="left" nowrap>비용</th><td nowrap>앱은 무료, AI<br>사용료는<br>제공자에게</td><td nowrap>무료, 일일 한도<br>있음</td><td nowrap>Plus, Pro,<br>Business에 포함</td><td nowrap>사용량 한도와<br>요금제 있음</td></tr>
<tr><th align="left" nowrap>결제 전 확인</th><td nowrap>항상</td><td nowrap>확인함</td><td nowrap>ChatGPT Wallet<br>결제는 확인함</td><td nowrap>확인함</td></tr>
<tr><th align="left" nowrap>소스 코드</th><td nowrap>공개(MIT)</td><td nowrap>안내 없음</td><td nowrap>안내 없음</td><td nowrap>금고 코드는 공개</td></tr>
</table>

<sub>OpenPhoneUse 개발자가 2026년 12월 17일에 공식 페이지를 보고 정리했고, 다른 제품을 직접 시험하지는 않았어요. "안내 없음"은 확인한 페이지에서 찾지 못했다는 뜻이에요. 출처: 클릭(<a href="https://clickapp.io/">홈페이지</a>, <a href="https://play.google.com/store/apps/details?id=com.trymiller.mobile&hl=ko">구글 플레이</a>), ChatGPT dots(<a href="https://help.openai.com/en/articles/20001530-getting-started-with-your-dot">도움말</a>, <a href="https://openai.com/index/bringing-dots-to-more-people-in-chatgpt/">발표</a>), 피클(<a href="https://pickle.com/">홈페이지</a>, <a href="https://pickle.com/privacy/isolation">격리</a>, <a href="https://play.google.com/store/apps/details?id=com.pickle.client&hl=ko">구글 플레이</a>). <a href="docs/ARCHITECTURE.md#compared-with-other-ways-to-automate-android">매크로, ADB, 루트 방식과의 비교</a>도 있어요.</sub>

## 자주 묻는 질문

### OpenPhoneUse는 어떤 앱인가요?
OpenPhoneUse는 AI 에이전트가 안드로이드 폰을 대신 조작하는 무료 오픈소스 앱이에요. 할 일을 말하면 화면을 읽고, 누르고, 입력하고, 앱을 오가며 끝내요.

### AI 폰 에이전트가 뭔가요?
AI 폰 에이전트는 사람처럼 스마트폰 앱을 써서 일을 끝내는 AI예요. 화면을 보고, 무엇을 누르거나 입력할지 정하고, 결과를 확인하는 과정을 일이 끝날 때까지 되풀이해요. 모바일 유즈(mobile use) 에이전트나 폰 유즈(phone use) 에이전트라고도 해요.

### 클릭이나 ChatGPT dots를 대신할 오픈소스 앱이 있나요?
네. OpenPhoneUse는 내 안드로이드 폰의 앱을 직접 조작하는 오픈소스 앱이고, 어떤 AI를 쓸지도 고를 수 있어요. 다만 통화용 전화번호가 없고, 폰이 꺼진 동안 클라우드에서 일하지도 않아요. 그런 기능이 필요하면 위의 다른 제품을 살펴보세요.

### PC, 루트, ADB, Shizuku가 필요한가요?
아니요. OpenPhoneUse는 폰 하나로 동작해요. 안드로이드 접근성 권한 하나를 켜고 AI를 연결하면 돼요.

### OpenPhoneUse는 얼마인가요?
앱은 무료예요. AI 사용료는 내가 고른 제공자에게 내요. ChatGPT로 로그인하면 쓰고 있는 요금제의 사용량을 쓰고, API 키는 쓴 만큼 청구돼요. [모델과 비용](docs/MODELS.md)

### 어떤 AI 모델을 쓸 수 있나요?
ChatGPT, Claude, Gemini, Grok과 OpenRouter, Groq 같은 OpenAI 호환 서비스를 쓸 수 있어요. Ollama처럼 폰에서 실행하는 모델 서버도 돼요. 도구 호출을 지원하는 모델이어야 해요.

### 모든 앱에서 되나요?
게임과 지도를 포함해 거의 모든 앱에서 돼요. 일부 은행, 예매, 결제 앱처럼 화면 캡처를 막는 앱은 조작하지 않고, 그 부분은 직접 해 달라고 알려 줘요.

### AI에게 폰을 맡겨도 안전한가요?
OpenPhoneUse는 결제와 보안 설정 변경 전에 항상 물어보고, 비밀번호는 대신 입력하지 않아요. 그래도 실제 폰을 움직이는 AI라 실수할 수 있으니, 중요한 계정에서는 지켜봐 주세요.

### 작업하는 동안 폰을 쓸 수 있나요?
OpenPhoneUse는 뒤에 숨어서가 아니라 눈앞의 화면에서 일해요. 분할 화면이나 펼친 폴더블에서는 나머지 절반을 쓸 수 있어요.

### 얼마나 빠른가요?
시험한 과제의 절반은 42초 안에 끝났어요. 1.0.0 이전인 2026년 11월 3일에 안드로이드 에뮬레이터에서 31개 과제를 한 번 돌린 결과이고, 점수는 100점 만점에 94.5점이에요. [결과와 방법](docs/BENCHMARK.md)

### 어떤 언어를 지원하나요?
앱 메뉴는 한국어와 영어로 나와요. 요청은 편한 언어로 해도 되고, 에이전트는 그 언어로 답하게 되어 있어요.

### 아이폰이나 플레이 스토어에도 있나요?
둘 다 없어요. OpenPhoneUse는 안드로이드 11 이상에서 쓸 수 있고, GitHub에서 받아 설치해요.

## 개발자라면

OpenPhoneUse는 Kotlin과 Jetpack Compose로 만들었어요. 이슈와 풀 리퀘스트를 환영해요. 아래 문서는 영어예요.

[구조](docs/ARCHITECTURE.md) · [빌드와 기여](CONTRIBUTING.md) · [벤치마크](docs/BENCHMARK.md) · [모델](docs/MODELS.md) · [변경 기록](CHANGELOG.md) · [보안](SECURITY.md) · [인용](CITATION.cff)

## 라이선스

[MIT](LICENSE). OpenPhoneUse는 독립 프로젝트예요. OpenAI, Anthropic, xAI, Google, Samsung, 클릭과 피클의 개발사와 제휴하거나 보증받지 않았어요. 본인 계정으로, 본인 책임 아래 써 주세요.
