package com.dietapp_1.dietapp2

import android.content.Context

object ExerciseCatalog {
    const val CAT_CHEST = "chest"
    const val CAT_BACK = "back"
    const val CAT_LEGS = "legs"
    const val CAT_SHOULDERS = "shoulders"
    const val CAT_ARMS = "arms"
    const val CAT_ABS = "abs"
    const val CAT_CARDIO = "cardio"
    const val CAT_ETC = "etc"

    val orderedCategories = listOf(
        CAT_CHEST, CAT_BACK, CAT_LEGS, CAT_SHOULDERS,
        CAT_ARMS, CAT_ABS, CAT_CARDIO, CAT_ETC
    )

    val strengthCategories = listOf(
        CAT_CHEST, CAT_BACK, CAT_LEGS, CAT_SHOULDERS, CAT_ARMS, CAT_ABS
    )

    fun normalizeCategoryKey(raw: String): String = when (raw.trim().lowercase()) {
        "가슴", "chest", "胸", "胸部", "ngực" -> CAT_CHEST
        "등", "back", "背中", "背部", "lưng" -> CAT_BACK
        "하체", "legs", "脚", "下肢", "chân" -> CAT_LEGS
        "어깨", "shoulders", "肩", "肩部", "vai" -> CAT_SHOULDERS
        "팔", "arms", "腕", "手臂", "tay" -> CAT_ARMS
        "복근", "abs", "腹筋", "腹肌", "bụng" -> CAT_ABS
        "유산소", "cardio", "有酸素", "有氧" -> CAT_CARDIO
        else -> CAT_ETC
    }

    fun getCategoryDisplayName(context: Context, key: String): String {
        val resId = when (normalizeCategoryKey(key)) {
            CAT_CHEST -> R.string.part_chest
            CAT_BACK -> R.string.part_back
            CAT_LEGS -> R.string.part_legs
            CAT_SHOULDERS -> R.string.part_shoulders
            CAT_ARMS -> R.string.part_arms
            CAT_ABS -> R.string.part_abs
            CAT_CARDIO -> R.string.part_cardio
            else -> R.string.part_etc
        }
        return context.getString(resId)
    }

    fun getExercisesForCategory(langCode: String, categoryKey: String): List<String> {
        val lang = langCode.lowercase()
        val key = normalizeCategoryKey(categoryKey)
        return when (lang) {
            "en" -> exercisesEn[key]
            "ja" -> exercisesJa[key]
            "zh" -> exercisesZh[key]
            "vi" -> exercisesVi[key]
            else -> exercisesKo[key]
        } ?: exercisesKo[key].orEmpty()
    }

    private val exercisesKo = mapOf(
        CAT_CHEST to listOf("벤치프레스", "인클라인 벤치프레스", "덤벨 프레스", "체스트 프레스", "딥스", "케이블 크로스오버", "푸쉬업"),
        CAT_BACK to listOf("데드리프트", "랫풀다운", "바벨로우", "시티드 로우", "풀업", "원암 덤벨로우", "백 익스텐션"),
        CAT_LEGS to listOf("스쿼트", "레그프레스", "런지", "레그 익스텐션", "레그 컬", "힙 쓰러스트", "카프 레이즈"),
        CAT_SHOULDERS to listOf("숄더프레스", "사이드 레터럴 레이즈", "프론트 레이즈", "리어 델트 플라이", "업라이트 로우", "슈러그"),
        CAT_ARMS to listOf("바벨 컬", "덤벨 컬", "해머 컬", "케이블 푸쉬다운", "트라이셉스 익스텐션", "스컬 크러셔"),
        CAT_ABS to listOf("크런치", "레그레이즈", "플랭크", "행잉 레그레이즈", "케이블 크런치"),
        CAT_CARDIO to listOf("러닝머신", "실내자전거", "천국의 계단", "로잉머신", "일립티컬", "야외 러닝"),
        CAT_ETC to listOf("스트레칭", "전신 서킷", "케틀벨 스윙")
    )

    private val exercisesEn = mapOf(
        CAT_CHEST to listOf("Bench Press", "Incline Bench Press", "Dumbbell Press", "Chest Press", "Dips", "Cable Crossover", "Push-up"),
        CAT_BACK to listOf("Deadlift", "Lat Pulldown", "Barbell Row", "Seated Row", "Pull-up", "One-Arm Dumbbell Row", "Back Extension"),
        CAT_LEGS to listOf("Squat", "Leg Press", "Lunge", "Leg Extension", "Leg Curl", "Hip Thrust", "Calf Raise"),
        CAT_SHOULDERS to listOf("Shoulder Press", "Lateral Raise", "Front Raise", "Rear Delt Fly", "Upright Row", "Shrug"),
        CAT_ARMS to listOf("Barbell Curl", "Dumbbell Curl", "Hammer Curl", "Cable Pushdown", "Triceps Extension", "Skull Crusher"),
        CAT_ABS to listOf("Crunch", "Leg Raise", "Plank", "Hanging Leg Raise", "Cable Crunch"),
        CAT_CARDIO to listOf("Treadmill", "Indoor Bike", "StairMaster", "Rowing Machine", "Elliptical", "Outdoor Run"),
        CAT_ETC to listOf("Stretching", "Full-Body Circuit", "Kettlebell Swing")
    )

    private val exercisesJa = mapOf(
        CAT_CHEST to listOf("ベンチプレス", "インクラインベンチ", "ダンベルプレス", "チェストプレス", "ディップス", "ケーブルクロス", "プッシュアップ"),
        CAT_BACK to listOf("デッドリフト", "ラットプルダウン", "バーベルロウ", "シーテッドロウ", "懸垂", "ワンハンドロウ", "バックエクステンション"),
        CAT_LEGS to listOf("スクワット", "レッグプレス", "ランジ", "レッグエクステンション", "レッグカール", "ヒップスラスト", "カーフレイズ"),
        CAT_SHOULDERS to listOf("ショルダープレス", "サイドレイズ", "フロントレイズ", "リアデルトフライ", "アップライトロウ", "シュラッグ"),
        CAT_ARMS to listOf("バーベルカール", "ダンベルカール", "ハンマーカール", "ケーブルプレスダウン", "トライセプスエクステンション"),
        CAT_ABS to listOf("クランチ", "レッグレイズ", "プランク", "ハンギングレッグレイズ", "ケーブルクランチ"),
        CAT_CARDIO to listOf("ランニングマシン", "エアロバイク", "ステッパー", "ローイング", "クロストレーナー", "屋外ランニング"),
        CAT_ETC to listOf("ストレッチ", "全身サーキット", "ケトルベルスイング")
    )

    private val exercisesZh = mapOf(
        CAT_CHEST to listOf("卧推", "上斜卧推", "哑铃卧推", "器械推胸", "双杠臂屈伸", "绳索夹胸", "俯卧撑"),
        CAT_BACK to listOf("硬拉", "高位下拉", "杠铃划船", "坐姿划船", "引体向上", "单臂哑铃划船", "山羊挺身"),
        CAT_LEGS to listOf("深蹲", "腿举", "箭步蹲", "腿屈伸", "腿弯举", "臀推", "提踵"),
        CAT_SHOULDERS to listOf("推举", "侧平举", "前平举", "反向飞鸟", "直立划船", "耸肩"),
        CAT_ARMS to listOf("杠铃弯举", "哑铃弯举", "锤式弯举", "绳索下压", "臂屈伸"),
        CAT_ABS to listOf("卷腹", "举腿", "平板支撑", "悬垂举腿", "绳索卷腹"),
        CAT_CARDIO to listOf("跑步机", "动感单车", "登山机", "划船机", "椭圆机", "户外跑步"),
        CAT_ETC to listOf("拉伸", "全身循环", "壶铃摇摆")
    )

    private val exercisesVi = mapOf(
        CAT_CHEST to listOf("Đẩy ngực ngang", "Đẩy ngực trên", "Đẩy tạ đơn", "Máy ép ngực", "Xà kép", "Kéo cáp ngực", "Hít đất"),
        CAT_BACK to listOf("Deadlift", "Kéo xô", "Chèo tạ đòn", "Kéo cáp ngồi", "Hít xà đơn", "Chèo tạ đơn", "Gập lưng"),
        CAT_LEGS to listOf("Squat", "Đạp đùi", "Chùng chân", "Đá đùi trước", "Móc đùi sau", "Đẩy hông", "Nhón bắp chân"),
        CAT_SHOULDERS to listOf("Đẩy vai", "Nâng vai ngang", "Nâng vai trước", "Bay vai sau", "Kéo vai đứng", "Nhún cầu vai"),
        CAT_ARMS to listOf("Cuốn tay tạ đòn", "Cuốn tay tạ đơn", "Cuốn búa", "Ép tay sau cáp", "Duỗi tay sau"),
        CAT_ABS to listOf("Gập bụng", "Nâng chân", "Plank", "Treo người nâng chân", "Gập bụng cáp"),
        CAT_CARDIO to listOf("Máy chạy bộ", "Xe đạp trong nhà", "Leo cầu thang", "Máy chèo thuyền", "Chạy ngoài trời"),
        CAT_ETC to listOf("Giãn cơ", "Tập toàn thân", "Vung tạ ấm")
    )
}
