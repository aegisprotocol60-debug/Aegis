package com.aegis.security

data class ChatTurnResult(val textEn: String, val textSw: String, val voiceEn: String, val voiceSw: String)

object CitadelChatEngine {
    fun replyToHuman(raw: String): ChatTurnResult? {
        val q = raw.trim().lowercase()

        if (q in listOf("hi", "hello", "hey", "habari", "mambo", "sasa", "niaje", "good morning", "good evening", "yo")) {
            return ChatTurnResult(
                "Hey Abdullahi! Good to hear from you. How is your day going? We can chat about anything on your mind—tech, business, ideas—or inspect any message you want checked.",
                "Habari yako Abdullahi! Siku yako inaendeleaje? Tunaweza kuzungumza kuhusu chochote—teknolojia, biashara, au kukagua ujumbe wowote.",
                "Hey Abdullahi! Good to hear from you. How is your day going? What would you like to talk about?",
                "Habari yako Abdullahi! Siku yako inaendeleaje? Ungependa tuzungumze kuhusu nini leo?"
            )
        }
        if (q.contains("how are you") || q.contains("ukoje") || q.contains("habari gani")) {
            return ChatTurnResult(
                "I'm doing great, Abdullahi—alert, fast, and standing guard over your phone. How are you feeling today?",
                "Niko salama kabisa Abdullahi—nina nguvu na ninalinda simu yako. Wewe unaendeleaje leo?",
                "I'm doing great, Abdullahi! How are you feeling today?",
                "Niko salama kabisa Abdullahi! Wewe unaendeleaje leo?"
            )
        }
        if (q.contains("thank") || q.contains("asante") || q.contains("cool") || q.contains("awesome") || q.contains("nice")) {
            return ChatTurnResult(
                "You're very welcome, Abdullahi! I'm always right here whenever you want to chat or check anything.",
                "Karibu sana Abdullahi! Niko hapa wakati wowote ukihitaji kuzungumza au kukagua chochote.",
                "You're very welcome, Abdullahi! I'm always here when you need me.",
                "Karibu sana Abdullahi! Niko hapa wakati wowote."
            )
        }
        if (q.contains("who are you") || q.contains("your name") || q.contains("who built") || q.contains("wewe ni nani")) {
            return ChatTurnResult(
                "I'm Citadel AI—your personal AI companion and offline cyber guardian, created in Nairobi by Abdullahi Ahmed. I can chat with you naturally and watch over your notifications in real time without ever sending your data to the cloud.",
                "Mimi ni Citadel AI—rafiki yako wa AI na mlinzi wako wa usalama aliyeundwa Nairobi na Abdullahi Ahmed. Tunaweza kuzungumza kawaida na ninalinda arifa zako bila kutuma data yako mtandaoni.",
                "I'm Citadel AI, your personal AI companion and offline cyber guardian, created in Nairobi by Abdullahi Ahmed.",
                "Mimi ni Citadel AI, rafiki yako wa AI na mlinzi wako aliyeundwa Nairobi na Abdullahi Ahmed."
            )
        }
        val isUrlOrSms = q.startsWith("http") || q.contains("mpesa") || q.contains("m-pesa") || q.contains("pin") || q.contains("bit.ly") || q.contains("tinyurl") || q.contains("ksh") || q.contains("kes ") || q.contains("confirmed")
        if (!isUrlOrSms && q.split(" ").size >= 2 && GlobalCyberKnowledge.lookup(raw) == null && !q.contains("breach") && !q.contains("audit") && !q.contains("data") && !q.contains("privacy")) {
            return ChatTurnResult(
                "I hear you, Abdullahi—\"$raw\". While I run 100% offline inside your phone without cloud browsing, I'm always here to brainstorm ideas, talk through tech and cybersecurity, or inspect any message you receive. Tell me more!",
                "Nimekuelewa Abdullahi—\"$raw\". Ingawa nafanya kazi nje ya mtandao ndani ya simu yako, niko tayari kujadili mawazo, teknolojia, au kukagua ujumbe wowote. Niambie zaidi!",
                "I hear you, Abdullahi. While I run completely offline inside your phone, I'm always ready to brainstorm ideas, talk tech, or check any message for you. Tell me more!",
                "Nimekuelewa Abdullahi. Ingawa nafanya kazi nje ya mtandao, niko tayari kujadili mawazo au kukagua ujumbe wowote."
            )
        }
        return null
    }
}
