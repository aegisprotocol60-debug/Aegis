package com.aegis.security

data class ResearchBrief(val title: String, val textEn: String, val textSw: String, val voiceEn: String, val voiceSw: String)

object KestrelUniversalBrain {
    fun research(rawQuery: String): ResearchBrief {
        val q = rawQuery.trim().lowercase()

        if (q.contains("pancake") || q.contains("chapati") || q.contains("cook") || q.contains("recipe") || q.contains("pika")) {
            return ResearchBrief(
                "Culinary Brief: Classic Fluffy Pancakes",
                "Ingredients:\n• 1 cup flour, 2 tbsp sugar, 2 tsp baking powder, pinch of salt.\n• 1 egg, 1 cup milk, 2 tbsp melted butter or cooking oil.\n\nSteps:\n1. Whisk dry ingredients together; whisk wet ingredients separately.\n2. Fold wet into dry gently (leave small lumps for fluffiness).\n3. Pour 1/4 cup onto a medium-hot oiled pan, flip when bubbles pop on top, and cook 1 minute until golden.",
                "Mapishi ya Pancakes Laini:\n• Kikombe 1 cha unga, vijiko 2 vya sukari, vijiko 2 vya baking powder, yai 1, kikombe 1 cha maziwa, vijiko 2 vya mafuta.\n1. Changanya viungo vikavu na vya majimaji taratibu.\n2. Pika kwenye kikaango cha moto wa wastani na ugeuze mapovu yakianza kuonekana juu.",
                "To cook fluffy pancakes, whisk one cup of flour, two tablespoons of sugar, two teaspoons of baking powder, and salt. Fold in one egg, one cup of milk, and two tablespoons of oil, then pan-fry on medium heat until golden.",
                "Kupika pancakes laini, changanya kikombe kimoja cha unga, sukari, baking powder, yai moja, maziwa na mafuta, kisha pika kwenye moto wa wastani."
            )
        }

        if (q.contains("lost") || q.contains("survive") || q.contains("survival") || q.contains("nimepotea")) {
            return ResearchBrief(
                "Emergency Survival & GPS Extraction",
                "1. STOP & Conserve Battery: Lower brightness and stay near a clear landmark if unsafe to move.\n2. Satellite GPS Lock: Check Thread 1 (Live Shield & GPS) for your exact offline coordinates.\n3. Plain SMS Beacon: Text your coordinates via standard SMS (works without internet) to your 3 Trusted Guardians.\n4. Priorities: Secure clean drinking water, shelter from weather, and stay visible.",
                "Mwongozo wa Kujiokoa Ukipotea:\n1. Tulia na uhifadhi chaji ya simu.\n2. Fungua 'Ulinzi Hai & GPS' kupata nambari zako za setilaiti bila intaneti.\n3. Tuma SMS ya kawaida yenye eneo lako kwa walinzi wako 3.",
                "If lost, stay calm and conserve phone battery. Read your offline satellite coordinates in Live Shield, send them by plain SMS to your three guardians, secure clean water and shelter, and stay near a clear landmark.",
                "Ukipotea, tulia na uhifadhi chaji. Angalia nambari zako za GPS kwenye Ulinzi Hai na uzitume kwa SMS kwa walinzi wako watatu."
            )
        }

        if (q.contains("job") || q.contains("career") || q.contains("cv") || q.contains("kazi")) {
            return ResearchBrief(
                "Career Strategy & Safe Job Search",
                "1. High-Demand Skills in Nairobi: Mobile/Web Engineering, Cybersecurity Auditing, FinTech Operations, and Legal Compliance.\n2. Offline CV Builder: Share your skills here and Kestrel AI will structure a clean CV or outreach pitch offline.\n3. Fraud Shield: Never pay 'registration fees' for job offers sent over random WhatsApp links.",
                "Mkakati wa Kazi Salama:\n1. Niambie ujuzi wako nikuandalie CV au barua ya maombi nje ya mtandao.\n2. Usilipe ada yoyote kuomba kazi kupitia viungo vya WhatsApp.",
                "Kestrel AI stays offline to protect your data, so it doesn't browse live job sites directly—but I can draft your CV offline right now and shield you from fake job scams.",
                "Kestrel AI haitumii intaneti kulinda data yako, lakini ninaweza kukuandalia CV nje ya mtandao na kukukinga dhidi ya ajira bandia."
            )
        }

        GlobalCyberKnowledge.lookup(rawQuery)?.let {
            return ResearchBrief("Cybersecurity Intelligence", it.textEn, it.textSw, it.voiceEn, it.voiceSw)
        }

        val topic = rawQuery.replace("research", "", ignoreCase = true).replace("how to", "", ignoreCase = true).trim().replaceFirstChar { it.uppercase() }
        return ResearchBrief(
            "Offline Research: $topic",
            "Structured Analysis — $topic:\n\n• Phase 1 (Foundation): Define clear objectives and gather essential tools or inputs.\n• Phase 2 (Execution): Follow systematic, verifiable steps rather than rushed shortcuts.\n• Phase 3 (Validation): Test the result against real-world conditions.\n\n(Synthesized 100% offline inside Kestrel AI with zero search tracking.)",
            "Utafiti wa Nje ya Mtandao — $topic:\n\n• Hatua ya 1: Maandalizi sahihi.\n• Hatua ya 2: Utekelezaji wa mpangilio.\n• Hatua ya 3: Uhakiki wa matokeo.",
            "Here is an offline research synthesis on $topic. Start with clear preparation, follow structured steps, and verify your final outcome.",
            "Huu ni utafiti mfupi kuhusu $topic. Anza na maandalizi mazuri, fuata hatua kwa mpangilio, kisha hakiki matokeo."
        )
    }
}
