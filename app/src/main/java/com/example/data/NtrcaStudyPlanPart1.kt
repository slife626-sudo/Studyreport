package com.example.data

private fun task(
    day: Int,
    idx: Int,
    subject: String,
    topic: String,
    pages: String = "",
    minutes: Int = 35,
): PlanTaskItem {
    val color = when {
        subject.contains("বাংলা") && !subject.contains("দেশ") -> "amber"
        subject.contains("English") || subject.contains("ইংরেজি") -> "indigo"
        subject.contains("গণিত") -> "teal"
        subject.contains("বাংলাদেশ") -> "sage"
        subject.contains("আন্তর্জাতিক") -> "indigo"
        subject.contains("বিজ্ঞান") -> "coral"
        subject.contains("সাম্প্রতিক") -> "plum"
        subject.contains("মডেল টেস্ট") -> "coral"
        subject.contains("রিভিশন") -> "amber"
        else -> "sage"
    }
    return PlanTaskItem(
        key = "d${day}_$idx",
        subject = subject,
        topic = topic,
        pages = pages,
        estimatedMinutes = minutes,
        colorKey = color,
    )
}

private fun planDay(
    day: Int,
    isRevision: Boolean = false,
    tasks: List<PlanTaskItem>,
): PlanDay = PlanDay(
    dayNumber = day,
    title = if (isRevision) "ডে-${day} (রিভিশন + সেল্ফ টেস্ট)" else "ডে-${day} স্টাডি প্ল্যান",
    isRevisionDay = isRevision,
    tasks = tasks,
)

internal object NtrcaStudyPlanPart1 {
    val days: List<PlanDay> = listOf(
        planDay(1, tasks = listOf(
            task(1, 0, "বাংলা", "ভাষারীতি", "৩৭২-৩৭৪", 45),
            task(1, 1, "English", "Errors in composition", "৪৮৬-৪৮৮", 45),
            task(1, 2, "অতিরিক্ত", "১৮তম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০২৪", "১৮", 30),
            task(1, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(2, tasks = listOf(
            task(2, 0, "বাংলা", "ভাষারীতি, বিস্তারিত আলোচনা", "৩৭৫-৩৭৭", 45),
            task(2, 1, "English", "Errors in composition এর বিস্তারিত আলোচনা", "৪৮৯-৪৯০", 45),
            task(2, 2, "অতিরিক্ত", "১৭তম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০২২", "২৯", 30),
            task(2, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(3, tasks = listOf(
            task(3, 0, "বাংলা", "ভাষারীতি, বিস্তারিত আলোচনা", "৩৭৮-৩৮০", 45),
            task(3, 1, "English", "Errors in composition এর বিস্তারিত আলোচনা", "৪৯১-৪৯২", 45),
            task(3, 2, "অতিরিক্ত", "১৬তম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৯", "৪০", 30),
            task(3, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(4, tasks = listOf(
            task(4, 0, "বাংলা", "সাধু রীতি ও চলিত রীতির পার্থক্য, প্রয়োগ, বিভিন্ন পদের রূপভেদ ও বাংলা ভাষার উৎপত্তি", "৩৮১-৩৮৩", 45),
            task(4, 1, "English", "Fill in the blanks with appropriate preposition এর বিস্তারিত আলোচনা", "৪৯৩-৪৯৫", 45),
            task(4, 2, "অতিরিক্ত", "১৫তম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৯", "৫০", 30),
            task(4, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(5, tasks = listOf(
            task(5, 0, "বাংলা", "ভাষার ব্যাকরণ, গুরুত্বপূর্ণ যুক্তবর্ণ, ধ্বনির পরিবর্তন", "৩৮৪-৩৮৬", 45),
            task(5, 1, "English", "Fill in the blanks with appropriate preposition এর বিস্তারিত আলোচনা", "৪৯৬-৪৯৭", 45),
            task(5, 2, "অতিরিক্ত", "১৪তম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৭", "৫৯", 30),
            task(5, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(6, tasks = listOf(
            task(6, 0, "বাংলা", "বাংলা ভাষায় ব্যবহৃত বিভিন্ন প্রকার শব্দ", "৩৮৭-৩৮৯", 45),
            task(6, 1, "English", "Fill in the blanks with appropriate preposition এর বিস্তারিত আলোচনা", "৪৯৮-৫০০", 45),
            task(6, 2, "অতিরিক্ত", "১৩তম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৬", "৬৯", 30),
            task(6, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(7, isRevision = true, tasks = listOf(
            task(7, 0, "রিভিশন + সেল্ফ টেস্ট", "বাংলা ব্যাকরণ, English Grammar", "", 60),
            task(7, 1, "অতিরিক্ত", "বিগত সালের প্রশ্ন", "", 45),
        )),
        planDay(8, tasks = listOf(
            task(8, 0, "বাংলা", "পারিভাষিক শব্দ, বাংলা সাহিত্যের মৌলিক আলোচনা, প্রবর্তক ও জনক, কবি সাহিত্যিকদের উপাধি ও ছদ্মনাম", "৩৯০-৩৯৫", 50),
            task(8, 1, "English", "Preposition, Uses of article এর বিস্তারিত আলোচনা", "৫০১-৫০৫", 45),
            task(8, 2, "অতিরিক্ত", "১২তম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৫", "৭৯", 30),
            task(8, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(9, tasks = listOf(
            task(9, 0, "বাংলা", "বাংলা সাহিত্যের ইতিহাস বিষয়ক প্রামাণ্যগ্রন্থ, বিখ্যাত ব্যাকরণ গ্রন্থ, পত্রিকা/সাময়িকী ও সম্পাদক, বিরাম চিহ্ন", "৩৯৬-৩৯৯", 45),
            task(9, 1, "English", "Article, Uses of verbs / Right forms of verb", "৫০৬-৫০৮", 45),
            task(9, 2, "অতিরিক্ত", "১১তম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৪", "৮৮", 30),
            task(9, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(10, tasks = listOf(
            task(10, 0, "বাংলা", "বিরাম চিহ্ন, যতি চিহ্নের নাম, আকৃতি, বিরতির পরিমাণ ও ব্যবহার", "৪০০-৪০২", 45),
            task(10, 1, "English", "Uses of verbs / Right forms of verb এর বিস্তারিত আলোচনা", "৫০৯-৫১০", 45),
            task(10, 2, "অতিরিক্ত", "১০ম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৪", "৯৭", 30),
            task(10, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(11, tasks = listOf(
            task(11, 0, "বাংলা", "বাগধারা", "৪০৩-৪০৪", 40),
            task(11, 1, "English", "Uses of verbs / Right forms of verb", "৫১১-৫১৩", 45),
            task(11, 2, "অতিরিক্ত", "৯ম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৩", "১০৭", 30),
            task(11, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(12, tasks = listOf(
            task(12, 0, "বাংলা", "বাগধারা", "৪০৫-৪০৭", 40),
            task(12, 1, "English", "Causative Verbs", "৫১৪-৫১৬", 45),
            task(12, 2, "অতিরিক্ত", "৮ম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১২", "১১৭", 30),
            task(12, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(13, tasks = listOf(
            task(13, 0, "বাংলা", "বাগধারা, সহজে মনে রাখুন সমজাতীয় বাগধারা", "৪০৮-৪১০", 40),
            task(13, 1, "English", "Identify appropriate translation from Bengali to English", "৫১৭-৫১৯", 45),
            task(13, 2, "অতিরিক্ত", "৭ম কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১১", "১২৭", 30),
            task(13, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(14, isRevision = true, tasks = listOf(
            task(14, 0, "রিভিশন + সেল্ফ টেস্ট", "বাংলা, English Grammar", "", 60),
            task(14, 1, "অতিরিক্ত", "বিগত সালের প্রশ্ন", "", 45),
        )),
        planDay(15, tasks = listOf(
            task(15, 0, "বাংলা", "শব্দ শুদ্ধকরণ, বিস্তারিত আলোচনা", "৪১১-৪১৬", 50),
            task(15, 1, "English", "Identify appropriate translation from Bengali to English (গুরুত্বপূর্ণ অনুবাদ)", "৫২০-৫২৫", 50),
            task(15, 2, "অতিরিক্ত", "৬ষ্ঠ কলেজ/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১০", "১৩৭", 30),
            task(15, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(16, tasks = listOf(
            task(16, 0, "বাংলা", "প্রায়শ ভুল হয় এমন কিছু গুরুত্বপূর্ণ শুদ্ধ বানান", "৪১৭-৪১৯", 45),
            task(16, 1, "English", "Identify appropriate translation from Bengali to English", "৫২৬-৫২৮", 45),
            task(16, 2, "অতিরিক্ত", "১৮তম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০২৪", "১৪৯", 30),
            task(16, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(17, tasks = listOf(
            task(17, 0, "বাংলা", "বাক্য শুদ্ধকরণ, বিস্তারিত আলোচনা", "৪২০-৪২২", 45),
            task(17, 1, "English", "Identify appropriate translation from Bengali to English", "৫২৯-৫৩০", 40),
            task(17, 2, "অতিরিক্ত", "১৭তম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০২২", "১৬০", 30),
            task(17, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(18, tasks = listOf(
            task(18, 0, "বাংলা", "বাক্য শুদ্ধকরণ, বিস্তারিত আলোচনা", "৪২৩-৪২৬", 45),
            task(18, 1, "English", "Identify appropriate title from story এর বিস্তারিত আলোচনা", "৫৩১-৫৩২", 40),
            task(18, 2, "অতিরিক্ত", "১৬তম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৯", "১৭১", 30),
            task(18, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(19, tasks = listOf(
            task(19, 0, "বাংলা", "সন্ধি বিচ্ছেদ", "৪২৭-৪২৯", 45),
            task(19, 1, "English", "Transformation of sentences", "৫৩৩-৫৩৫", 45),
            task(19, 2, "অতিরিক্ত", "১৫তম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৯", "১৮১", 30),
            task(19, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(20, tasks = listOf(
            task(20, 0, "বাংলা", "সন্ধি বিচ্ছেদ, বিস্তারিত আলোচনা", "৪৩০-৪৩১", 40),
            task(20, 1, "English", "Transformation of sentences", "৫৩৬-৫৩৮", 45),
            task(20, 2, "অতিরিক্ত", "১৪তম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৭", "১৯১", 30),
            task(20, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(21, isRevision = true, tasks = listOf(
            task(21, 0, "রিভিশন + সেল্ফ টেস্ট", "বাংলা, English Grammar", "", 60),
            task(21, 1, "অতিরিক্ত", "বিগত সালের প্রশ্ন", "", 45),
        )),
        planDay(22, tasks = listOf(
            task(22, 0, "বাংলা", "সন্ধি বিচ্ছেদ", "৪৩২-৪৩৪", 45),
            task(22, 1, "English", "Transformation of sentences এর বিস্তারিত আলোচনা", "৫৩৯-৫৪৩", 50),
            task(22, 2, "অতিরিক্ত", "১৩তম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৬", "২০০", 30),
            task(22, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(23, tasks = listOf(
            task(23, 0, "বাংলা", "সন্ধি বিচ্ছেদ, বিস্তারিত আলোচনা", "৪৩৫-৪৩৬", 40),
            task(23, 1, "English", "Transformation of sentences", "৫৪৪-৫৪৬", 45),
            task(23, 2, "অতিরিক্ত", "১২তম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৫", "২০৯", 30),
            task(23, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(24, tasks = listOf(
            task(24, 0, "বাংলা", "কারক বিভক্তি", "৪৩৭-৪৩৮", 40),
            task(24, 1, "English", "Transformation of sentences", "৫৪৭-৫৪৯", 45),
            task(24, 2, "অতিরিক্ত", "১১তম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৪", "২১৯", 30),
        )),
        planDay(25, tasks = listOf(
            task(25, 0, "বাংলা", "কারক", "৪৩৯-৪৪০", 40),
            task(25, 1, "English", "Affirmative and Negative", "৫৫০-৫৫১", 40),
            task(25, 2, "অতিরিক্ত", "১০ম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৪", "২২৮", 30),
            task(25, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(26, tasks = listOf(
            task(26, 0, "বাংলা", "অপাদান-অধিকরণ কারকের পার্থক্য, কারক নির্ণয়ের সহজ উপায় ও গুরুত্বপূর্ণ প্রশ্নোত্তর", "৪৪১-৪৪৩", 45),
            task(26, 1, "English", "Degree: Positive, Comparative and Superlative পরিবর্তনের নিয়ম", "৫৫১-৫৫২", 40),
            task(26, 2, "অতিরিক্ত", "৯ম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৩", "২৩৭", 30),
            task(26, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(27, tasks = listOf(
            task(27, 0, "বাংলা", "কারক বিভক্তি", "৪৪৪-৪৪৫", 40),
            task(27, 1, "English", "Degree পরিবর্তন করার নিয়ম", "৫৫৩-৫৫৪", 40),
            task(27, 2, "অতিরিক্ত", "৮ম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১২", "২৪৬", 30),
            task(27, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(28, isRevision = true, tasks = listOf(
            task(28, 0, "রিভিশন + সেল্ফ টেস্ট", "বাংলা সাহিত্য, English Grammar", "", 60),
            task(28, 1, "অতিরিক্ত", "বিগত সালের প্রশ্ন", "", 45),
        )),
        planDay(29, tasks = listOf(
            task(29, 0, "বাংলা", "সমাস, সমাস বিস্তারিত আলোচনা, দ্বন্দ্ব সমাস", "৪৪৬-৪৫০", 50),
            task(29, 1, "English", "Simple, Complex and Compound, Complex to Compound", "৫৫৫-৫৫৮", 45),
            task(29, 2, "অতিরিক্ত", "৭ম স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১১", "২৫৬", 30),
            task(29, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(30, tasks = listOf(
            task(30, 0, "বাংলা", "কর্মধারয় সমাস, তৎপুরুষ সমাস, বহুব্রীহি সমাস", "৪৫১-৪৫৩", 45),
            task(30, 1, "English", "Compound to Simple, Assertive, Interrogative, Imperative, Optative & Exclamatory", "৫৫৯-৫৬০", 40),
            task(30, 2, "অতিরিক্ত", "৬ষ্ঠ স্কুল/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১০", "২৬৬", 30),
            task(30, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(31, tasks = listOf(
            task(31, 0, "বাংলা", "দ্বিগু সমাস, অব্যয়ীভাব সমাস", "৪৫৪-৪৫৫", 40),
            task(31, 1, "English", "Exclamatory to Assertive, Synonyms and Antonyms", "৫৬০-৫৬১", 40),
            task(31, 2, "অতিরিক্ত", "বেসরকারি শিক্ষক নিবন্ধন (বিশেষ) পরীক্ষা ২০১০", "২৭৬", 30),
            task(31, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(32, tasks = listOf(
            task(32, 0, "বাংলা", "প্রত্যয় বিন্যাস, বিস্তারিত আলোচনা", "৪৫৬-৪৫৮", 45),
            task(32, 1, "English", "Synonyms and Antonyms", "৫৬২-৫৬৩", 40),
            task(32, 2, "অতিরিক্ত", "১৮তম স্কুল-২/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০২৪", "২৮৬", 30),
            task(32, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(33, tasks = listOf(
            task(33, 0, "বাংলা", "সমার্থক শব্দ", "৪৫৯-৪৬১", 45),
            task(33, 1, "English", "Synonyms and Antonyms", "৫৬২-৫৬৫", 45),
            task(33, 2, "অতিরিক্ত", "১৭তম স্কুল-২/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০২২", "২৯৬", 30),
            task(33, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(34, tasks = listOf(
            task(34, 0, "বাংলা", "সমার্থক শব্দ, বিস্তারিত আলোচনা", "৪৬২-৪৬৩", 40),
            task(34, 1, "English", "Synonyms and Antonyms", "৫৬৬-৫৬৭", 40),
            task(34, 2, "অতিরিক্ত", "১৬তম স্কুল-২/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৯", "৩০৬", 30),
            task(34, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(35, isRevision = true, tasks = listOf(
            task(35, 0, "রিভিশন + সেল্ফ টেস্ট", "বাংলা, English", "", 60),
            task(35, 1, "অতিরিক্ত", "বিগত সালের প্রশ্ন", "", 45),
        )),
        planDay(36, tasks = listOf(
            task(36, 0, "বাংলা", "বিপরীতার্থক শব্দ, বিস্তারিত আলোচনা", "৪৬৪-৪৬৯", 50),
            task(36, 1, "English", "Synonyms and Antonyms", "৫৬৮-৫৭০", 45),
            task(36, 2, "অতিরিক্ত", "১৫তম স্কুল-২/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৮", "৩১৬", 30),
            task(36, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(37, tasks = listOf(
            task(37, 0, "বাংলা", "বিপরীতার্থক শব্দ বিস্তারিত আলোচনা", "৪৭০-৪৭২", 45),
            task(37, 1, "English", "Synonyms and Antonyms", "৫৭১-৫৭২", 40),
            task(37, 2, "গণিত", "সূত্র ও নিয়মাবলী (পাটিগণিত সম্বন্ধীয়)", "৬৪৪-৬৪৫", 45),
            task(37, 3, "অতিরিক্ত", "১৪তম স্কুল-২/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৭", "৩২৬", 30),
        )),
        planDay(38, tasks = listOf(
            task(38, 0, "বাংলা", "বাক্য সংকোচন", "৪৭৩-৪৭৪", 40),
            task(38, 1, "English", "Synonyms and Antonyms", "৫৭২-৫৭৩", 40),
            task(38, 2, "গণিত", "সংখ্যা, মৌলিক, সহমৌলিক ও কৃত্রিম সংখ্যা", "৬৪৬-৬৪৭", 45),
            task(38, 3, "অতিরিক্ত", "১৩তম স্কুল-২/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৬", "৩৩৫", 30),
        )),
        planDay(39, tasks = listOf(
            task(39, 0, "বাংলা", "বাক্য সংকোচন এর বিস্তারিত আলোচনা", "৪৭৫-৪৭৬", 40),
            task(39, 1, "English", "Antonyms", "৫৭৪-৫৭৫", 40),
            task(39, 2, "গণিত", "মৌলিক, সহমৌলিক ও কৃত্রিম সংখ্যা", "৬৪৮-৬৪৯", 45),
            task(39, 3, "অতিরিক্ত", "১২তম স্কুল-২/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৫", "৩৪৪", 30),
        )),
        planDay(40, tasks = listOf(
            task(40, 0, "বাংলা", "বাক্য সংকোচন ও বিভিন্ন চাকরির পরীক্ষায় আসা গুরুত্বপূর্ণ এককথায় প্রকাশ", "৪৭৭-৪৭৮", 40),
            task(40, 1, "English", "Antonyms", "৫৭৬-৫৭৭", 40),
            task(40, 2, "গণিত", "মৌলিক, সহমৌলিক ও কৃত্রিম সংখ্যা", "৬৫০-৬৫১", 45),
            task(40, 3, "অতিরিক্ত", "১১তম স্কুল-২/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৪", "৩৫২", 30),
        )),
        planDay(41, tasks = listOf(
            task(41, 0, "বাংলা", "এককথায় প্রকাশ", "৪৭৯-৪৮০", 40),
            task(41, 1, "English", "Synonyms and Antonyms", "৫৭৮-৫৭৯", 40),
            task(41, 2, "গণিত", "মৌলিক, সহমৌলিক ও কৃত্রিম সংখ্যা, ভগ্নাংশ", "৬৫২-৬৫৩", 45),
            task(41, 3, "অতিরিক্ত", "১০ম স্কুল-২/সমপর্যায় নিবন্ধন প্রিলিমিনারি টেস্ট-২০১৪", "৩৬১", 30),
        )),
        planDay(42, isRevision = true, tasks = listOf(
            task(42, 0, "রিভিশন + সেল্ফ টেস্ট", "বাংলা সাহিত্য, English", "", 60),
            task(42, 1, "অতিরিক্ত", "বিগত সালের প্রশ্ন", "", 45),
        )),
        planDay(43, tasks = listOf(
            task(43, 0, "বাংলা", "লিঙ্গ পরিবর্তন", "৪৮১-৪৮২", 40),
            task(43, 1, "English", "Completing sentences", "৫৮০-৫৮২", 45),
            task(43, 2, "গণিত", "ভগ্নাংশের প্রকারভেদ, অন্যান্য ভগ্নাংশ", "৬৫৪-৬৫৫", 45),
            task(43, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(44, tasks = listOf(
            task(44, 0, "বাংলা", "লিঙ্গ পরিবর্তন এর বিস্তারিত আলোচনা", "৪৮৩", 35),
            task(44, 1, "English", "Completing sentences", "৫৮৩-৫৮৪", 40),
            task(44, 2, "গণিত", "ভগ্নাংশ", "৬৫৬-৬৫৭", 45),
            task(44, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
        planDay(45, tasks = listOf(
            task(45, 0, "English", "Completing sentences", "৫৮৫-৫৮৬", 40),
            task(45, 1, "গণিত", "বৃহত্তর/ক্ষুদ্রতম ভগ্নাংশ", "৬৫৮-৬৫৯", 45),
            task(45, 2, "বাংলাদেশ বিষয়াবলি", "বাংলাদেশের ভূপ্রকৃতি", "৭৯৮-৮০০", 45),
            task(45, 3, "অতিরিক্ত", "MCQ Test", "", 25),
        )),
    )
}
