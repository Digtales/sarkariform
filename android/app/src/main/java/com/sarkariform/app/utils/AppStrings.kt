package com.sarkariform.app.utils

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val badge: String) {
    EN("en", "EN"),
    HI("hi", "हिं");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: EN
    }
}

data class SarkariStrings(
    val appTitle: String,
    val onboardingSubtitle: String,
    val selectStateHeading: String,
    val selectQualHeading: String,
    val disclaimerNote: String,
    val showFeedCta: String,
    val feedHeader: String,
    val filteredForPrefix: String,
    val searchPlaceholder: String,
    val tabLatestJobs: String,
    val tabAdmitCards: String,
    val tabResults: String,
    val tabAnswerKeys: String,
    val navJobs: String,
    val navSaved: String,
    val navToolkit: String,
    val savedHeader: String,
    val noSavedTitle: String,
    val noSavedBody: String,
    val toolkitHeader: String,
    val tabPhotoResizer: String,
    val tabAgeCalc: String,
    val selectPresetHeading: String,
    val selectGalleryCta: String,
    val stampToggleTitle: String,
    val stampToggleSubtitle: String,
    val saveExactKbCta: String,
    val ageCalcHeading: String,
    val calculateAgeCta: String,
    val applyInsideApp: String,
    val shareWhatsAppCta: String,
    val legalFooter: String,
    val offlineBannerText: String,
    val retryShort: String,
    val portalDownTitle: String,
    val portalDownSubtitle: String,
    val portalRetryCta: String,
    val portalPrepToolkitCta: String,
    val portalBackToExamCta: String,
    val portalOpenChromeCta: String
) {
    companion object {
        fun forLanguage(language: AppLanguage): SarkariStrings = when (language) {
            AppLanguage.EN -> SarkariStrings(
                appTitle = "SarkariForm & Job Alert",
                onboardingSubtitle = "Personalized Vacancies, Admit Card alerts & Built-in Photo/Signature Resizer — clean and fast.",
                selectStateHeading = "1. Select Your State",
                selectQualHeading = "2. Select Highest Qualification",
                disclaimerNote = "Note: Private informational app, not affiliated with any Government entity. Every notice links to the official portal.",
                showFeedCta = "Show My Personalized Feed",
                feedHeader = "SarkariForm Alerts",
                filteredForPrefix = "Filtered for:",
                searchPlaceholder = "Search SSC, RRB, Bihar, Admit Card...",
                tabLatestJobs = "Latest Jobs",
                tabAdmitCards = "Admit Cards",
                tabResults = "Results",
                tabAnswerKeys = "Answer Keys",
                navJobs = "Jobs & Alerts",
                navSaved = "Saved",
                navToolkit = "Toolkit",
                savedHeader = "Saved & Tracked Exams (Offline Ready)",
                noSavedTitle = "No saved exams yet",
                noSavedBody = "Bookmark any vacancy from the Feed to get 3-day & 1-day deadline reminders and track stages.",
                toolkitHeader = "Built-in Form Toolkit",
                tabPhotoResizer = "Photo / Sign Resizer",
                tabAgeCalc = "Age Calculator",
                selectPresetHeading = "1. Select Exam Preset",
                selectGalleryCta = "2. Select Photo / Signature from Gallery",
                stampToggleTitle = "Add Name & Date Stamp",
                stampToggleSubtitle = "Bottom white strip for SSC / Police photo",
                saveExactKbCta = "Watch Ad & Save Exact KB to Gallery",
                ageCalcHeading = "Exact Age & Eligibility Checker",
                calculateAgeCta = "Calculate Exact Age",
                applyInsideApp = "Apply Inside App",
                shareWhatsAppCta = "Share on WhatsApp (Send to Friends)",
                legalFooter = "Disclaimer: Private informational app. Not affiliated with any Government entity. Verify all dates on the official source portal.",
                offlineBannerText = "Server busy / offline: Showing your saved & cached jobs safely.",
                retryShort = "Retry",
                portalDownTitle = "Official Govt Server is Currently Busy",
                portalDownSubtitle = "Due to heavy traffic or maintenance, the official site isn't responding right now. Stay in the app to prepare your Photo/Signature or retry in a moment.",
                portalRetryCta = "Retry Official Portal",
                portalPrepToolkitCta = "Prepare Photo / Sign in Toolkit",
                portalBackToExamCta = "Back to Exam Details",
                portalOpenChromeCta = "Try in Chrome"
            )

            AppLanguage.HI -> SarkariStrings(
                appTitle = "सरकारीफॉर्म जॉब अलर्ट",
                onboardingSubtitle = "सिर्फ आपके काम की भर्तियाँ, एडमिट कार्ड अलर्ट और फोटो/सिग्नेचर रिसाइज़र — बिल्कुल साफ और तेज़।",
                selectStateHeading = "1. अपना राज्य चुनें",
                selectQualHeading = "2. अपनी योग्यता चुनें",
                disclaimerNote = "नोट: यह एक निजी सूचनात्मक ऐप है और किसी सरकारी संस्था से जुड़ा नहीं है। हर भर्ती के नीचे आधिकारिक लिंक दिया गया है।",
                showFeedCta = "मेरी भर्तियाँ देखें",
                feedHeader = "सरकारीफॉर्म अलर्ट",
                filteredForPrefix = "फ़िल्टर:",
                searchPlaceholder = "SSC, RRB, बिहार, एडमिट कार्ड खोजें...",
                tabLatestJobs = "नई भर्तियाँ",
                tabAdmitCards = "एडमिट कार्ड",
                tabResults = "रिज़ल्ट",
                tabAnswerKeys = "आंसर की",
                navJobs = "भर्तियाँ",
                navSaved = "सेव्ड",
                navToolkit = "टूलकिट",
                savedHeader = "सेव किए गए एग्जाम (ऑफलाइन तैयार)",
                noSavedTitle = "अभी कोई एग्जाम सेव नहीं है",
                noSavedBody = "किसी भी भर्ती को बुकमार्क करें ताकि अंतिम तिथि से 3 दिन और 1 दिन पहले अलर्ट मिल सके।",
                toolkitHeader = "इन-बिल्ट फॉर्म टूलकिट",
                tabPhotoResizer = "फोटो / साइन रिसाइज़र",
                tabAgeCalc = "उम्र कैलकुलेटर",
                selectPresetHeading = "1. एग्जाम प्रीसेट चुनें",
                selectGalleryCta = "2. गैलरी से फोटो / सिग्नेचर चुनें",
                stampToggleTitle = "नाम और तारीख जोड़ें",
                stampToggleSubtitle = "SSC / पुलिस फोटो के नीचे सफेद पट्टी",
                saveExactKbCta = "विज्ञापन देखें और Exact KB सेव करें",
                ageCalcHeading = "सटीक उम्र और पात्रता जांच",
                calculateAgeCta = "सटीक उम्र निकालें",
                applyInsideApp = "ऐप के अंदर आवेदन करें",
                shareWhatsAppCta = "WhatsApp पर शेयर करें (दोस्तों को भेजें)",
                legalFooter = "अस्वीकरण: यह एक निजी सूचनात्मक ऐप है और किसी सरकारी संस्था से संबद्ध नहीं है। आधिकारिक वेबसाइट से पुष्टि ज़रूर करें।",
                offlineBannerText = "सर्वर व्यस्त / ऑफलाइन: आपकी सेव की गई भर्तियाँ सुरक्षित हैं।",
                retryShort = "Retry",
                portalDownTitle = "सरकारी वेबसाइट अभी व्यस्त / डाउन है",
                portalDownSubtitle = "अधिक ट्रैफिक या मेंटेनेंस के कारण आधिकारिक पोर्टल अभी खुल नहीं रहा है। चिंता न करें — ऐप में ही अपना फोटो/सिग्नेचर तैयार करें या थोड़ी देर बाद Retry करें।",
                portalRetryCta = "पोर्टल दोबारा खोलें",
                portalPrepToolkitCta = "टूलकिट में फोटो / साइन तैयार करें",
                portalBackToExamCta = "भर्ती विवरण पर वापस जाएं",
                portalOpenChromeCta = "Chrome में खोलें"
            )
        }
    }
}

val LocalAppStrings = staticCompositionLocalOf {
    SarkariStrings.forLanguage(AppLanguage.EN)
}
