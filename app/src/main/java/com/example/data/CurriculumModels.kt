package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BerryPurple
import com.example.ui.theme.CoralJoy
import com.example.ui.theme.GrassGreen
import com.example.ui.theme.MinikTurquoise
import com.example.ui.theme.RosePink
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SunnyAmber
import com.example.ui.theme.Tangerine

enum class AgeGroup(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String,
    val defaultMaxNumber: Int
) {
    AGE_2_3(
        id = "2_3",
        label = "2 - 3 Yaş",
        shortLabel = "2-3 Yaş",
        description = "İlk kelimeler, 1-10 sayılar ve neşeli sesler",
        defaultMaxNumber = 10
    ),
    AGE_4_5(
        id = "4_5",
        label = "4 - 5 Yaş",
        shortLabel = "4-5 Yaş",
        description = "1-20 sayılar, kısa cümleler, renkler ve oyunlar",
        defaultMaxNumber = 20
    ),
    AGE_6(
        id = "6",
        label = "6 Yaş",
        shortLabel = "6 Yaş",
        description = "100'e kadar sayma, cümle kurma ve akıllı bilmeceler",
        defaultMaxNumber = 50
    );

    companion object {
        fun fromId(id: String?): AgeGroup = entries.firstOrNull { it.id == id } ?: AGE_4_5
    }
}

enum class MicPolicy(val id: String, val title: String, val subtitle: String) {
    ALWAYS_ALLOWED(
        id = "always",
        title = "Her Etkinlikte Açık",
        subtitle = "Çocuk tüm oyun ve derslerde sesli cevap verebilir."
    ),
    ONLY_SPEECH_AND_CHAT(
        id = "speech_chat",
        title = "Sadece Konuşma ve Minik Sohbeti",
        subtitle = "Mikrofon yalnızca konuşma pratiği ve Minik ile sohbette açılır."
    ),
    DISABLED(
        id = "disabled",
        title = "Mikrofon Kapalı",
        subtitle = "Tüm etkinlikler yalnızca dokunarak oynanır."
    );

    companion object {
        fun fromId(id: String?): MicPolicy = entries.firstOrNull { it.id == id } ?: ONLY_SPEECH_AND_CHAT
    }
}

enum class NumberStage(
    val title: String,
    val range: IntRange,
    val subtitle: String
) {
    UP_TO_10("1 - 10", 1..10, "Temel sayılar"),
    UP_TO_20("11 - 20", 11..20, "İleri sayma"),
    UP_TO_50("21 - 50", 21..50, "Büyük sayılar"),
    UP_TO_100("51 - 100", 51..100, "Yüze kadar")
}

data class WordCard(
    val id: String,
    val word: String,
    val category: String,
    val emoji: String,
    val exampleSentence: String,
    val accentColor: Color
)

data class SentenceTemplate(
    val id: String,
    val prefix: String,
    val suffix: String,
    val correctWord: String,
    val options: List<String>,
    val emoji: String,
    val fullSentence: String
)

data class ColorCardItem(
    val id: String,
    val name: String,
    val color: Color,
    val exampleLabel: String,
    val emoji: String
)

enum class ShapeKind { CIRCLE, SQUARE, TRIANGLE, RECTANGLE, STAR, HEART }

data class ShapeCardItem(
    val id: String,
    val name: String,
    val kind: ShapeKind,
    val exampleLabel: String,
    val color: Color
)

enum class AnimalSoundKind {
    CAT, DOG, BIRD, COW, LION, ELEPHANT, SHEEP, FROG, DUCK, RABBIT
}

data class AnimalItem(
    val id: String,
    val name: String,
    val soundWord: String,
    val emoji: String,
    val friendlyFact: String,
    val accentColor: Color,
    val soundKind: AnimalSoundKind
)

enum class GameType(
    val id: String,
    val title: String,
    val subtitle: String,
    val emoji: String,
    val accentColor: Color
) {
    COUNT_OBJECTS("count_objects", "Kaç Tane Var?", "Nesneleri say ve doğru sayıyı bul", "🍎", CoralJoy),
    FIND_NUMBER("find_number", "Doğru Rakamı Bul", "Minik'in söylediği rakama dokun", "🔢", SkyBlue),
    WHICH_COLOR("which_color", "Hangi Renk?", "Nesnenin rengini seç veya söyle", "🎨", SunnyAmber),
    GUESS_ANIMAL("guess_animal", "Hayvanı Tanı", "Sesini dinle ve hayvanı bul", "🐾", GrassGreen),
    COMPLETE_WORD("complete_word", "Eksik Kelimeyi Tamamla", "Cümledeki boşluğu tamamla", "💬", BerryPurple),
    BIG_OR_SMALL("big_or_small", "Büyük mü Küçük mü?", "Büyük ve küçük nesneleri ayırt et", "🐘", Tangerine),
    MEMORY_MATCH("memory_match", "Hafıza Oyunu", "Aynı resimleri eşleştir", "🃏", RosePink),
    VOICE_QUIZ("voice_quiz", "Sesli Soru-Cevap", "Minik ile sesli yarışma yap", "🎤", MinikTurquoise)
}

data class BadgeItem(
    val id: String,
    val title: String,
    val requiredStars: Int,
    val emoji: String
)

object CurriculumCatalog {

    val badges = listOf(
        BadgeItem("badge_explorer", "Minik Kaşif", 5, "🌟"),
        BadgeItem("badge_counter", "Sayı Yıldızı", 10, "🔢"),
        BadgeItem("badge_speaker", "Kelime Ustası", 15, "💬"),
        BadgeItem("badge_artist", "Renk Ressamı", 20, "🎨"),
        BadgeItem("badge_animals", "Hayvan Dostu", 25, "🦁"),
        BadgeItem("badge_smart", "Süper Zekâ", 30, "🚀"),
        BadgeItem("badge_rainbow", "Gökkuşağı Şampiyonu", 40, "🌈"),
        BadgeItem("badge_owl", "Bilge Baykuş", 50, "🦉")
    )

    val words = listOf(
        WordCard("word_anne", "Anne", "Ailem", "👩‍👧", "Anne seni çok seviyor.", CoralJoy),
        WordCard("word_baba", "Baba", "Ailem", "👨‍👦", "Baba ile oyun oynuyoruz.", SkyBlue),
        WordCard("word_su", "Su", "Günlük", "💧", "Ben su istiyorum.", MinikTurquoise),
        WordCard("word_yemek", "Yemek", "Günlük", "🍲", "Yemek çok lezzetli.", Tangerine),
        WordCard("word_top", "Top", "Oyuncak", "⚽", "Kırmızı top zıplıyor.", SunnyAmber),
        WordCard("word_kedi", "Kedi", "Hayvan", "🐱", "Minik kedi uyuyor.", RosePink),
        WordCard("word_kopek", "Köpek", "Hayvan", "🐶", "Sevimli köpek koşuyor.", GrassGreen),
        WordCard("word_elma", "Elma", "Meyve", "🍎", "Ben elma yemek istiyorum.", CoralJoy),
        WordCard("word_araba", "Araba", "Taşıt", "🚗", "Mavi araba gidiyor.", SkyBlue),
        WordCard("word_gunes", "Güneş", "Doğa", "☀️", "Güneş gökyüzünde parlıyor.", SunnyAmber),
        WordCard("word_cicek", "Çiçek", "Doğa", "🌸", "Bu çiçek çok güzel.", BerryPurple),
        WordCard("word_sut", "Süt", "Günlük", "🥛", "Sabah süt içiyorum.", MinikTurquoise)
    )

    val sentences = listOf(
        SentenceTemplate(
            id = "sent_su",
            prefix = "Ben",
            suffix = "istiyorum.",
            correctWord = "su",
            options = listOf("su", "top", "güneş"),
            emoji = "💧",
            fullSentence = "Ben su istiyorum."
        ),
        SentenceTemplate(
            id = "sent_top",
            prefix = "Kırmızı",
            suffix = "zıplıyor.",
            correctWord = "top",
            options = listOf("top", "su", "anne"),
            emoji = "⚽",
            fullSentence = "Kırmızı top zıplıyor."
        ),
        SentenceTemplate(
            id = "sent_elma",
            prefix = "Ben tatlı",
            suffix = "yiyorum.",
            correctWord = "elma",
            options = listOf("elma", "araba", "kedi"),
            emoji = "🍎",
            fullSentence = "Ben tatlı elma yiyorum."
        ),
        SentenceTemplate(
            id = "sent_kedi",
            prefix = "Minik",
            suffix = "süt içiyor.",
            correctWord = "kedi",
            options = listOf("kedi", "yemek", "top"),
            emoji = "🐱",
            fullSentence = "Minik kedi süt içiyor."
        ),
        SentenceTemplate(
            id = "sent_anne",
            prefix = "Ben",
            suffix = "ile oynuyorum.",
            correctWord = "anne",
            options = listOf("anne", "su", "güneş"),
            emoji = "👩‍👧",
            fullSentence = "Ben anne ile oynuyorum."
        ),
        SentenceTemplate(
            id = "sent_araba",
            prefix = "Mavi",
            suffix = "hızlı gidiyor.",
            correctWord = "araba",
            options = listOf("araba", "elma", "süt"),
            emoji = "🚗",
            fullSentence = "Mavi araba hızlı gidiyor."
        ),
        SentenceTemplate(
            id = "sent_sut",
            prefix = "Sabah taze",
            suffix = "içiyorum.",
            correctWord = "süt",
            options = listOf("süt", "top", "çiçek"),
            emoji = "🥛",
            fullSentence = "Sabah taze süt içiyorum."
        ),
        SentenceTemplate(
            id = "sent_gunes",
            prefix = "Sarı",
            suffix = "gökyüzünde parlıyor.",
            correctWord = "güneş",
            options = listOf("güneş", "kedi", "yemek"),
            emoji = "☀️",
            fullSentence = "Sarı güneş gökyüzünde parlıyor."
        ),
        SentenceTemplate(
            id = "sent_kopek",
            prefix = "Sevimli",
            suffix = "bahçede koşuyor.",
            correctWord = "köpek",
            options = listOf("köpek", "su", "elma"),
            emoji = "🐶",
            fullSentence = "Sevimli köpek bahçede koşuyor."
        ),
        SentenceTemplate(
            id = "sent_cicek",
            prefix = "Bahçedeki",
            suffix = "mis gibi kokuyor.",
            correctWord = "çiçek",
            options = listOf("çiçek", "araba", "baba"),
            emoji = "🌸",
            fullSentence = "Bahçedeki çiçek mis gibi kokuyor."
        )
    )

    val colors = listOf(
        ColorCardItem("color_kirmizi", "Kırmızı", Color(0xFFEF4444), "Kırmızı Elma", "🍎"),
        ColorCardItem("color_mavi", "Mavi", Color(0xFF3B82F6), "Mavi Balina", "🐳"),
        ColorCardItem("color_sari", "Sarı", Color(0xFFFACC15), "Sarı Güneş", "☀️"),
        ColorCardItem("color_yesil", "Yeşil", Color(0xFF22C55E), "Yeşil Kurbağa", "🐸"),
        ColorCardItem("color_turuncu", "Turuncu", Color(0xFFF97316), "Turuncu Havuç", "🥕"),
        ColorCardItem("color_mor", "Mor", Color(0xFF8B5CF6), "Mor Üzüm", "🍇"),
        ColorCardItem("color_pembe", "Pembe", Color(0xFFEC4899), "Pembe Çiçek", "🌸"),
        ColorCardItem("color_kahverengi", "Kahverengi", Color(0xFF92400E), "Kahverengi Ayıcık", "🧸")
    )

    val shapes = listOf(
        ShapeCardItem("shape_daire", "Daire", ShapeKind.CIRCLE, "Yuvarlak Top", CoralJoy),
        ShapeCardItem("shape_kare", "Kare", ShapeKind.SQUARE, "Kare Pencere", SkyBlue),
        ShapeCardItem("shape_ucgen", "Üçgen", ShapeKind.TRIANGLE, "Üçgen Çatı", SunnyAmber),
        ShapeCardItem("shape_dikdortgen", "Dikdörtgen", ShapeKind.RECTANGLE, "Dikdörtgen Kapı", GrassGreen),
        ShapeCardItem("shape_yildiz", "Yıldız", ShapeKind.STAR, "Parlak Yıldız", BerryPurple),
        ShapeCardItem("shape_kalp", "Kalp", ShapeKind.HEART, "Sevimli Kalp", RosePink)
    )

    val animals = listOf(
        AnimalItem("animal_kedi", "Kedi", "Miyav miyav!", "🐱", "Kediler mırlamayı çok sever.", RosePink, AnimalSoundKind.CAT),
        AnimalItem("animal_kopek", "Köpek", "Hav hav!", "🐶", "Köpekler neşeyle kuyruk sallar.", SkyBlue, AnimalSoundKind.DOG),
        AnimalItem("animal_kus", "Kuş", "Cik cik cik!", "🐦", "Kuşlar gökyüzünde kanat çırpar.", MinikTurquoise, AnimalSoundKind.BIRD),
        AnimalItem("animal_inek", "İnek", "Mööö!", "🐮", "İnekler bize taze süt verir.", GrassGreen, AnimalSoundKind.COW),
        AnimalItem("animal_aslan", "Aslan", "Roooar!", "🦁", "Aslan ormanın güçlü kralıdır.", SunnyAmber, AnimalSoundKind.LION),
        AnimalItem("animal_fil", "Fil", "Puuu!", "🐘", "Fillerin uzun ve sevimli hortumu vardır.", BerryPurple, AnimalSoundKind.ELEPHANT),
        AnimalItem("animal_koyun", "Koyun", "Meee!", "🐑", "Koyunların yumuşacık yünleri vardır.", CoralJoy, AnimalSoundKind.SHEEP),
        AnimalItem("animal_kurbaga", "Kurbağa", "Vrak vrak!", "🐸", "Kurbağalar gölde zıplar.", GrassGreen, AnimalSoundKind.FROG),
        AnimalItem("animal_ordek", "Ördek", "Vak vak!", "🦆", "Ördekler suda yüzmeyi sever.", Tangerine, AnimalSoundKind.DUCK),
        AnimalItem("animal_tavsan", "Tavşan", "Zıp zıp!", "🐰", "Tavşanlar havuç yemeyi çok sever.", RosePink, AnimalSoundKind.RABBIT)
    )

    val countingEmojis = listOf("🍎", "⭐", "🎈", "🦋", "🍓", "🚗", "🌼", "🍪")

    fun numberInTurkish(n: Int): String {
        if (n == 0) return "sıfır"
        if (n == 100) return "yüz"
        val ones = arrayOf("", "bir", "iki", "üç", "dört", "beş", "altı", "yedi", "sekiz", "dokuz")
        val tens = arrayOf("", "on", "yirmi", "otuz", "kırk", "elli", "altmış", "yetmiş", "seksen", "doksan")
        val t = n / 10
        val o = n % 10
        return listOf(tens[t], ones[o]).filter { it.isNotEmpty() }.joinToString(" ")
    }
}
