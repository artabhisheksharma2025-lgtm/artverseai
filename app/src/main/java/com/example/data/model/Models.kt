package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    STUDENT("Student"),
    INSTRUCTOR("Instructor"),
    ADMIN("Admin"),
    SUPER_ADMIN("Super Admin");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: STUDENT
    }
}

enum class SubscriptionTier(val label: String) {
    FREE("Free Plan"),
    BASIC("Basic Plan"),
    ADVANCED("Advanced Plan"),
    PREMIUM("Premium Plan");

    companion object {
        fun fromRaw(raw: String?): SubscriptionTier =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class CourseAccessType(val label: String) {
    FREE("Free"),
    PAID("Paid"),
    SUBSCRIPTION("Subscription");

    companion object {
        fun fromRaw(raw: String?): CourseAccessType =
            entries.firstOrNull { it.name == raw } ?: FREE
    }
}

enum class CourseLevel(val label: String) {
    BEGINNER("Beginner"),
    INTERMEDIATE("Intermediate"),
    ADVANCED("Advanced");

    companion object {
        fun fromRaw(raw: String?): CourseLevel =
            entries.firstOrNull { it.name == raw } ?: BEGINNER
    }
}

enum class CourseStatus(val label: String) {
    PENDING_APPROVAL("Pending Approval"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): CourseStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_APPROVAL
    }
}

val ALL_ART_CATEGORIES = listOf(
    "Basic Drawing",
    "Pencil Sketching",
    "Pencil Shading",
    "Portrait Drawing",
    "Realistic Drawing",
    "Human Anatomy",
    "Landscape Drawing",
    "Watercolor Painting",
    "Acrylic Painting",
    "Oil Painting",
    "Canvas Painting",
    "Digital Art",
    "Illustration",
    "Cartoon Drawing",
    "Creative Crafts"
)

val COURSE_DURATION_OPTIONS = listOf(7L, 15L, 30L, 90L, 180L, 365L)

val AI_ANALYSIS_CATEGORIES = listOf(
    "Drawing Accuracy",
    "Shape and Proportion",
    "Line Quality",
    "Shading and Lighting",
    "Perspective",
    "Color Matching",
    "Object Positioning",
    "Facial Proportions",
    "Detail Accuracy",
    "Overall Drawing Quality"
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val bio: String = "",
    val role: String = UserRole.STUDENT.name,
    val suspendedFlag: Boolean = false,
    val instructorStatus: String = "NONE",
    val instructorSpecialty: String = "",
    val subscriptionPlan: String = SubscriptionTier.FREE.name,
    val subscriptionBillingCycle: String = "MONTHLY",
    val subscriptionExpiresAt: Timestamp? = null,
    val lastAiAnalysisAt: Timestamp? = null,
    val dailyAiUsedCount: Long = 0L,
    val dailyAiWindowStartMs: Long = 0L,
    val streakDays: Long = 0L,
    val lastPracticeDate: String = "",
    val badges: List<String> = emptyList(),
    val notifyCourseExpiry: Boolean = true,
    val notifyLiveClasses: Boolean = true,
    val notifyAiReports: Boolean = true,
    val notifyAnnouncements: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedTier: SubscriptionTier get() = SubscriptionTier.fromRaw(subscriptionPlan)
    val isAdminRole: Boolean get() = parsedRole == UserRole.ADMIN || parsedRole == UserRole.SUPER_ADMIN
}

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val description: String = "",
    val category: String = "Basic Drawing",
    val level: String = CourseLevel.BEGINNER.name,
    val instructorId: String = "",
    val instructorName: String = "",
    val accessType: String = CourseAccessType.FREE.name,
    val includedInPlans: List<String> = emptyList(),
    val masterclassFlag: Boolean = false,
    val priceInr: Long = 0L,
    val durationDays: Long = 30L,
    val totalDurationLabel: String = "4h 30m",
    val thumbnailKey: String = "watercolor",
    val status: String = CourseStatus.APPROVED.name,
    val featuredFlag: Boolean = false,
    val ratingAvg: Double = 4.8,
    val reviewCount: Long = 0L,
    val enrollmentCount: Long = 0L,
    val lessonCount: Long = 0L,
    val outcomes: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedAccessType: CourseAccessType get() = CourseAccessType.fromRaw(accessType)
    val parsedLevel: CourseLevel get() = CourseLevel.fromRaw(level)
    val parsedStatus: CourseStatus get() = CourseStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Lesson(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val instructorId: String = "",
    val title: String = "",
    val description: String = "",
    val orderIndex: Long = 0L,
    val durationSeconds: Long = 600L,
    val videoUrl: String = "",
    val previewFree: Boolean = false,
    val stepNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseReview(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseEnrollment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val accessType: String = CourseAccessType.FREE.name,
    val durationDays: Long = 30L,
    val purchasedAt: Timestamp? = null,
    val expiresAt: Timestamp? = null,
    val completedLessonIds: List<String> = emptyList(),
    val savedLessonIds: List<String> = emptyList(),
    val lastLessonId: String = "",
    val lastPositionSeconds: Long = 0L,
    val progressPercent: Long = 0L,
    val certificateId: String = "",
    val reminder7dSent: Boolean = false,
    val reminder3dSent: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiAnalysisRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val promptNotes: String = "",
    val overallScore: Long = 0L,
    val accuracyPercent: Long = 0L,
    val categoryScores: Map<String, Long> = emptyMap(),
    val mistakesFound: List<String> = emptyList(),
    val goodThings: List<String> = emptyList(),
    val areasToImprove: List<String> = emptyList(),
    val stepByStepGuide: List<String> = emptyList(),
    val practiceSuggestions: List<String> = emptyList(),
    val recommendedLessons: List<String> = emptyList(),
    val encouragingSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GalleryArtwork(
    @DocumentId val id: String = "",
    val userId: String = "",
    val artistName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Pencil Sketching",
    val visibility: String = "PRIVATE",
    val stageLabel: String = "Current Study",
    val imageUriString: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PracticeLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val challengeId: String = "",
    val challengeTitle: String = "",
    val level: String = "Beginner",
    val notes: String = "",
    val aiFeedbackSummary: String = "",
    val score: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Certificate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val instructorName: String = "",
    val completionDateLabel: String = "",
    val verificationCode: String = "",
    val platformName: String = "Atelier AI",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "GENERAL",
    val title: String = "",
    val message: String = "",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveClass(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Portrait Drawing",
    val instructorId: String = "",
    val instructorName: String = "",
    val scheduledAtMillis: Long = 0L,
    val durationMinutes: Long = 60L,
    val status: String = "UPCOMING",
    val approvalStatus: String = "APPROVED",
    val recordingEnabled: Boolean = true,
    val recordingUrl: String = "",
    val attendeeUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiveChatMessage(
    @DocumentId val id: String = "",
    val classId: String = "",
    val userId: String = "",
    val userName: String = "",
    val roleLabel: String = "Student",
    val message: String = "",
    val questionFlag: Boolean = false,
    val moderatedHidden: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val itemType: String = "COURSE",
    val itemId: String = "",
    val itemTitle: String = "",
    val paymentMethod: String = "UPI",
    val amountInr: Long = 0L,
    val platformCommissionInr: Long = 0L,
    val instructorEarningInr: Long = 0L,
    val instructorId: String = "",
    val status: String = "PENDING_GATEWAY",
    val invoiceNumber: String = "",
    val gatewayRef: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val instructorId: String = "",
    val instructorName: String = "",
    val amountInr: Long = 0L,
    val payoutDestination: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SubscriptionPlan(
    @DocumentId val id: String = "",
    val tier: String = SubscriptionTier.FREE.name,
    val name: String = "Free Plan",
    val tagline: String = "",
    val monthlyPriceInr: Long = 0L,
    val yearlyPriceInr: Long = 0L,
    val dailyAiLimit: Long = 1L,
    val unlimitedAiFlag: Boolean = false,
    val benefits: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "main",
    val heroBannerTitle: String = "Master Every Stroke with Your AI Art Mentor",
    val heroBannerSubtitle: String = "Guided courses, live studio critiques, and encouraging pixel-aware feedback on proportions, shading, perspective, and color.",
    val announcementBanner: String = "Free Plan includes 1 AI Drawing Analysis every 24 hours • Spring Atelier Live Batch Open",
    val commissionPercent: Long = 20L,
    val freeDailyAiLimit: Long = 1L,
    val paymentGatewayConfigured: Boolean = false,
    val paymentGatewayName: String = "Razorpay India (Merchant Backend Required)",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class DailyChallenge(
    val id: String,
    val title: String,
    val category: String,
    val level: String,
    val prompt: String,
    val durationMinutes: Int
)

data class FaqItem(
    val question: String,
    val answer: String
)

data class TestimonialItem(
    val studentName: String,
    val roleLabel: String,
    val quote: String,
    val rating: Int
)
