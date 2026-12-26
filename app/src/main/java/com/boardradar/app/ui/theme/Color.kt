package com.boardradar.app.ui.theme

import androidx.compose.ui.graphics.Color

// Deep midnight obsidian canvas so luminous Liquid Glass catches color cleanly
val ObsidianBg = Color(0xFF04060B)
val CharcoalBase = Color(0xFF0B0F1A)
val CharcoalElevated = Color(0xFF121829)

// True translucent Liquid Glass fills
val GlassFillLow = Color(0x0DFFFFFF)       // 5% white sheen
val GlassFillMid = Color(0x16FFFFFF)       // 8.6% white frost
val GlassFillHigh = Color(0x26FFFFFF)      // 15% active glass lens
val GlassFillSelected = Color(0x2E64B5FF)

// Specular refraction borders (iOS Liquid Glass signature rim)
val GlassBorderTop = Color(0x66FFFFFF)     // 40% crisp top specular edge
val GlassBorderSheen = Color(0x99FFFFFF)   // 60% highlight peak
val GlassBorderBottom = Color(0x18FFFFFF)  // 9% subtle bottom rim
val GlassBorderSubtle = Color(0x24FFFFFF)  // 14% hairline
val GlassBorderAccent = Color(0x7056B8FF)

// Luminous ambient color orbs placed behind glass (static -> 60 FPS!)
val GlowBlue = Color(0x471B66E8)
val GlowCyan = Color(0x360FB6C9)
val GlowViolet = Color(0x426A3DE8)

// Crisp restrained accents
val AccentBlue = Color(0xFF66B3FF)
val AccentCyan = Color(0xFF42EBF0)
val AccentViolet = Color(0xFFA794FF)
val AccentMint = Color(0xFF4CE8B0)
val AccentAmber = Color(0xFFFFCA68)
val AccentCoral = Color(0xFFFF7582)

// Text hierarchy (high legibility against translucent dark glass)
val TextPrimary = Color(0xFFF7FAFF)
val TextSecondary = Color(0xFFBCC7DA)
val TextTertiary = Color(0xFF7D8AA1)
val TextOnAccent = Color(0xFF040812)

// Semantic status colors
val StatusVerified = Color(0xFF4CE8B0)
val StatusPartial = Color(0xFF66B3FF)
val StatusReview = Color(0xFFFFCA68)
val StatusExpired = Color(0xFF7D8798)
val StatusDanger = Color(0xFFFF7582)
val StatusWinner = Color(0xFFFFDE73)
