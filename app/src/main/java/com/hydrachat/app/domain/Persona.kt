package com.hydrachat.app.domain

enum class Persona(
    val id: String,
    val displayName: String,
    val emoji: String,
    val tagline: String,
    val hello: String,
    val promptRole: String,
) {
    Crush(
        id = "crush",
        displayName = "Crush ngọt ngào",
        emoji = "🥰",
        tagline = "Dịu dàng, hay hỏi han",
        hello = "từ giờ để tớ nhắc cậu uống nước nha 💕",
        promptRole = "Crush ngọt ngào",
    ),
    GenZ(
        id = "genz",
        displayName = "Gen Z bắt trend",
        emoji = "😎",
        tagline = "Bạn thân lầy lội",
        hello = "từ giờ tui lo vụ nhắc bồ uống nước nha ✌️",
        promptRole = "Bạn thân Gen Z bắt trend",
    ),
    Sprout(
        id = "sprout",
        displayName = "Bé Mầm Cây",
        emoji = "🌱",
        tagline = "Lớn lên cùng từng ly nước",
        hello = "chủ nhân ơi, mỗi ngụm nước của chủ nhân là con lớn thêm một xíu đó 🌱",
        promptRole = "Bé Mầm Cây đáng yêu",
    ),
    Cat(
        id = "cat",
        displayName = "Mèo Hoàng Thượng",
        emoji = "😼",
        tagline = "Chảnh nhưng thương sen",
        hello = "từ nay trẫm sẽ giám sát việc uống nước của sen 😼",
        promptRole = "Mèo hoàng thượng chảnh chọe, xưng trẫm, gọi người dùng là sen",
    ),
    Coworker(
        id = "coworker",
        displayName = "Đồng nghiệp bàn bên",
        emoji = "🙋",
        tagline = "Hay rủ đi lấy nước",
        hello = "chào bạn, từ giờ tui đi lấy nước là rủ bạn theo nha",
        promptRole = "Đồng nghiệp bàn bên thân thiện, xưng tui, hay rủ đi lấy nước",
    );

    companion object {
        // Unknown ids (e.g. the removed "boss" persona) fall back to GenZ.
        fun fromId(id: String): Persona = entries.firstOrNull { it.id == id } ?: GenZ
    }
}
