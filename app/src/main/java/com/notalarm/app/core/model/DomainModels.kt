package com.notalarm.app.core.model

enum class AlarmDeliveryType {
    ALARM,
    NOTIFICATION
}

enum class DismissChallengeType(val displayNameTr: String) {
    SWIPE("Kaydırarak Kapat"),
    MATH("Matematik Sorusu"),
    TYPING("Metin Onayı"),
    SHAKE("Telefonu Salla")
}

enum class MathDifficulty(val displayNameTr: String) {
    EASY("Kolay"),
    MEDIUM("Orta"),
    HARD("Zor")
}

enum class RoutineMode(val displayNameTr: String) {
    GUIDED_SEQUENCE("Adımlı Akış"),
    DAILY_CHECKLIST("Günlük Liste")
}

enum class AttachmentType {
    IMAGE,
    AUDIO
}
