# AEGIS — Post-Quantum, Zero-Custody, Offline-First Cybersecurity

Aegis protects individuals and institutions (universities, fintechs, and enterprises) from phishing, mobile-money fraud, and quantum-era attacks without holding user funds or invading privacy.

## Three Strict Principles
1. **Zero Money Custody:** Aegis never holds, routes, or safeguards user funds.
2. **Offline-First Performance:** Zero cloud servers, zero telemetry, and **zero `INTERNET` permission** in the Android manifest.
3. **User-Owned Keys:** Hardware-backed keys (Android Keystore) with offline 2-of-3 Social Recovery or custom M-of-N Enterprise Quorums.

## Core Architecture
- **Micro Guardian (<12 MB Edge AI):** Wakes up *only* on incoming SMS, link, or call metadata (`<1ms` inference), powered by a quantized UTF-8 byte-level ONNX neural network (`tract-onnx`) + deterministic anti-spoofing rules.
- **Hybrid Quantum-Safe Engine:** NIST `ML-KEM-512` + `X25519` hybrid key encapsulation (`HKDF-SHA256`), `ChaCha20-Poly1305` crypto-agile stream cipher, and `Ed25519` hardware signatures.
- **Sovereign Quorum Recovery:** Shamir's Secret Sharing (`2-of-3` personal or custom `M-of-N` institutional roles) with Ed25519-signed offline updates.
