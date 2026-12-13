package com.photoflow.app.feature.missions.data

enum class MissionLevel(val label: String, val points: Int) {
    Easy("קל", 10),
    Medium("בינוני", 20),
    Hard("מאתגר", 35)
}

data class Mission(val id: Int, val text: String, val level: MissionLevel)

object MissionBank {
    private fun e(id: Int, t: String) = Mission(id, t, MissionLevel.Easy)
    private fun m(id: Int, t: String) = Mission(id, t, MissionLevel.Medium)
    private fun h(id: Int, t: String) = Mission(id, t, MissionLevel.Hard)

    val all: List<Mission> = listOf(
        e(1, "צלמו משהו בצבע ורוד"),
        e(2, "צלמו את השמיים עכשיו"),
        e(3, "צלמו משהו עגול"),
        e(4, "צלמו ארוחה צבעונית"),
        e(5, "צלמו משהו ששמח אתכם"),
        e(6, "צלמו משהו בצבע כחול"),
        e(7, "צלמו כוס או ספל יפים"),
        e(8, "צלמו צמח או פרח"),
        e(9, "צלמו משהו שמזכיר לכם חופש"),
        e(10, "צלמו את הפינה האהובה עליכם בבית"),
        e(11, "צלמו משהו בצבע צהוב"),
        e(12, "צלמו משהו רך ונעים למגע"),
        m(13, "צלמו צל מעניין"),
        m(14, "צלמו תמונה מזווית מיוחדת"),
        m(15, "צלמו השתקפות במים או בזכוכית"),
        m(16, "צלמו תמונה סימטרית"),
        m(17, "צלמו משהו יפה שאנשים בדרך כלל לא שמים לב אליו"),
        m(18, "צלמו מרקם מעניין"),
        m(19, "צלמו מבט מלמעלה"),
        m(20, "צלמו דלת או חלון יפים"),
        m(21, "צלמו קווים שמובילים את העין, כמו דרך או גדר"),
        m(22, "צלמו משהו שחוזר על עצמו, כמו דפוס"),
        m(23, "צלמו אור חם של שקיעה או של בוקר"),
        m(24, "צלמו מסגרת בתוך מסגרת"),
        h(25, "צרו תמונה עם שלושה צבעים בלבד"),
        h(26, "צלמו ארבעה צבעים שונים באותה תמונה"),
        h(27, "צלמו מזווית נמוכה מאד"),
        h(28, "צלמו פרט קטן מאד מקרוב"),
        h(29, "צלמו קומפוזיציה עם הרבה מרחב ריק"),
        h(30, "צלמו תמונה שמתאימה לשחור לבן"),
        h(31, "צלמו חפץ אחד משלוש זוויות ובחרו את הטובה"),
        h(32, "צלמו תנועה מטושטשת בכוונה"),
        h(33, "צלמו סיפור שלם בתמונה אחת"),
        h(34, "צלמו חפץ ישן עם סיפור"),
        h(35, "צלמו אותיות או מילה שנוצרו מחפצים"),
        h(36, "צלמו תמונה עם עומק: קדמה, אמצע ורקע")
    )

    fun byId(id: Int): Mission? = all.firstOrNull { it.id == id }

    fun daily(epochDay: Long): Mission = all[(epochDay % all.size).toInt()]
}

data class Achievement(val title: String, val desc: String, val value: Int, val goal: Int) {
    val unlocked: Boolean get() = value >= goal
}

fun buildAchievements(s: MissionStats, streak: Int): List<Achievement> = listOf(
    Achievement("🌱 ראשית הדרך", "השלימו משימת צילום ראשונה", s.completed, 1),
    Achievement("📸 מצלמת מתחילה", "השלימו 5 משימות", s.completed, 5),
    Achievement("🔭 ציידת רגעים", "השלימו 25 משימות", s.completed, 25),
    Achievement("🏔️ אתגר קשה", "השלימו 3 משימות מאתגרות", s.hard, 3),
    Achievement("🔥 רצף של 3 ימים", "השתתפו שלושה ימים ברצף", streak, 3),
    Achievement("🌈 רצף של שבוע", "השתתפו שבעה ימים ברצף", streak, 7),
    Achievement("👑 רצף של 30 יום", "השתתפו שלושים ימים ברצף", streak, 30),
    Achievement("✂️ עורכת מתחילה", "שמרו תמונה ערוכה אחת", s.edited, 1),
    Achievement("🎨 עורכת מקצועית", "שמרו 10 תמונות ערוכות", s.edited, 10),
    Achievement("🧩 הקולאז' הראשון", "צרו קולאז' ושמרו אותו", s.collages, 1),
    Achievement("💎 אספנית נקודות", "אספו 100 נקודות", s.points, 100),
    Achievement("🏆 אלופת נקודות", "אספו 500 נקודות", s.points, 500)
)
