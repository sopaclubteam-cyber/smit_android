package app.smit.android.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * SMIT brand palette — 다크모드 우선.
 *
 * 디자인 철학: "차분한 Charcoal 위에 Smit Mint 로 실행 CTA —
 *              채팅이 아닌 실제 만남이 주인공."
 */

// Backgrounds — 다크 베이스
val SmitCharcoal = Color(0xFF1A1A1A)       // Primary — 모든 화면 baseline
val SmitCharcoalDeep = Color(0xFF111111)   // Deeper — 카드 elevation 음영
val SmitCharcoalSoft = Color(0xFF2A2A2A)   // Soft surface — chip / 서브 카드

// Accent — Mint
val SmitMint = Color(0xFF3DDC97)           // 메인 CTA / "만나자" / 약속 확정
val SmitMintDeep = Color(0xFF2EC284)       // pressed state

// Semantic
val SmitGreen = Color(0xFF4CAF50)          // "약속 확정" / 만남 완료 / 긍정
val SmitAmber = Color(0xFFFFB454)          // 경고 / 만남 30분 전
val SmitRed = Color(0xFFE57373)            // 신고 / 취소 / 노쇼

// Text / Borders
val SmitCream = Color(0xFFF5F0E8)          // primary text on dark
val SmitGray = Color(0xFF9B9B9B)           // 보조 정보 (시간 / 장소 meta)
val SmitBorderGray = Color(0xFF333333)     // 카드 구분선 on charcoal

// Utility
val SmitWhite = Color(0xFFFFFFFF)
val SmitBlack = Color(0xFF000000)
