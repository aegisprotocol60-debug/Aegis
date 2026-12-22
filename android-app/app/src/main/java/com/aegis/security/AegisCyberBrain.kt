package com.aegis.security

data class CyberIntelResponse(
    val corner1: String, val corner2: String, val corner3: String, val corner4: String,
    val banner: String, val report: String, val spoken: String, val isAlert: Boolean
)

object AegisCyberBrain {
    fun queryKnowledge(rawInput: String, blockedCount: Int, totalScans: Int): CyberIntelResponse? {
        val q = rawInput.lowercase()
        if (q.contains("who are you") || q.contains("introduce") || q.contains("next gen") || q.contains("satellite")) {
            return CyberIntelResponse(
                "$blockedCount BLOCKED\nORBITAL GUARD", "ML-KEM-512 + X25519\nQUANTUM LOCKED",
                "0 BYTES LEAKED\nAIR-GAPPED", "67KB ONNX AI\n<1ms NEURAL",
                "SATELLITE CORE // NEXT-GEN CYBER DEFENSE ONLINE",
                "IDENTITY: A.E.G.I.S. (Autonomous Edge Guardian & Intelligence System).\n\n• ARCHITECTURE: Next-generation offline cybersecurity intelligence operating with zero cloud dependency.\n• MISSION: Neutralize social engineering, mobile-money fraud, and quantum threats in <1ms.",
                "I am Aegis, your next-generation autonomous cybersecurity defense system. Operating completely offline, I protect your communications, keys, and identity using post-quantum cryptography and real-time edge neural analysis.",
                false
            )
        }
        if (q.contains("quantum") || q.contains("encryption") || q.contains("ml-kem") || q.contains("cryptography")) {
            return CyberIntelResponse(
                "$blockedCount BLOCKED\nSHIELD ARMED", "NIST FIPS 203\nML-KEM-512 + X25519",
                "CHACHA20-POLY1305\nZERO CUSTODY", "ED25519 SIGNED\nCRYPTO-AGILE",
                "QUANTUM TELEMETRY // POST-QUANTUM LATTICE ACTIVE",
                "POST-QUANTUM DEFENSE BRIEFING:\n\n1. HYBRID KEY EXCHANGE: Combines NIST ML-KEM-512 lattice cryptography with X25519 elliptic curves to defeat future quantum computers.\n2. AEAD VAULT: Seals local secrets with ChaCha20-Poly1305 and wipes RAM keys immediately.",
                "Aegis secures your vault with hybrid NIST M L Kem 512 and X 25519 post-quantum encryption. Even if a quantum computer intercepts your encrypted data today, it cannot break the lattice seal.",
                false
            )
        }
        if (q.contains("mpesa") || q.contains("m-pesa") || q.contains("sim") || q.contains("scam") || q.contains("phishing") || q.contains("fraud")) {
            return CyberIntelResponse(
                "$blockedCount BLOCKED\nSMS INTERCEPT ON", "ZERO MONEY CUSTODY\nPIN GUARD ACTIVE",
                "0 BYTES UPLOADED\nLOCAL SCAN ONLY", "MULTILINGUAL AI\nSWAHILI + ENGLISH",
                "MOBILE-MONEY SHIELD // ANTI-FRAUD NEURAL MATRIX",
                "MOBILE-MONEY & SIM-SWAP DEFENSE PROTOCOL:\n\n1. REAL-TIME SMS SHIELD: Intercepts fake M-PESA reversals, Fuliza lures, and malicious shortlinks in <1ms offline.\n2. GOLDEN RULE: Never enter your PIN on a browser link or share an OTP code with anyone.",
                "Aegis monitors incoming messages offline for fake M-Pesa reversals, loan scams, and phishing links. Never share your PIN or one-time code, and let Aegis inspect suspicious links before you tap.",
                false
            )
        }
        if (q.contains("ransomware") || q.contains("malware") || q.contains("virus") || q.contains("wifi") || q.contains("hack")) {
            return CyberIntelResponse(
                "$blockedCount BLOCKED\nINTRUSION ZERO", "HARDWARE KEYSTORE\nISOLATED ENCLAVE",
                "AIR-GAPPED CORE\nNO CLOUD EXPOSURE", "BEHAVIORAL SCAN\n<1ms LATENCY",
                "THREAT INTELLIGENCE // ZERO-TRUST DEVICE HARDENING",
                "CYBER HARDENING & ANTI-MALWARE DIRECTIVE:\n\n1. NETWORK ISOLATION: Aegis declares zero internet permissions, eliminating remote command-and-control backdoors.\n2. WI-FI & APK HYGIENE: Avoid unencrypted public Wi-Fi for banking and verify app signatures.",
                "To defeat malware and network attacks, Aegis runs completely air-gapped with zero internet permissions. Always avoid sensitive transactions on open public Wi-Fi and verify every app signature before installing.",
                false
            )
        }
        if (q.contains("shard") || q.contains("recover") || q.contains("backup") || q.contains("lost phone")) {
            return CyberIntelResponse(
                "$blockedCount BLOCKED\nQUORUM READY", "SHAMIR GF(256)\n2-OF-3 RECOVERY",
                "USER-OWNED KEYS\nNO SERVER COPY", "KEYSTORE BOUND\nTAMPER EVIDENT",
                "SOVEREIGN RECOVERY // 2-OF-3 GUARDIAN PROTOCOL",
                "SOVEREIGN KEY RECOVERY ARCHITECTURE:\n\n• Your master key is split mathematically into 3 shards across trusted guardians. Any 2 shards restore your vault offline if your phone is lost or damaged.",
                "If your device is ever lost or destroyed, any two of your three trusted guardians can combine their recovery shards offline to restore your master key, without any central server ever holding your secrets.",
                false
            )
        }
        return null
    }
}
