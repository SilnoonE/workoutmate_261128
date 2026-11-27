package com.dietapp_1.dietapp2

data class WeightRecord(
    val id: Long = System.currentTimeMillis(),
    val weight: Double = 0.0, // 체중
    val timestamp: Long = System.currentTimeMillis(),
    val memo: String = "",
    
    // 추가 필드 (운동 기록)
    val exerciseCategory: String = "", // 가슴, 등, 하체 등
    val exerciseName: String = "", // 벤치프레스, 랫풀다운 등
    val customExerciseName: String = "", // 직접 입력한 운동명
    val workoutWeightKg: Double = 0.0, // 운동 중량
    val sets: Int = 0,
    val reps: Int = 0,
    val cardioMinutes: Int = 0,
    val cardioDistanceKm: Double = 0.0,
    
    // InBody fields
    val inbodyScore: Double = 0.0,
    val skeletalMuscleMass: Double = 0.0,
    val bodyFatMass: Double = 0.0
)
