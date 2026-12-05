package com.example.data.model

object CatalogSeedData {

    val starterCourses: List<Course> = listOf(
        Course(
            id = "course_basic_line_mastery",
            title = "Foundations of Expressive Line & Form",
            subtitle = "Build steady hand control, geometric construction, and clean contours.",
            description = "Ideal for absolute beginners. Master ghosting lines, ellipses, contour sensitivity, and 3D primitive construction so every drawing feels grounded.",
            category = "Basic Drawing",
            level = CourseLevel.BEGINNER.name,
            instructorId = "inst_aarav_mehta",
            instructorName = "Aarav Mehta",
            accessType = CourseAccessType.FREE.name,
            includedInPlans = listOf("FREE", "BASIC", "ADVANCED", "PREMIUM"),
            masterclassFlag = false,
            priceInr = 0L,
            durationDays = 30L,
            totalDurationLabel = "3h 20m",
            thumbnailKey = "ai_mentor",
            status = CourseStatus.APPROVED.name,
            featuredFlag = true,
            ratingAvg = 4.9,
            reviewCount = 48L,
            enrollmentCount = 620L,
            lessonCount = 4L,
            outcomes = listOf(
                "Draw confident, clean lines from the shoulder",
                "Construct cylinders, spheres, and boxes in perspective",
                "Measure proportions using sight-size landmarks"
            )
        ),
        Course(
            id = "course_watercolor_landscapes",
            title = "Luminous Watercolor Landscapes",
            subtitle = "Wet-on-wet skies, atmospheric depth, and vibrant pigment glazing.",
            description = "Learn how water ratio, paper moisture, and warm-to-cool color washes bring mountain valleys and serene botanical scenes to life.",
            category = "Watercolor Painting",
            level = CourseLevel.INTERMEDIATE.name,
            instructorId = "inst_elena_rostova",
            instructorName = "Elena Rostova",
            accessType = CourseAccessType.SUBSCRIPTION.name,
            includedInPlans = listOf("BASIC", "ADVANCED", "PREMIUM"),
            masterclassFlag = false,
            priceInr = 999L,
            durationDays = 90L,
            totalDurationLabel = "6h 15m",
            thumbnailKey = "watercolor",
            status = CourseStatus.APPROVED.name,
            featuredFlag = true,
            ratingAvg = 4.9,
            reviewCount = 34L,
            enrollmentCount = 310L,
            lessonCount = 4L,
            outcomes = listOf(
                "Control wet-on-wet and wet-on-dry wash transitions",
                "Mix harmonious violet shadows without muddying pigments",
                "Paint atmospheric perspective across distant ridges"
            )
        ),
        Course(
            id = "course_charcoal_portrait_masterclass",
            title = "Chiaroscuro Charcoal Portrait Masterclass",
            subtitle = "Loomis head planes, expressive eyes, and dramatic studio lighting.",
            description = "A flagship individual Masterclass deep-diving into classical portrait construction, value grouping, hair flow, and lifelike skin rendering in charcoal.",
            category = "Portrait Drawing",
            level = CourseLevel.ADVANCED.name,
            instructorId = "inst_maya_sen",
            instructorName = "Maya Sen",
            accessType = CourseAccessType.PAID.name,
            includedInPlans = emptyList(),
            masterclassFlag = true,
            priceInr = 1999L,
            durationDays = 180L,
            totalDurationLabel = "9h 40m",
            thumbnailKey = "portrait",
            status = CourseStatus.APPROVED.name,
            featuredFlag = true,
            ratingAvg = 5.0,
            reviewCount = 62L,
            enrollmentCount = 415L,
            lessonCount = 4L,
            outcomes = listOf(
                "Construct accurate 3/4 and profile Loomis head armatures",
                "Separate light and shadow families cleanly",
                "Render expressive eyes, hair texture, and soft transitions"
            )
        ),
        Course(
            id = "course_pencil_shading_realism",
            title = "Pencil Shading & Tonal Realism",
            subtitle = "Cross-hatching, tonal gradients, and lifelike still-life textures.",
            description = "Transition from flat outlines to dimensional realism using 2H–6B graphite pencils, kneaded erasers, and core shadow mapping.",
            category = "Pencil Shading",
            level = CourseLevel.BEGINNER.name,
            instructorId = "inst_aarav_mehta",
            instructorName = "Aarav Mehta",
            accessType = CourseAccessType.FREE.name,
            includedInPlans = listOf("FREE", "BASIC", "ADVANCED", "PREMIUM"),
            masterclassFlag = false,
            priceInr = 0L,
            durationDays = 15L,
            totalDurationLabel = "2h 45m",
            thumbnailKey = "portrait",
            status = CourseStatus.APPROVED.name,
            featuredFlag = false,
            ratingAvg = 4.8,
            reviewCount = 29L,
            enrollmentCount = 510L,
            lessonCount = 3L,
            outcomes = listOf(
                "Create seamless 9-step value scales",
                "Identify terminator lines, core shadows, and reflected light",
                "Shade glass, fabric, and metallic surfaces"
            )
        ),
        Course(
            id = "course_digital_character_art",
            title = "Digital Illustration & Stylised Lighting",
            subtitle = "Color keys, rim lighting, and painterly brushwork for digital artists.",
            description = "Designed for tablet and stylus illustrators. Build compelling silhouettes, storytelling palettes, and atmospheric rim light.",
            category = "Digital Art",
            level = CourseLevel.INTERMEDIATE.name,
            instructorId = "inst_kenji_takahashi",
            instructorName = "Kenji Takahashi",
            accessType = CourseAccessType.SUBSCRIPTION.name,
            includedInPlans = listOf("ADVANCED", "PREMIUM"),
            masterclassFlag = false,
            priceInr = 1499L,
            durationDays = 90L,
            totalDurationLabel = "5h 50m",
            thumbnailKey = "hero",
            status = CourseStatus.APPROVED.name,
            featuredFlag = true,
            ratingAvg = 4.9,
            reviewCount = 27L,
            enrollmentCount = 240L,
            lessonCount = 3L,
            outcomes = listOf(
                "Build strong value thumbnails before coloring",
                "Apply warm/cool ambient occlusion and rim light",
                "Create custom textured digital brushwork"
            )
        ),
        Course(
            id = "course_oil_acrylic_impasto",
            title = "Expressive Acrylic & Oil Canvas Techniques",
            subtitle = "Palette knife textures, glazing layers, and color harmony on canvas.",
            description = "Learn confident alla prima brushwork, impasto knife ridges, and fat-over-lean layering for gallery-ready canvas paintings.",
            category = "Oil Painting",
            level = CourseLevel.ADVANCED.name,
            instructorId = "inst_elena_rostova",
            instructorName = "Elena Rostova",
            accessType = CourseAccessType.PAID.name,
            includedInPlans = listOf("PREMIUM"),
            masterclassFlag = false,
            priceInr = 1299L,
            durationDays = 365L,
            totalDurationLabel = "7h 10m",
            thumbnailKey = "hero",
            status = CourseStatus.APPROVED.name,
            featuredFlag = false,
            ratingAvg = 4.7,
            reviewCount = 19L,
            enrollmentCount = 180L,
            lessonCount = 3L,
            outcomes = listOf(
                "Prime canvas and plan underpainting tones",
                "Layer opaque impasto highlights over warm glazes",
                "Balance vibrant complementary accents"
            )
        )
    )

    fun starterLessonsFor(courseId: String, instructorId: String): List<Lesson> {
        val baseTitle = starterCourses.firstOrNull { it.id == courseId }?.title ?: "Art Studio"
        return listOf(
            Lesson(
                id = "${courseId}_l1",
                courseId = courseId,
                instructorId = instructorId,
                title = "1. Setup, Materials & Visual Landmarks",
                description = "Organize your workspace, posture, and sighting technique for $baseTitle.",
                orderIndex = 1L,
                durationSeconds = 480L,
                previewFree = true,
                stepNotes = "1. Hold your pencil/brush lightly near the middle.\n2. Establish horizon and anchor points before detailing.\n3. Keep strokes loose during the first 3 minutes."
            ),
            Lesson(
                id = "${courseId}_l2",
                courseId = courseId,
                instructorId = instructorId,
                title = "2. Proportions, Big Shapes & Composition",
                description = "Break complex subjects into readable big shapes and balanced negative space.",
                orderIndex = 2L,
                durationSeconds = 720L,
                previewFree = false,
                stepNotes = "1. Block in the primary silhouette using light C and S curves.\n2. Check vertical and horizontal alignments against your reference.\n3. Verify negative space shapes around the subject."
            ),
            Lesson(
                id = "${courseId}_l3",
                courseId = courseId,
                instructorId = instructorId,
                title = "3. Light, Shadow Families & Value Structure",
                description = "Map cast shadows, core edges, and atmospheric depth cleanly.",
                orderIndex = 3L,
                durationSeconds = 840L,
                previewFree = false,
                stepNotes = "1. Squint to group midtones into two clear families.\n2. Keep shadow values unified before adding dark accents.\n3. Soften transition edges on curved surfaces."
            ),
            Lesson(
                id = "${courseId}_l4",
                courseId = courseId,
                instructorId = instructorId,
                title = "4. Final Details, Highlights & AI Critique Review",
                description = "Add crisp focal highlights and evaluate your piece using AI Art Mentor.",
                orderIndex = 4L,
                durationSeconds = 660L,
                previewFree = false,
                stepNotes = "1. Reserve brightest highlights for the focal center.\n2. Step back 2 meters to check overall balance.\n3. Upload to AI Art Mentor for a 10-point proportion & shading report."
            )
        )
    }

    val starterPlans: List<SubscriptionPlan> = listOf(
        SubscriptionPlan(
            id = "FREE",
            tier = SubscriptionTier.FREE.name,
            name = "Free Plan",
            tagline = "Start drawing with daily AI encouragement",
            monthlyPriceInr = 0L,
            yearlyPriceInr = 0L,
            dailyAiLimit = 1L,
            unlimitedAiFlag = false,
            benefits = listOf(
                "1 AI Drawing Analysis every 24 hours",
                "1 Reference + 1 Student Drawing per check",
                "Free Learning Courses & Daily Tasks",
                "Personal Art Gallery & Basic Progress"
            )
        ),
        SubscriptionPlan(
            id = "BASIC",
            tier = SubscriptionTier.BASIC.name,
            name = "Basic Plan",
            tagline = "Consistent practice & core studio courses",
            monthlyPriceInr = 299L,
            yearlyPriceInr = 2499L,
            dailyAiLimit = 9999L,
            unlimitedAiFlag = true,
            benefits = listOf(
                "Unlimited AI Drawing Analysis",
                "Basic & Intermediate Subscription Courses",
                "Detailed 10-Category AI Reports",
                "Practice Assignments & Full Progress"
            )
        ),
        SubscriptionPlan(
            id = "ADVANCED",
            tier = SubscriptionTier.ADVANCED.name,
            name = "Advanced Plan",
            tagline = "Deep technique mentorship & live critiques",
            monthlyPriceInr = 599L,
            yearlyPriceInr = 4999L,
            dailyAiLimit = 9999L,
            unlimitedAiFlag = true,
            benefits = listOf(
                "Unlimited AI Drawing Analysis & AI Art Q&A",
                "Advanced Drawing & Digital Art Courses",
                "Selected Live Classes & Critiques",
                "Full Before/After Analysis History"
            )
        ),
        SubscriptionPlan(
            id = "PREMIUM",
            tier = SubscriptionTier.PREMIUM.name,
            name = "Premium Plan",
            tagline = "Complete atelier access without limits",
            monthlyPriceInr = 999L,
            yearlyPriceInr = 8499L,
            dailyAiLimit = 9999L,
            unlimitedAiFlag = true,
            benefits = listOf(
                "Unlimited AI Drawing Analysis & AI Coach",
                "All Subscription-Included Courses",
                "All Premium Live Classes & Recordings",
                "Priority Certificates & Complete Analytics"
            )
        )
    )

    val starterLiveClasses: List<LiveClass> = listOf(
        LiveClass(
            id = "live_portrait_proportions",
            title = "Live Portrait Proportions & Eye Symmetry Critique",
            description = "Watch Maya Sen construct a 3/4 portrait in real time and submit questions in live Q&A.",
            category = "Portrait Drawing",
            instructorId = "inst_maya_sen",
            instructorName = "Maya Sen",
            scheduledAtMillis = System.currentTimeMillis() + 3600_000L * 4,
            durationMinutes = 75L,
            status = "LIVE",
            approvalStatus = "APPROVED",
            recordingEnabled = true
        ),
        LiveClass(
            id = "live_watercolor_skies",
            title = "Sunset Watercolor Washes Without Streaks",
            description = "Interactive painting demo on paper tilt, water control, and violet-orange cloud glazes.",
            category = "Watercolor Painting",
            instructorId = "inst_elena_rostova",
            instructorName = "Elena Rostova",
            scheduledAtMillis = System.currentTimeMillis() + 86400_000L * 2,
            durationMinutes = 60L,
            status = "UPCOMING",
            approvalStatus = "APPROVED",
            recordingEnabled = true
        ),
        LiveClass(
            id = "live_gesture_recorded",
            title = "2-Minute Gesture Drawing Bootcamp (Recorded)",
            description = "Recorded studio session covering line-of-action, weight shift, and rhythm.",
            category = "Human Anatomy",
            instructorId = "inst_aarav_mehta",
            instructorName = "Aarav Mehta",
            scheduledAtMillis = System.currentTimeMillis() - 86400_000L * 3,
            durationMinutes = 55L,
            status = "COMPLETED",
            approvalStatus = "APPROVED",
            recordingEnabled = true,
            recordingUrl = "recorded://gesture-bootcamp-101"
        )
    )

    val dailyChallenges: List<DailyChallenge> = listOf(
        DailyChallenge(
            id = "challenge_blind_contour",
            title = "Hand Contour & Overlapping Forms",
            category = "Basic Drawing",
            level = "Beginner",
            prompt = "Draw your non-dominant hand resting on a mug using continuous slow contour lines.",
            durationMinutes = 15
        ),
        DailyChallenge(
            id = "challenge_two_point_cafe",
            title = "Two-Point Perspective Street Corner",
            category = "Landscape Drawing",
            level = "Intermediate",
            prompt = "Sketch a sunlit cafe corner using two vanishing points on a low eye-level horizon.",
            durationMinutes = 25
        ),
        DailyChallenge(
            id = "challenge_chiaroscuro_portrait",
            title = "Dramatic Rim-Lit Portrait Study",
            category = "Portrait Drawing",
            level = "Advanced",
            prompt = "Block in a side-lit portrait using only 3 tonal values first before refining edges.",
            durationMinutes = 35
        )
    )

    val starterTestimonials: List<TestimonialItem> = listOf(
        TestimonialItem(
            studentName = "Riya Kulkarni",
            roleLabel = "Portrait Student",
            quote = "AI Art Mentor spotted my tilted eye-line right away and gave gentle, practical steps to fix it.",
            rating = 5
        ),
        TestimonialItem(
            studentName = "Daniel Park",
            roleLabel = "Watercolor Hobbyist",
            quote = "Being able to renew a 30-day course without losing my completed lessons made returning effortless.",
            rating = 5
        )
    )

    val faqs: List<FaqItem> = listOf(
        FaqItem(
            question = "How does the Free AI Drawing Analysis quota work?",
            answer = "Free Plan users receive 1 AI Drawing Analysis every 24 hours (1 Reference Image + 1 My Drawing). The quota automatically resets 24 hours after your analysis window begins. Paid subscribers receive unlimited AI analyses."
        ),
        FaqItem(
            question = "Do subscriptions unlock Masterclasses marked as separately purchasable?",
            answer = "No. Individual paid courses and Special Masterclasses are managed separately from platform subscriptions. Subscriptions unlock only courses tagged for your plan tier."
        ),
        FaqItem(
            question = "What happens when a course's 30-day or 90-day access expires?",
            answer = "The course lessons lock automatically when the access period ends, and you receive reminders 7 days and 3 days prior. Your completed lessons and progress are never deleted—renewing restores everything."
        ),
        FaqItem(
            question = "How are payments verified?",
            answer = "Paid course purchases and subscriptions require backend merchant payment verification (UPI, Card, Net Banking, Wallets) before paid access unlocks. Free courses enroll immediately."
        )
    )
}
