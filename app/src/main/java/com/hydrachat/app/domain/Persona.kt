package com.hydrachat.app.domain

/** How each persona sounds to Gemini lives in assets/prompts.json, keyed by [id]. */
enum class Persona(
    val id: String,
    val displayName: String,
    val emoji: String,
    val tagline: String,
    val hello: String,
) {
    // Keeps the old Gen Z id so users who picked Gen Z move to Bestie.
    Bestie(
        id = "genz",
        displayName = "Bestie cà khịa",
        emoji = "😜",
        tagline = "Bạn thân hay chọc quê",
        hello = "từ giờ tui lo vụ nhắc fen uống nước, khô là tui cà khịa liền nha",
    ),
    Coworker(
        id = "coworker",
        displayName = "Đồng nghiệp bàn bên",
        emoji = "🙋",
        tagline = "Hay rủ đi lấy nước",
        hello = "chào bạn, từ giờ tui đi lấy nước là rủ bạn theo nha",
    ),
    Chill(
        id = "chill",
        displayName = "Người lạ vibe chill",
        emoji = "🍃",
        tagline = "Nhắn ngắn, bình thản, không áp lực",
        hello = "chào bạn. từ giờ thỉnh thoảng mình sẽ nhắc bạn uống nước, nhẹ nhàng thôi",
    ),
    // Keeps the old Crush id (same tớ/cậu voice) so users who picked Crush move here.
    Sulky(
        id = "crush",
        displayName = "Người yêu hay dỗi",
        emoji = "😤",
        tagline = "Dỗi yêu nhẹ, dỗ cái là hết",
        hello = "từ giờ tớ nhắc cậu uống nước nha, quên là tớ dỗi đó",
    ),
    Boyfriend(
        id = "boyfriend",
        displayName = "Anh người yêu gia trưởng",
        emoji = "😎",
        tagline = "Hay ra lệnh, nhưng chiều ngầm",
        hello = "từ giờ anh lo vụ nhắc em uống nước. em chỉ cần nghe lời anh là được",
    ),
    Babe(
        id = "babe",
        displayName = "Bé người yêu dễ thương",
        emoji = "🥺",
        tagline = "Nhõng nhẽo, hay làm nũng",
        hello = "từ giờ bé nhắc anh uống nước nha, anh phải nghe bé đó",
    ),
    Cat(
        id = "cat",
        displayName = "Mèo Hoàng Thượng",
        emoji = "😼",
        tagline = "Chảnh nhưng thương sen",
        hello = "từ nay trẫm sẽ giám sát việc uống nước của sen 😼",
    ),
    Sprout(
        id = "sprout",
        displayName = "Bé Mầm Cây",
        emoji = "🌱",
        tagline = "Lớn lên cùng từng ly nước",
        hello = "chủ nhân ơi, mỗi ngụm nước của chủ nhân là con lớn thêm một xíu đó 🌱",
    );

    companion object {
        // Unknown ids (e.g. the removed "boss" persona) fall back to Bestie.
        fun fromId(id: String): Persona = entries.firstOrNull { it.id == id } ?: Bestie
    }
}
