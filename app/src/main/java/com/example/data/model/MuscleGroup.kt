package com.example.data.model

enum class MuscleGroup(
    val displayNameTr: String,
    val shortNameTr: String,
    val descriptionTr: String
) {
    CHEST("Göğüs", "Göğüs", "Pektoral kaslar ve ön itiş kuvveti"),
    BACK("Sırt", "Sırt", "Lat, trapez ve postür stabilitesi"),
    SHOULDERS("Omuz", "Omuz", "Ön, yan ve arka deltoid gelişimi"),
    BICEPS("Biceps", "Biceps", "Ön kol bükülme ve pazı kuvveti"),
    TRICEPS("Triceps", "Triceps", "Arka kol itiş ve hacim gelişimi"),
    LEGS("Bacak", "Bacak", "Quadriceps, hamstring, kalça ve kalf"),
    ABS("Karın", "Karın", "Core stabilitesi ve karın kasları");

    companion object {
        fun fromKey(raw: String?): MuscleGroup = when (raw) {
            "ARMS" -> BICEPS
            else -> entries.firstOrNull { it.name == raw } ?: CHEST
        }
    }
}
