package com.example.data.model

object DefaultCatalog {

    val verifiedDetectorKeys = setOf(
        "push_ups", "pull_ups", "squats", "sit_ups",
        "jumping_jacks", "lunges", "plank", "burpees",
        "mountain_climbers", "high_knees", "crunches", "shoulder_press"
    )

    val defaultExercises = listOf(
        Exercise(
            id = "push_ups",
            name = "Push-ups",
            category = "Upper Body",
            difficulty = "Beginner",
            detectorKey = "push_ups",
            instructions = "Keep hands under shoulders and body in a straight plank line. Lower chest until elbows reach 90 degrees or less, then lock out cleanly at the top.",
            cameraPositionTip = "Place phone at floor level on your side (full body visible).",
            targetMuscles = "Chest, Triceps, Front Delts, Core",
            xpPerRep = 5,
            baseXp = 45,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
        Exercise(
            id = "pull_ups",
            name = "Pull-ups",
            category = "Upper Body",
            difficulty = "Advanced",
            detectorKey = "pull_ups",
            instructions = "Start from a dead hang with straight arms. Pull smoothly until your chin clears wrist height, then lower all the way down with control.",
            cameraPositionTip = "Step back so full body and overhead bar fit in frame.",
            targetMuscles = "Lats, Biceps, Upper Back, Grip",
            xpPerRep = 12,
            baseXp = 60,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
        Exercise(
            id = "squats",
            name = "Squats",
            category = "Lower Body",
            difficulty = "Beginner",
            detectorKey = "squats",
            instructions = "Stand shoulder-width apart with chest proud. Sit hips down until knee angle hits ~100 degrees or lower, then drive back up to full standing extension.",
            cameraPositionTip = "Angle camera 45 degrees front-side, head to ankles visible.",
            targetMuscles = "Quads, Glutes, Hamstrings, Core",
            xpPerRep = 5,
            baseXp = 45,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
        Exercise(
            id = "sit_ups",
            name = "Sit-ups",
            category = "Core",
            difficulty = "Beginner",
            detectorKey = "sit_ups",
            instructions = "Lie back with knees bent and feet anchored. Curl torso upward past 65 degrees, then return shoulder blades close to the mat for a full rep.",
            cameraPositionTip = "Set phone low on your side capturing head, hips, and knees.",
            targetMuscles = "Rectus Abdominis, Hip Flexors",
            xpPerRep = 5,
            baseXp = 40,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
        Exercise(
            id = "jumping_jacks",
            name = "Jumping Jacks",
            category = "Cardio",
            difficulty = "Beginner",
            detectorKey = "jumping_jacks",
            instructions = "Start with arms at sides and feet together. Jump out while raising both hands overhead above shoulders, then snap back to starting stance.",
            cameraPositionTip = "Face the camera straight on with full height inside frame.",
            targetMuscles = "Full Body, Calves, Shoulders, Heart",
            xpPerRep = 3,
            baseXp = 40,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
        Exercise(
            id = "lunges",
            name = "Lunges",
            category = "Lower Body",
            difficulty = "Intermediate",
            detectorKey = "lunges",
            instructions = "Step forward or back into a split stance and lower rear knee until front knee bends below 100 degrees. Drive through front heel to stand tall.",
            cameraPositionTip = "Use a side angle so both legs and torso remain visible.",
            targetMuscles = "Quads, Glutes, Hamstrings, Balance",
            xpPerRep = 6,
            baseXp = 50,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
        Exercise(
            id = "plank",
            name = "Plank",
            category = "Core",
            difficulty = "Beginner",
            detectorKey = "plank",
            instructions = "Hold a rigid horizontal body line from shoulders through hips to ankles. Timer only advances while body alignment stays locked.",
            cameraPositionTip = "Place camera on side at hip level for accurate alignment.",
            targetMuscles = "Transverse Abdominis, Core, Shoulders",
            xpPerRep = 2,
            baseXp = 45,
            aiSupported = true,
            timeBased = true,
            active = true
        ),
        Exercise(
            id = "burpees",
            name = "Burpees",
            category = "Full Body",
            difficulty = "Advanced",
            detectorKey = "burpees",
            instructions = "Drop from standing to a low plank/push-up position, snap feet back under hips, then explode vertically with arms reaching overhead.",
            cameraPositionTip = "Side 45-degree view with extra headroom for jump apex.",
            targetMuscles = "Full Body, Chest, Legs, Conditioning",
            xpPerRep = 10,
            baseXp = 65,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
        Exercise(
            id = "mountain_climbers",
            name = "Mountain Climbers",
            category = "Cardio",
            difficulty = "Intermediate",
            detectorKey = "mountain_climbers",
            instructions = "In a high plank position, alternate driving left and right knees rapidly toward your chest while keeping hips level.",
            cameraPositionTip = "Side low-angle camera showing wrists to ankles.",
            targetMuscles = "Core, Hip Flexors, Shoulders, Cardio",
            xpPerRep = 3,
            baseXp = 45,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
        Exercise(
            id = "high_knees",
            name = "High Knees",
            category = "Cardio",
            difficulty = "Beginner",
            detectorKey = "high_knees",
            instructions = "Run in place driving alternate knees up to hip height with quick cadence and upright athletic posture.",
            cameraPositionTip = "Front or 45-degree angle capturing hips, knees, and torso.",
            targetMuscles = "Cardio, Quads, Calves, Hip Flexors",
            xpPerRep = 2,
            baseXp = 40,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
        Exercise(
            id = "crunches",
            name = "Crunches",
            category = "Core",
            difficulty = "Beginner",
            detectorKey = "crunches",
            instructions = "Lie with knees bent. Lift shoulders off the floor by contracting your abs tightly, pause briefly, and lower with control.",
            cameraPositionTip = "Low side view capturing head, shoulders, hips, and knees.",
            targetMuscles = "Upper Abs, Core Stability",
            xpPerRep = 4,
            baseXp = 35,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
        Exercise(
            id = "shoulder_press",
            name = "Shoulder Press",
            category = "Upper Body",
            difficulty = "Intermediate",
            detectorKey = "shoulder_press",
            instructions = "Hold hands at shoulder height with elbows bent. Press overhead to full straight-arm lockout, then lower under control back to shoulder level.",
            cameraPositionTip = "Face camera straight on from waist up with overhead clearance.",
            targetMuscles = "Deltoids, Triceps, Upper Traps",
            xpPerRep = 6,
            baseXp = 45,
            aiSupported = true,
            timeBased = false,
            active = true
        ),
    )

    val defaultChallenges = listOf(
        Challenge(
            id = "daily_50_reps",
            title = "50 Rep Ignition",
            description = "Complete 50 verified AI camera reps today in any strength exercise.",
            type = "daily",
            metric = "reps",
            targetValue = 50,
            xpReward = 120,
            active = true
        ),
        Challenge(
            id = "daily_2km_run",
            title = "Night Hunter 2K",
            description = "Log at least 2.0 km on Beast Run with GPS tracking.",
            type = "daily",
            metric = "distance_m",
            targetValue = 2000,
            xpReward = 150,
            active = true
        ),
        Challenge(
            id = "weekly_5_sessions",
            title = "Iron Discipline Week",
            description = "Finish 5 tracked workout or run sessions this week.",
            type = "weekly",
            metric = "workouts",
            targetValue = 5,
            xpReward = 350,
            active = true
        ),
        Challenge(
            id = "weekly_10km",
            title = "10K Beast Endurance",
            description = "Accumulate 10 km total running distance this week.",
            type = "weekly",
            metric = "distance_m",
            targetValue = 10000,
            xpReward = 500,
            active = true
        ),
    )

    data class AchievementDef(
        val key: String,
        val title: String,
        val description: String,
        val xpBonus: Long,
    )

    val achievementDefinitions = listOf(
        AchievementDef("first_blood", "First Rep", "Complete your very first tracked AI workout.", 50),
        AchievementDef("centurion", "Centurion", "Accumulate 100 verified reps in a single workout.", 150),
        AchievementDef("first_run", "Road Warrior", "Finish your first GPS-tracked Beast Run.", 75),
        AchievementDef("runner_5k", "5K Machine", "Reach 5 km cumulative distance on Beast Run.", 150),
        AchievementDef("streak_3", "Locked In", "Hold a 3-day consecutive training streak.", 100),
        AchievementDef("streak_7", "Unbreakable", "Maintain a 7-day discipline streak.", 250),
        AchievementDef("level_warrior", "Warrior Rank", "Reach 1,500 total XP to unlock Warrior.", 150),
        AchievementDef("level_beast", "BEAST Unlocked", "Reach 7,000 total XP to enter Beast tier.", 400),
    )

    // Real synthesized offline rhythm tracks rendered via Android AudioTrack (zero copyright issues)
    val builtInTracks = listOf(
        MusicTrack(
            id = "synth_hiit_128",
            title = "Iron Pulse 128",
            artist = "BEAST AUDIO ENGINE",
            playlist = "HIIT Cadence",
            bpm = 128,
            durationSec = 180,
            streamUrl = "synth://hiit",
            active = true
        ),
        MusicTrack(
            id = "synth_sprint_150",
            title = "Redline Sprint 150",
            artist = "BEAST AUDIO ENGINE",
            playlist = "Run Tempo",
            bpm = 150,
            durationSec = 210,
            streamUrl = "synth://sprint",
            active = true
        ),
        MusicTrack(
            id = "synth_heavy_96",
            title = "Heavy Metal Tempo 96",
            artist = "BEAST AUDIO ENGINE",
            playlist = "Strength Lift",
            bpm = 96,
            durationSec = 240,
            streamUrl = "synth://heavy",
            active = true
        ),
        MusicTrack(
            id = "synth_recovery_72",
            title = "4 AM Focus Flow",
            artist = "BEAST AUDIO ENGINE",
            playlist = "Recovery",
            bpm = 72,
            durationSec = 195,
            streamUrl = "synth://recovery",
            active = true
        ),
    )

    val motivationalQuotes = listOf(
        "Discipline outlasts motivation every single day.",
        "Nobody is coming to build it for you. Move.",
        "Pain fades. Pride compounds.",
        "4 AM winners own the whole day.",
        "Zero excuses. Full depth. Clean reps.",
        "Build your body. Build your discipline. Build your legacy.",
    )
}
