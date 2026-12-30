package com.cg.callbreak.data.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.cg.callbreak.domain.model.AppLanguage

data class LocalizedStrings(
    val appTitle: String,
    val playNow: String,
    val playOffline: String,
    val customTable: String,
    val scoreboard: String,
    val super8: String,
    val blindBid: String,
    val timeRace: String,
    val passAndPlay: String,
    val leaderboard: String,
    val customization: String,
    val settings: String,
    val resumeGame: String,
    val statistics: String,
    val profile: String,
    val tutorial: String,
    val helpAndAbout: String,
    val cardHistory: String,
    val placeBid: String,
    val blindBidLabel: String,
    val roundLabel: String,
    val tricksLabel: String,
    val bidLabel: String,
    val scoreLabel: String,
    val nextRound: String,
    val playAgain: String,
    val backToHome: String,
    val passDeviceTitle: String,
    val tapToReveal: String,
    val trumpSpades: String
)

private val EnglishStrings = LocalizedStrings(
    appTitle = "Callbreak",
    playNow = "Play Now",
    playOffline = "Play Offline",
    customTable = "Custom Table",
    scoreboard = "Scoreboard",
    super8 = "Super 8",
    blindBid = "Blind Bid",
    timeRace = "Time Race",
    passAndPlay = "Pass & Play",
    leaderboard = "Leaderboard",
    customization = "Customize",
    settings = "Settings",
    resumeGame = "Resume Match",
    statistics = "Statistics",
    profile = "Profile",
    tutorial = "Tutorial",
    helpAndAbout = "Help & About",
    cardHistory = "Card History",
    placeBid = "Place Your Bid",
    blindBidLabel = "Go Blind (2×)",
    roundLabel = "Round",
    tricksLabel = "Tricks",
    bidLabel = "Bid",
    scoreLabel = "Score",
    nextRound = "Next Round",
    playAgain = "Play Again",
    backToHome = "Home",
    passDeviceTitle = "Pass the Device",
    tapToReveal = "Tap to Reveal Hand",
    trumpSpades = "♠ Spades are Trump"
)

private val NepaliStrings = LocalizedStrings(
    appTitle = "कलब्रेक",
    playNow = "खेल्नुहोस्",
    playOffline = "अफलाइन खेल्नुहोस्",
    customTable = "कस्टम टेबल",
    scoreboard = "स्कोरबोर्ड",
    super8 = "सुपर ८",
    blindBid = "ब्लाइन्ड बोलि",
    timeRace = "समय दौड",
    passAndPlay = "पास र प्ले",
    leaderboard = "अंक तालिका",
    customization = "सजावट",
    settings = "सेटिङ्स",
    resumeGame = "खेल जारी राख्नुहोस्",
    statistics = "तथ्याङ्क",
    profile = "प्रोफाइल",
    tutorial = "सिक्नुहोस्",
    helpAndAbout = "सहायता र बारेमा",
    cardHistory = "तास इतिहास",
    placeBid = "आफ्नो बोलि लगाउनुहोस्",
    blindBidLabel = "ब्लाइन्ड (२×)",
    roundLabel = "राउन्ड",
    tricksLabel = "हात",
    bidLabel = "बोलि",
    scoreLabel = "अंक",
    nextRound = "अर्को राउन्ड",
    playAgain = "फेरि खेल्नुहोस्",
    backToHome = "गृहपृष्ठ",
    passDeviceTitle = "मोबाइल दिनुहोस्",
    tapToReveal = "तास हेर्न थिच्नुहोस्",
    trumpSpades = "♠ सुरत (हुकुम) हो"
)

private val HindiStrings = LocalizedStrings(
    appTitle = "कॉलब्रेक",
    playNow = "अभी खेलें",
    playOffline = "ऑफलाइन खेलें",
    customTable = "कस्टम टेबल",
    scoreboard = "स्कोरबोर्ड",
    super8 = "सुपर 8",
    blindBid = "ब्लाइंड बोली",
    timeRace = "टाइम रेस",
    passAndPlay = "पास एंड प्ले",
    leaderboard = "लीडरबोर्ड",
    customization = "कस्टमाइज़",
    settings = "सेटिंग्स",
    resumeGame = "मैच जारी रखें",
    statistics = "आँकड़े",
    profile = "प्रोफ़ाइल",
    tutorial = "ट्यूटोरियल",
    helpAndAbout = "मदद और जानकारी",
    cardHistory = "कार्ड इतिहास",
    placeBid = "अपनी बोली लगाएं",
    blindBidLabel = "ब्लाइंड (2×)",
    roundLabel = "राउंड",
    tricksLabel = "चाल",
    bidLabel = "बोली",
    scoreLabel = "स्कोर",
    nextRound = "अगला राउंड",
    playAgain = "फिर खेलें",
    backToHome = "होम",
    passDeviceTitle = "फ़ोन आगे दें",
    tapToReveal = "पत्ते देखने के लिए टैप करें",
    trumpSpades = "♠ हुकुम ट्रंप है"
)

fun stringsFor(language: AppLanguage): LocalizedStrings = when (language) {
    AppLanguage.ENGLISH -> EnglishStrings
    AppLanguage.NEPALI -> NepaliStrings
    AppLanguage.HINDI -> HindiStrings
}

val LocalAppStrings = staticCompositionLocalOf { EnglishStrings }
