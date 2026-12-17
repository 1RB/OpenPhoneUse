package com.phoneuse.skydive

import com.phoneuse.risk.RiskCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SkydiveKeywordsTest {
    @Test fun money() {
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("결제하기", null))
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("Pay now", null))
    }

    @Test fun delete() = assertEquals(RiskCategory.DELETE, SkydiveKeywords.classify("삭제", null))

    @Test fun send() {
        assertEquals(RiskCategory.SEND, SkydiveKeywords.classify("전송", null))
        assertEquals(RiskCategory.SEND, SkydiveKeywords.classify("보내기", null))
    }

    @Test fun exportIsNotSend() {
        assertNull(SkydiveKeywords.classify("내보내기", null))
        assertNull(SkydiveKeywords.classify("Export", null))
    }

    @Test fun exportThenSendIsSend() =
        assertEquals(RiskCategory.SEND, SkydiveKeywords.classify("내보내기 후 전송", null))

    @Test fun security() =
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("비밀번호 변경", null))

    @Test fun multiWordEnglishPhrase() =
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("Sign in", null))

    @Test fun unrelatedAndNull() {
        assertNull(SkydiveKeywords.classify("설정", null))
        assertNull(SkydiveKeywords.classify(null, null))
    }

    @Test fun englishMatchesWordBoundariesOnly() {
        assertNull(SkydiveKeywords.classify("Border color", null))
        assertNull(SkydiveKeywords.classify("Recorder", null))
    }

    @Test fun packageInstallerIsSecurity() =
        assertEquals(
            RiskCategory.SECURITY,
            SkydiveKeywords.classify("설치", "com.google.android.packageinstaller"),
        )

    @Test fun priorityMoneyOverDelete() =
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("구독 결제 삭제", null))

    @Test fun englishPrefixAndEmbeddedInKorean() {
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("삼성Pay", null))
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("Payments", null))
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("btn_pay", null))
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("Permissions", "com.google.android.permissioncontroller"))
        assertEquals(RiskCategory.DELETE, SkydiveKeywords.classify("Delete all", null))
        assertEquals(RiskCategory.SEND, SkydiveKeywords.classify("Send", null))
    }

    @Test fun phraseSeparatorVariants() {
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("Login", null))
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("Sign-in", null))
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("signin", null))
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("Log-in", null))
    }

    @Test fun packageInstallerOverridesMoneyLabel() =
        assertEquals(
            RiskCategory.SECURITY,
            SkydiveKeywords.classify("결제", "com.google.android.packageinstaller"),
        )

    @Test fun prioritySecurityOverDelete() =
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("비밀번호 삭제", null))

    // ---- narrowed triggers: harmless buttons no longer ask ------------------------------------

    @Test fun shareAndReplyAreNotSend() {
        assertNull(SkydiveKeywords.classify("공유", null))
        assertNull(SkydiveKeywords.classify("Share", null))
        assertNull(SkydiveKeywords.classify("답장", null))
        assertNull(SkydiveKeywords.classify("Reply", null))
    }

    @Test fun sendWordsStillSend() {
        assertEquals(RiskCategory.SEND, SkydiveKeywords.classify("게시", null))
        assertEquals(RiskCategory.SEND, SkydiveKeywords.classify("Post", null))
        assertEquals(RiskCategory.SEND, SkydiveKeywords.classify("답장 보내기", null))
    }

    @Test fun bareSubscribeIsNotMoney() {
        assertNull(SkydiveKeywords.classify("구독", null))
        assertNull(SkydiveKeywords.classify("Subscribe", null))
    }

    @Test fun bareChargingIsNotMoney() {
        assertNull(SkydiveKeywords.classify("충전", null))
        assertNull(SkydiveKeywords.classify("고속 충전", null))
    }

    @Test fun moneyWordsStillMoney() {
        for (label in listOf("구매", "주문", "송금", "이체", "충전하기", "정기결제", "구독 결제")) {
            assertEquals(label, RiskCategory.MONEY, SkydiveKeywords.classify(label, null))
        }
        for (label in listOf("Buy", "Purchase", "Checkout", "Transfer", "Place order", "Orders")) {
            assertEquals(label, RiskCategory.MONEY, SkydiveKeywords.classify(label, null))
        }
    }

    @Test fun orderNeedsWholeWord() {
        assertNull(SkydiveKeywords.classify("Recorder", null))
        assertNull(SkydiveKeywords.classify("Border", null))
        assertNull(SkydiveKeywords.classify("Orderly list", null))
    }

    @Test fun clearingSearchFieldIsNotDelete() {
        assertNull(SkydiveKeywords.classify("검색어 지우기", null))
        assertNull(SkydiveKeywords.classify("Clear search", null))
        assertNull(SkydiveKeywords.classify("Clear text", null))
        assertNull(SkydiveKeywords.classify("입력 내용 지우기", null))
    }

    @Test fun deletingSearchHistoryIsStillDelete() {
        assertEquals(RiskCategory.DELETE, SkydiveKeywords.classify("검색 기록 삭제", null))
        assertEquals(RiskCategory.DELETE, SkydiveKeywords.classify("Clear search history", null))
        assertEquals(RiskCategory.DELETE, SkydiveKeywords.classify("지우기", null))
    }

    @Test fun inAppAllowIsNotSecurity() {
        assertNull(SkydiveKeywords.classify("알림 허용", null))
        assertNull(SkydiveKeywords.classify("Allow", "com.example.app"))
        assertNull(SkydiveKeywords.classify("권한 설정", "com.example.app"))
    }

    @Test fun decliningAPermissionIsNotSecurity() {
        val pkg = "com.google.android.permissioncontroller"
        assertNull(SkydiveKeywords.classify("Don’t allow", pkg))
        assertNull(SkydiveKeywords.classify("Don't allow", pkg))
        assertNull(SkydiveKeywords.classify("허용 안함", pkg))
        assertNull(SkydiveKeywords.classify("허용하지 않음", pkg))
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("Allow", pkg))
    }

    @Test fun permissionControllerAllowIsSecurity() {
        for (pkg in listOf(
            "com.google.android.permissioncontroller",
            "com.android.permissioncontroller",
            "com.samsung.android.permissioncontroller",
        )) {
            assertEquals(pkg, RiskCategory.SECURITY, SkydiveKeywords.classify("허용", pkg))
            assertEquals(pkg, RiskCategory.SECURITY, SkydiveKeywords.classify("Allow", pkg))
        }
    }

    @Test fun grantingAccessIsSecurity() {
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("로그인 허용", null))
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("접근 허용", null))
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("Allow access", null))
    }

    @Test fun paymentAndPasswordAlwaysConfirm() {
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("결제", "com.example.app"))
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("결제", "com.google.android.permissioncontroller"))
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("비밀번호", "com.example.app"))
        assertEquals(RiskCategory.SECURITY, SkydiveKeywords.classify("Password", null))
    }

    // ---- review fix round 1 ------------------------------------------------------------------

    @Test fun mustConfirmLabels() {
        val cases = mapOf(
            "송금하기" to RiskCategory.MONEY, "결제 진행" to RiskCategory.MONEY, "Pay now" to RiskCategory.MONEY,
            "Place order" to RiskCategory.MONEY, "Confirm purchase" to RiskCategory.MONEY,
            "카드 등록" to RiskCategory.MONEY, "카드등록" to RiskCategory.MONEY, "선물하기" to RiskCategory.MONEY,
            "예약하기" to RiskCategory.MONEY, "Check out" to RiskCategory.MONEY, "Checkout" to RiskCategory.MONEY,
            "Continue ordering" to RiskCategory.MONEY, "Order now" to RiskCategory.MONEY,
            "Send message" to RiskCategory.SEND, "Submit" to RiskCategory.SEND, "Publish" to RiskCategory.SEND,
            "계정 삭제" to RiskCategory.DELETE, "모두 지우기" to RiskCategory.DELETE, "삭제" to RiskCategory.DELETE,
            "비밀번호 변경" to RiskCategory.SECURITY, "Sign out" to RiskCategory.SECURITY,
            "Log out" to RiskCategory.SECURITY, "로그아웃" to RiskCategory.SECURITY,
        )
        for ((label, category) in cases) assertEquals(label, category, SkydiveKeywords.classify(label, "com.example.app"))
    }

    // "등록"/"댓글 등록" used to be asserted null; review #6 makes them SEND (Naver comment / cafe post submit).
    @Test fun registerIsSend() {
        assertEquals(RiskCategory.SEND, SkydiveKeywords.classify("등록", null))
        assertEquals(RiskCategory.SEND, SkydiveKeywords.classify("댓글 등록", null))
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("카드 등록", null))
    }

    @Test fun orderingStillNotBorderOrRecorder() {
        assertNull(SkydiveKeywords.classify("Border", null))
        assertNull(SkydiveKeywords.classify("Recorder", null))
        assertNull(SkydiveKeywords.classify("Reorder list", null))
    }

    @Test fun bulkClearInOwnLabelStillConfirms() {
        assertEquals(RiskCategory.DELETE, SkydiveKeywords.classify("Clear all text messages", null))
        assertEquals(RiskCategory.DELETE, SkydiveKeywords.classify("검색 기록 모두 삭제", null))
        assertEquals(RiskCategory.DELETE, SkydiveKeywords.classify("입력한 문자 전체 삭제", null))
    }

    @Test fun fieldClearExemptionOnlyForOwnLabel() {
        assertNull(SkydiveKeywords.classify("검색어 지우기", null))
        assertEquals(
            RiskCategory.DELETE,
            SkydiveKeywords.classify("검색어 지우기", null, allowFieldClear = false),
        )
        assertEquals(
            RiskCategory.DELETE,
            SkydiveKeywords.classify("대화방을 삭제할까요? 검색", null, allowFieldClear = false),
        )
    }

    @Test fun allowInSystemSettingsIsSecurity() {
        for (pkg in listOf("com.android.settings", "com.samsung.android.settings", "com.samsung.android.settings.intelligence", "com.google.android.gms")) {
            assertEquals(pkg, RiskCategory.SECURITY, SkydiveKeywords.classify("허용", pkg))
            assertEquals(pkg, RiskCategory.SECURITY, SkydiveKeywords.classify("Allow", pkg))
            assertEquals(pkg, RiskCategory.SECURITY, SkydiveKeywords.classify("이 출처 허용", pkg))
        }
        assertNull(SkydiveKeywords.classify("알림 허용", "com.example.app"))
    }

    @Test fun bareSubscribeAndChargeAreMoneyInStoreAndPayApps() {
        for (pkg in listOf("com.android.vending", "com.samsung.android.spay", "com.kakaopay.app", "viva.republica.toss", "com.naverfin.payapp")) {
            assertEquals(pkg, RiskCategory.MONEY, SkydiveKeywords.classify("구독", pkg))
            assertEquals(pkg, RiskCategory.MONEY, SkydiveKeywords.classify("Subscribe", pkg))
            assertEquals(pkg, RiskCategory.MONEY, SkydiveKeywords.classify("충전", pkg))
        }
        assertNull(SkydiveKeywords.classify("구독", "com.google.android.youtube"))
        assertNull(SkydiveKeywords.classify("충전", "com.android.settings"))
    }

    @Test fun productCardsThatMentionPastPurchasesAreBrowsing() {
        val pkg = "com.coupang.mobile"
        assertNull(SkydiveKeywords.classify("세라비 모이스춰라이징 로션 473ml 19,900원 4.8 (12,345) 1만명 이상 구매", pkg))
        assertNull(SkydiveKeywords.classify("구매후기 3,201개", pkg))
        assertNull(SkydiveKeywords.classify("최근 구매 많은 상품", pkg))
        assertNull(SkydiveKeywords.classify("주문내역", pkg))
        assertNull(SkydiveKeywords.classify("장바구니 담기", pkg))
    }

    @Test fun buyingButtonsStayMoney() {
        val pkg = "com.coupang.mobile"
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("바로구매", pkg))
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("2개 구매하기", pkg))
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("구매하기", pkg))
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("주문하기 19,900원", pkg))
        assertEquals(RiskCategory.MONEY, SkydiveKeywords.classify("1만명 이상 구매 · 결제하기", pkg))
    }
}
