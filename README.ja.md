<p align="center"><a href="README.md">English</a> · <a href="README.ko.md">한국어</a> · <b>日本語</b> · <a href="README.zh-CN.md">简体中文</a></p>

<p align="center">
  <picture>
    <source media="(prefers-reduced-motion: reduce) and (prefers-color-scheme: dark)" srcset="docs/media/readme/hero-still-ja-dark.webp">
    <source media="(prefers-reduced-motion: reduce)" srcset="docs/media/readme/hero-still-ja-light.webp">
    <source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/hero-ja-dark.webp">
    <img src="docs/media/readme/hero-ja-light.webp" alt="OpenPhoneUse：話すだけで、スマホが動く。寝る準備を頼むと、ダークモードとサイレントモードをオンにし、画面を暗くして、6 時 40 分のアラームまで自動で設定します。" width="100%">
  </picture>
</p>

<h1 align="center">OpenPhoneUse：スマホを代わりに操作する AI エージェント</h1>

<p align="center">
  <b>OpenPhoneUse は、AI が Android スマホを代わりに操作してくれる、無料のオープンソースアプリです。</b><br>
  やりたいことを普段の言葉で伝えるだけ。画面を読み、タップや入力をして、アプリを行き来しながら最後までやり遂げます。
</p>

<p align="center">
  <a href="https://github.com/joungminsung/OpenPhoneUse/releases/latest/download/OpenPhoneUse.apk"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/download-ja-dark.webp"><img src="docs/media/readme/download-ja-light.webp" alt="Android 版 OpenPhoneUse をダウンロード" height="56"></picture></a>
</p>

<!-- RELEASE 1.0.0: 1.0.0 を公開したら、この行とインストールのバージョンの段落を削除してください。 -->
<p align="center"><sub>今ダウンロードできるのは 0.0.10 です。このページでは、次に公開する 1.0.0 を紹介しています。<a href="#インストール">違いを見る</a></sub></p>

<p align="center"><sub>Android 11 以上 · PC、root、ADB は不要 · <a href="#インストール">インストール方法</a> · <a href="https://joungminsung.github.io/OpenPhoneUse/">ウェブサイト</a></sub></p>

## 一度頼めば、最後まで

人と同じように画面を見て操作します。専用の連携がなくても、いつものアプリでそのまま使えます。

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/prices-ja-dark.webp"><img src="docs/media/readme/prices-ja-light.webp" alt="AirPods Pro 3 の価格を比べてと頼むと、3 つの店を調べてリンク付きの価格表を返します。" width="264"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/bigger-ja-dark.webp"><img src="docs/media/readme/bigger-ja-light.webp" alt="父のスマホだから全部大きくしてと頼むと、文字と画面の表示を最大にします。" width="264"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/sunset-ja-dark.webp"><img src="docs/media/readme/sunset-ja-light.webp" alt="日没の 30 分前にアラームをかけてと頼むと、日の入りを調べてアラームを設定します。" width="264"></picture>
</p>

- **価格を比べる。** Amazon、Best Buy、Walmart の価格を調べ、リンク付きの表と一番安い店を答えます。
- **家族のスマホを設定する。** 必要な設定を探し、文字と表示を最大にして、太字もオンにします。
- **調べて、そのまま実行する。** 今日の日の入りを確かめてから、アラームをかけます。

電車やバスで一番早い行き方を聞いたり、YouTube の通知を全部オフにしてもらったりもできます。声でも文字でも頼めます。覚えてと伝えたことは覚えておきます。

<sub>例は<a href="docs/BENCHMARK.md">テストに使っているタスク</a>を短くしたものです。</sub>

## 実際のアプリの画面

母に花を贈ってと頼むと、花屋を開き、支払いの前に止まって確認し、いつ届くかを知らせます。

<p align="center">
  <picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/media/readme/app-running-en-light.webp"><img src="docs/media/readme/app-demo-en.webp" alt="OpenPhoneUse の画面録画：依頼を入力すると、エージェントが花屋を開き、支払いの前に確認し、注文して結果を知らせる。" width="264"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/app-chat-en-dark.webp"><img src="docs/media/readme/app-chat-en-light.webp" alt="チャットで完了したタスク：春の花束を注文し、明日の午前 11 時に届く。" width="264"></picture>
</p>

<sub>ここと次のセクションのスマホ画面は、エミュレーターで撮影した 1.0.0 の実際の画面です（アプリの表示は英語と韓国語）。花屋は架空で、答えているのはデモ用のモデルなので、実際のモデルの速さや性能を示すものではありません。このページのほかの絵はイラストです。</sub>

## 決めるのは、いつもあなた

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/app-confirm-en-dark.webp"><img src="docs/media/readme/app-confirm-en-light.webp" alt="支払い前の確認画面：拒否（Deny）と支払いを許可（Allow payment）のボタン" width="264"></picture>
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/app-running-en-dark.webp"><img src="docs/media/readme/app-running-en-light.webp" alt="Chrome で作業中のエージェントと、画面に出ている停止（Stop）ボタン" width="264"></picture>
</p>

- **支払いの前に確認します。** 支払いやセキュリティ設定の変更だと認識すると必ず確認し、この確認はオフにできません。ただし、名前を読み取れないボタンなど、認識できないこともあります。買い物や銀行のアプリでは動きを見守ってください。
- **削除や送信の前にも確認します。** 例外は、元に戻せるもの 1 件の削除を頼んだ場合と、宛先と文面をそのまま指定した場合です。送信の確認は設定でオフにできますが、ウェブページなど外部の文章を読んだあとは、オフでも確認します。
- **いつでも止められます。** 作業中は停止ボタンが画面に出たままです。
- **パスワードはあなたが入力します。** スマホをあなたに渡して待ちます。

**ユーザー補助の権限でできること**

OpenPhoneUse が画面の内容を読み、代わりにタップできるようになります。強い権限ですが、これがないとスマホを操作できません。Android の設定でいつでもオフにできます。

**スマホの外に送られるもの**

- **あなたが選んだ AI プロバイダーへ：** メッセージ、作業中の画面の文字とスクリーンショット、そして写真、ファイル名、連絡先、予定、SMS、通知、位置情報、保存したメモリーなど、タスクに必要なもの。
- **OpenStreetMap へ：** 場所の検索語と、表示している地図の範囲。
- **スマホの音声認識サービスへ：** 音声入力で話した内容。機種によってはオンラインのサービスです。
- **あなたが接続したサービスへ：** そのサービスに送る内容。
- **私たちへ：** 何も届きません。サーバーがありません。

AI は間違えることがあり、どんなチェックもすべては防げません。大事なアカウントで使うときは、動きを見守ってください。[プライバシーポリシー（英語）](docs/PRIVACY.md) · [安全チェックの仕組み](docs/ARCHITECTURE.md#safety) · [セキュリティの問題を報告](SECURITY.md)

## AI は自分で選べる

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/models-ja-dark.webp"><img src="docs/media/readme/models-ja-light.webp" alt="使う AI を選ぶ：ChatGPT、Claude、Gemini、Grok、OpenRouter、Ollama" width="100%"></picture>
</p>

お使いの ChatGPT プランでログインするか、OpenAI、Claude、Gemini、Grok、[その他のサービス](docs/MODELS.md)の API キーを使います。タスクに必要な内容は、スマホからそのプロバイダーへ直接送られます。OpenPhoneUse のアカウントも、サーバーも、利用状況の分析もなく、コードは MIT ライセンスで公開しています。

## 一度頼めば、次からは自動で

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/routines-ja-dark.webp"><img src="docs/media/readme/routines-ja-light.webp" alt="ルーティン：会社に着いたら消音にして。時刻、場所、通知、デバイス、予定をきっかけに始められます。" width="100%"></picture>
</p>

*「会社に着いたら消音にして」* と頼むと、ルーティンになります。時刻、場所、通知、デバイスの接続、予定の前をきっかけに始められます。

## Skydive：画面を見せながら、声で頼む

<p align="center">
  <picture><source media="(prefers-color-scheme: dark)" srcset="docs/media/readme/skydive-ja-dark.webp"><img src="docs/media/readme/skydive-ja-light.webp" alt="地図の上に浮かぶ Skydive が、そこを拡大してという声を聞き、その場所を丸で囲む" width="100%"></picture>
</p>

お使いの ChatGPT プランに OpenAI Skydive が含まれていれば、ほかのアプリの上に浮かべて、声や文字で頼めます。画面をリアルタイムで見ながら操作します。

> [!WARNING]
> **OpenPhoneUse の Skydive は非公式の機能です。** OpenAI が公開していない接続を使います。いつ使えなくなってもおかしくなく、**ログインしたアカウントを OpenAI が制限する可能性もあります。** セッション中は、ほかのアプリの画面がライブ映像として OpenAI に送られ、話している間はマイクの音声も送られます。

使うかどうかは自由です。ログインして指示を出すまで、何も接続しません。支払いや削除かどうかは画面の文字だけで判断するので、目を離さないでください。[Skydive を使う前にお読みください](docs/SKYDIVE.md)

## インストール

<!-- RELEASE 1.0.0 -->
今ダウンロードできるのは、最新リリースの **0.0.10** です。このページは、まだ公開していない **1.0.0** を紹介しています。Skydive は 1.0.0 から使え、アプリの画面も変わります。

1.0.0 を先に試したい方は、[リリースページ](https://github.com/joungminsung/OpenPhoneUse/releases)にプレリリース版の **1.0.0-beta.1** があります。テスト版なので、粗いところがあるかもしれません。

<table>
<tr>
<td align="center" width="150"><a href="https://github.com/joungminsung/OpenPhoneUse/releases/latest/download/OpenPhoneUse.apk"><img src="docs/media/download-qr.png" alt="OpenPhoneUse の APK をダウンロードする QR コード" width="130"></a></td>
<td><b>スマホでは：</b><a href="https://github.com/joungminsung/OpenPhoneUse/releases/latest/download/OpenPhoneUse.apk">APK をダウンロード</a>します。<br><b>パソコンでは：</b>スマホのカメラでコードを読み取ります。<br><sub>常に最新のリリースです。<a href="https://github.com/joungminsung/OpenPhoneUse/releases">すべてのバージョンとチェックサム</a></sub></td>
</tr>
</table>

1. **ダウンロードしたファイルを開き、** Android に聞かれたらインストールを許可します。
2. **画面の操作を許可します。** **設定 → ユーザー補助 → OpenPhoneUse** をオンにします。
3. **AI をつなぎます。** アプリの設定で **Continue with ChatGPT** を選ぶか、API キーを貼り付けます。
4. **頼んでみます。** まずは *「サイレントモードをオンにして」* から。

<details>
<summary><b>スイッチがグレーのとき、警告が出たとき</b></summary>

- **ユーザー補助のスイッチがグレーになっている。** Android 13 以降では、Play ストア以外から入れたアプリでよく起こります。**設定 → アプリ → OpenPhoneUse → ⋮ → 制限付き設定を許可** を選んでから、もう一度オンにしてください。
- **アプリのスキャンを勧める表示や、有害なアプリをブロックしたという警告が出る。** Google Play プロテクトが表示することがあります。Google は理由を示しませんが、OpenPhoneUse が強い権限を求めるのは事実です。リリースの `OpenPhoneUse.apk.sha256` とファイルを照合する、ソースを読む、[自分でビルドする](CONTRIBUTING.md#set-up-your-machine)といった方法で確かめ、ご自身で判断してください。続ける場合はそのままインストールする項目を選び、Play プロテクトはオンのままにしてください。
- **アプリがインストールされなかったと表示される。** 以前のテストビルドがあれば、先に削除してください。

</details>

## OpenPhoneUse、Click、ChatGPT dots、Pickle の比較

OpenPhoneUse と Click は、あなたのスマホにあるアプリを直接操作します。ChatGPT dots と Pickle は、主にクラウドで作業します。OpenPhoneUse には通話用の電話番号がなく、スマホの電源が切れている間は作業できません。

<table>
<tr><th></th><th nowrap>OpenPhoneUse</th><th nowrap>Click</th><th nowrap>ChatGPT dots</th><th nowrap>Pickle</th></tr>
<tr><th align="left" nowrap>作業する<br>場所</th><td nowrap><b>スマホのアプリ</b></td><td nowrap>スマホのアプリ、<br>電話</td><td nowrap>専用のクラウド<br>コンピューター。<br>許可すれば自分の<br>パソコンも</td><td nowrap>電話、自分の<br>端末とは別の<br>ブラウザー</td></tr>
<tr><th align="left" nowrap>使う AI</th><td nowrap><b>自分で選ぶ</b></td><td nowrap>「最新の<br>AI モデル」</td><td nowrap>OpenAI</td><td nowrap>記載なし</td></tr>
<tr><th align="left" nowrap>料金</th><td nowrap><b>アプリは無料、<br>AI の利用料は別</b></td><td nowrap>無料、<br>1 日の上限あり</td><td nowrap>Plus、Pro、<br>Business に<br>含まれる</td><td nowrap>利用上限と<br>プランあり</td></tr>
<tr><th align="left" nowrap>入手先</th><td nowrap><b>APK のみ。<br>Google Play には<br>なし</b></td><td nowrap>Google Play</td><td nowrap>ChatGPT の<br>アプリ、ウェブ</td><td nowrap>App Store、<br>Google Play</td></tr>
<tr><th align="left" nowrap>支払い前<br>の確認</th><td nowrap><b>支払いと認識<br>すれば必ず</b></td><td nowrap>確認する</td><td nowrap>ChatGPT Wallet<br>での購入は<br>確認する</td><td nowrap>確認する</td></tr>
<tr><th align="left" nowrap>ソース<br>コード</th><td nowrap><b>公開（MIT）</b></td><td nowrap>記載なし</td><td nowrap>記載なし</td><td nowrap>保管庫の<br>コードは公開</td></tr>
</table>

<sub>OpenPhoneUse の開発者が 2026 年 12 月 17 日に公式ページを見てまとめたもので、ほかの製品を実際に試してはいません。「記載なし」は、確認したページに見当たらなかったという意味です。出典：Click（<a href="https://clickapp.io/">サイト</a>、<a href="https://play.google.com/store/apps/details?id=com.trymiller.mobile&hl=en">Google Play</a>）、ChatGPT dots（<a href="https://help.openai.com/en/articles/20001530-getting-started-with-your-dot">ヘルプ</a>、<a href="https://openai.com/index/bringing-dots-to-more-people-in-chatgpt/">発表</a>）、Pickle（<a href="https://pickle.com/">サイト</a>、<a href="https://pickle.com/privacy/isolation">隔離</a>、<a href="https://play.google.com/store/apps/details?id=com.pickle.client&hl=en">Google Play</a>）。<a href="docs/ARCHITECTURE.md#compared-with-other-ways-to-automate-android">マクロ、ADB、root を使う方法との比較</a>もあります。</sub>

## よくある質問

### OpenPhoneUse とは何ですか？
OpenPhoneUse は、AI エージェントが Android スマホを代わりに操作する、無料のオープンソースアプリです。やりたいことを伝えると、画面を読み、タップや入力をし、アプリを切り替えながら終わらせます。

### PC、root、ADB、Shizuku は必要ですか？
いいえ。OpenPhoneUse はスマホだけで動きます。Android のユーザー補助の権限を 1 つオンにして、AI をつなぐだけです。

### OpenPhoneUse の料金はいくらですか？
アプリは無料です。AI の利用料は、選んだプロバイダーに支払います。ChatGPT でログインするとプランの利用枠を使い、API キーは使った分だけ請求されます。[モデルと料金](docs/MODELS.md)

### どのアプリでも使えますか？
ゲームや地図を含む、ほとんどのアプリで使えます。一部の銀行、チケット、決済アプリのように画面のキャプチャを禁止しているアプリは操作せず、その部分はご自身で行うよう伝えます。

### AI にスマホを操作させても安全ですか？
実際のスマホを動かす AI なので、間違えることがあります。支払いやセキュリティ設定の変更だと認識すれば先に確認し、パスワードは入力せず、停止を押せば止まります。それでも危険な操作を見落とすことがあるため、大事なアカウントでは見守ってください。

### iPhone や Play ストアにもありますか？
どちらにもありません。OpenPhoneUse は Android 11 以上に対応し、GitHub からインストールします。

<details>
<summary><b>ほかの質問</b></summary>

### AI スマホエージェントとは何ですか？
AI スマホエージェントは、人と同じようにアプリを使ってスマホの作業を終わらせる AI です。画面を見て、何をタップし何を入力するかを決め、結果を確かめることを、終わるまで繰り返します。モバイルユース（mobile use）エージェント、phone use エージェントとも呼ばれます。

### Click や ChatGPT dots の代わりになるオープンソースアプリはありますか？
はい。OpenPhoneUse は、Android スマホのアプリを直接操作するオープンソースアプリで、使う AI も選べます。ただし、通話用の電話番号はなく、スマホの電源が切れている間にクラウドで作業することもありません。そうした機能が必要なら、上のほかの製品をご覧ください。

### どの AI モデルが使えますか？
ChatGPT、Claude、Gemini、Grok と、OpenRouter や Groq などの OpenAI 互換サービスが使えます。Ollama のように、スマホで動かすモデルサーバーも使えます。ツール呼び出しに対応したモデルが必要です。

### 作業中にスマホを使えますか？
OpenPhoneUse は裏に隠れてではなく、目の前の画面で作業します。分割画面なら、残り半分で別のアプリを使えます。進み具合は小さなウィンドウに表示されます。

### どのくらい速いですか？
テストしたタスクの半分は 42 秒以内に終わりました。1.0.0 より前の 2026 年 11 月 3 日に、Android エミュレーターで 31 タスクを 1 回実行した結果で、スコアは 100 点中 94.5 点です。[結果と方法](docs/BENCHMARK.md)

### どの言語に対応していますか？
アプリのメニューは英語と韓国語です。依頼は日本語でもでき、エージェントは依頼された言語で答えるよう指示されています。

</details>

## 開発者の方へ

OpenPhoneUse は Kotlin と Jetpack Compose で作られています。Issue とプルリクエストを歓迎します。以下の文書は英語です。

[アーキテクチャ](docs/ARCHITECTURE.md) · [ビルドと貢献](CONTRIBUTING.md) · [ベンチマーク](docs/BENCHMARK.md) · [モデル](docs/MODELS.md) · [変更履歴](CHANGELOG.md) · [セキュリティ](SECURITY.md) · [引用](CITATION.cff)

## ライセンス

[MIT](LICENSE)。OpenPhoneUse は独立したプロジェクトで、OpenAI、Anthropic、xAI、Google、Samsung、Click と Pickle の開発元とは提携しておらず、その承認も受けていません。ご自身のアカウントで、ご自身の責任でお使いください。
