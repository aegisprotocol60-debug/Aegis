use chacha20poly1305::{
    aead::{Aead, KeyInit, Payload},
    ChaCha20Poly1305, Nonce,
};
use ed25519_dalek::{Signature, Signer, SigningKey, Verifier, VerifyingKey};
use hkdf::Hkdf;
use ml_kem::{
    kem::{Decapsulate, Encapsulate},
    EncodedSizeUser, KemCore, MlKem512,
};
use rand::rngs::OsRng;
use rand::RngCore;
use sharks::{Share, Sharks};
use sha2::Sha256;
use thiserror::Error;
use x25519_dalek::{EphemeralSecret, PublicKey as X25519PublicKey, StaticSecret};
use zeroize::{Zeroize, Zeroizing};

pub const PROTOCOL_MAGIC: &[u8; 4] = b"AEGS";
pub const SUITE_V1_HYBRID_PQC: u8 = 0x01; // ML-KEM-512 + X25519 + ChaCha20-Poly1305

#[derive(Error, Debug)]
pub enum AegisError {
    #[error("Cryptographic operation failed")]
    CryptoFailure,
    #[error("Invalid or unsupported crypto-agile protocol header")]
    UnsupportedSuite,
    #[error("Insufficient or corrupted Shamir recovery shards")]
    RecoveryFailed,
    #[error("Signature verification failed")]
    InvalidSignature,
}

/// 1. HYBRID QUANTUM-SAFE HANDSHAKE (ML-KEM-512 + X25519 -> HKDF-SHA256)
pub struct HybridKeypair {
    pub mlkem_dk: <MlKem512 as KemCore>::DecapsulationKey,
    pub mlkem_ek: <MlKem512 as KemCore>::EncapsulationKey,
    pub x25519_secret: StaticSecret,
    pub x25519_public: X25519PublicKey,
}

impl HybridKeypair {
    pub fn generate() -> Self {
        let (mlkem_dk, mlkem_ek) = MlKem512::generate(&mut OsRng);
        let x25519_secret = StaticSecret::random_from_rng(OsRng);
        let x25519_public = X25519PublicKey::from(&x25519_secret);
        Self {
            mlkem_dk,
            mlkem_ek,
            x25519_secret,
            x25519_public,
        }
    }

    pub fn encapsulate_for(
        recipient_mlkem_ek: &<MlKem512 as KemCore>::EncapsulationKey,
        recipient_x25519_pk: &X25519PublicKey,
    ) -> Result<(Vec<u8>, X25519PublicKey, Zeroizing<[u8; 32]>), AegisError> {
        let (pq_ct, pq_ss) = recipient_mlkem_ek
            .encapsulate(&mut OsRng)
            .map_err(|_| AegisError::CryptoFailure)?;

        let eph_secret = EphemeralSecret::random_from_rng(OsRng);
        let eph_public = X25519PublicKey::from(&eph_secret);
        let classical_ss = eph_secret.diffie_hellman(recipient_x25519_pk);

        let mut combined_ikm = Zeroizing::new(Vec::with_capacity(64));
        combined_ikm.extend_from_slice(pq_ss.as_slice());
        combined_ikm.extend_from_slice(classical_ss.as_bytes());

        let hk = Hkdf::<Sha256>::new(Some(b"AEGIS-HYBRID-V1"), &combined_ikm);
        let mut session_key = Zeroizing::new([0u8; 32]);
        hk.expand(b"session-key", &mut *session_key)
            .map_err(|_| AegisError::CryptoFailure)?;

        Ok((pq_ct.as_slice().to_vec(), eph_public, session_key))
    }

    pub fn decapsulate(
        &self,
        pq_ct_bytes: &[u8],
        sender_eph_pk: &X25519PublicKey,
    ) -> Result<Zeroizing<[u8; 32]>, AegisError> {
        let pq_ct = ml_kem::Ciphertext::<MlKem512>::try_from(pq_ct_bytes)
            .map_err(|_| AegisError::CryptoFailure)?;
        let pq_ss = self
            .mlkem_dk
            .decapsulate(&pq_ct)
            .map_err(|_| AegisError::CryptoFailure)?;

        let classical_ss = self.x25519_secret.diffie_hellman(sender_eph_pk);

        let mut combined_ikm = Zeroizing::new(Vec::with_capacity(64));
        combined_ikm.extend_from_slice(pq_ss.as_slice());
        combined_ikm.extend_from_slice(classical_ss.as_bytes());

        let hk = Hkdf::<Sha256>::new(Some(b"AEGIS-HYBRID-V1"), &combined_ikm);
        let mut session_key = Zeroizing::new([0u8; 32]);
        hk.expand(b"session-key", &mut *session_key)
            .map_err(|_| AegisError::CryptoFailure)?;

        Ok(session_key)
    }
}

/// 2. CRYPTO-AGILE FAST STREAM ENCRYPTION (ChaCha20-Poly1305)
pub fn seal_vault_blob(key: &[u8; 32], plaintext: &[u8]) -> Result<Vec<u8>, AegisError> {
    let cipher = ChaCha20Poly1305::new(key.into());
    let mut nonce_bytes = [0u8; 12];
    OsRng.fill_bytes(&mut nonce_bytes);
    let nonce = Nonce::from_slice(&nonce_bytes);

    let mut header = Vec::with_capacity(17);
    header.extend_from_slice(PROTOCOL_MAGIC);
    header.push(SUITE_V1_HYBRID_PQC);
    header.extend_from_slice(&nonce_bytes);

    let ciphertext = cipher
        .encrypt(
            nonce,
            Payload {
                msg: plaintext,
                aad: &header,
            },
        )
        .map_err(|_| AegisError::CryptoFailure)?;

    let mut packet = header;
    packet.extend_from_slice(&ciphertext);
    Ok(packet)
}

pub fn open_vault_blob(key: &[u8; 32], packet: &[u8]) -> Result<Zeroizing<Vec<u8>>, AegisError> {
    if packet.len() < 17 || &packet[0..4] != PROTOCOL_MAGIC || packet[4] != SUITE_V1_HYBRID_PQC {
        return Err(AegisError::UnsupportedSuite);
    }
    let header = &packet[0..17];
    let nonce = Nonce::from_slice(&packet[5..17]);
    let ciphertext = &packet[17..];

    let cipher = ChaCha20Poly1305::new(key.into());
    let plaintext = cipher
        .decrypt(
            nonce,
            Payload {
                msg: ciphertext,
                aad: header,
            },
        )
        .map_err(|_| AegisError::CryptoFailure)?;

    Ok(Zeroizing::new(plaintext))
}

/// 3. HARDWARE IDENTITY SIGNATURES (Ed25519)
pub fn sign_event(signing_key: &SigningKey, message: &[u8]) -> Signature {
    signing_key.sign(message)
}

pub fn verify_event(
    verifying_key: &VerifyingKey,
    message: &[u8],
    signature: &Signature,
) -> Result<(), AegisError> {
    verifying_key
        .verify(message, signature)
        .map_err(|_| AegisError::InvalidSignature)
}

/// 4. SOVEREIGN 3-FRIEND / ENTERPRISE QUORUM RECOVERY (Shamir Secret Sharing)
pub fn split_master_key(
    master_key: &[u8; 32],
    threshold: u8,
    total_guardians: u8,
) -> Result<Vec<Vec<u8>>, AegisError> {
    if threshold < 2 || total_guardians < threshold {
        return Err(AegisError::RecoveryFailed);
    }
    let sharks = Sharks(threshold);
    let dealer = sharks.dealer(master_key);
    let shares: Vec<Vec<u8>> = dealer
        .take(total_guardians as usize)
        .map(|s| Vec::from(&s))
        .collect();
    Ok(shares)
}

pub fn recover_master_key(
    threshold: u8,
    guardian_shards: &[Vec<u8>],
) -> Result<Zeroizing<[u8; 32]>, AegisError> {
    let sharks = Sharks(threshold);
    let shares: Result<Vec<Share>, _> = guardian_shards
        .iter()
        .map(|bytes| Share::try_from(bytes.as_slice()))
        .collect();
    let shares = shares.map_err(|_| AegisError::RecoveryFailed)?;

    let mut recovered = sharks
        .recover(&shares)
        .map_err(|_| AegisError::RecoveryFailed)?;

    if recovered.len() != 32 {
        recovered.zeroize();
        return Err(AegisError::RecoveryFailed);
    }

    let mut key = Zeroizing::new([0u8; 32]);
    key.copy_from_slice(&recovered);
    recovered.zeroize();
    Ok(key)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_full_aegis_post_quantum_and_recovery_flow() {
        let alice = HybridKeypair::generate();
        let (pq_ct, eph_pk, bob_session_key) =
            HybridKeypair::encapsulate_for(&alice.mlkem_ek, &alice.x25519_public).unwrap();
        let alice_session_key = alice.decapsulate(&pq_ct, &eph_pk).unwrap();
        assert_eq!(*bob_session_key, *alice_session_key);

        let secret_note = b"Aegis Sovereign Vault: Zero Custody, Post-Quantum Safe.";
        let sealed = seal_vault_blob(&alice_session_key, secret_note).unwrap();
        let opened = open_vault_blob(&bob_session_key, &sealed).unwrap();
        assert_eq!(&*opened, secret_note);

        let shards = split_master_key(&alice_session_key, 2, 3).unwrap();
        assert_eq!(shards.len(), 3);
        let recovered_key = recover_master_key(2, &[shards[0].clone(), shards[2].clone()]).unwrap();
        assert_eq!(*recovered_key, *alice_session_key);

        let id_key = SigningKey::generate(&mut OsRng);
        let sig = sign_event(&id_key, &sealed);
        assert!(verify_event(&id_key.verifying_key(), &sealed, &sig).is_ok());
    }
}

pub mod guardian;

#[cfg(test)]
mod guardian_tests {
    use super::*;
    use crate::guardian::{IncomingEvent, MicroGuardian, ThreatVerdict};

    #[test]
    fn test_live_onnx_micro_guardian_and_signed_evolution() {
        let mut guardian = MicroGuardian::new_offline().expect("Failed to load ONNX model");

        // 1. Safe everyday SMS
        let safe_msg = guardian.inspect(IncomingEvent::Sms {
            sender: "+254700000001",
            body: "Hey, are we still meeting at the coffee shop at 3pm today?",
        });
        println!("Safe SMS verdict: {:?}", safe_msg);
        assert!(matches!(safe_msg, ThreatVerdict::Safe { .. }));

        // 2. Enterprise / Global Phishing SMS (scored by live ONNX neural net + rules)
        let scam_sms = guardian.inspect(IncomingEvent::Sms {
            sender: "0799123456",
            body: "MIT IT Helpdesk: Your Kerberos password expires in 2 hours. Reset now: http://mit-edu-verify.net",
        });
        println!("Enterprise Phishing verdict: {:?}", scam_sms);
        match scam_sms {
            ThreatVerdict::Malicious { score, .. } => assert!(score >= 70),
            other => panic!("Expected Malicious verdict, got {:?}", other),
        }

        // 3. International homoglyph / typosquatted link
        let fake_link = guardian.inspect(IncomingEvent::Link {
            url: "https://xn--paypa1-8ve.com",
        });
        println!("Homoglyph Link verdict: {:?}", fake_link);
        match fake_link {
            ThreatVerdict::Malicious { score, .. } => assert!(score >= 70),
            other => panic!("Expected Malicious verdict, got {:?}", other),
        }

        // 4. Future-proof self-evolution: Ed25519-signed real ONNX hot-swap
        let release_key = SigningKey::generate(&mut OsRng);
        let real_onnx_bytes = include_bytes!("../models/micro_guardian_int8.onnx");
        let sig = sign_event(&release_key, real_onnx_bytes);

        assert!(guardian
            .hot_swap_signed_model(2, real_onnx_bytes, &sig, &release_key.verifying_key())
            .is_ok());
        assert_eq!(guardian.model_version, 2);
    }
}

pub mod enterprise;

#[cfg(test)]
mod enterprise_tests {
    use super::*;
    use crate::enterprise::GovernancePolicy;

    #[test]
    fn test_enterprise_and_personal_quorum_governance() {
        let org_root_key = SigningKey::generate(&mut OsRng);
        let master_vault_key = [0xABu8; 32];

        // 1. Institution (e.g., MIT / Scale AI) defines a 3-of-5 custom governance quorum
        let policy = GovernancePolicy::new_enterprise(
            "MIT-CSAIL-Research",
            3,
            vec![
                "Department Head".into(),
                "Major Shareholder / Board Trustee".into(),
                "Chief Information Security Officer".into(),
                "Lead Systems Architect".into(),
                "General Counsel".into(),
            ],
        )
        .unwrap();

        // 2. Sign & verify manifest offline (zero central server)
        let (manifest_json, sig) = policy.sign_manifest(&org_root_key).unwrap();
        let loaded_policy =
            GovernancePolicy::verify_and_load(&manifest_json, &sig, &org_root_key.verifying_key()).unwrap();

        // 3. Provision 5 role-labeled shards & recover using 3 of them (Dept Head + Shareholder + CISO)
        let slots = loaded_policy.provision_guardian_shards(&master_vault_key).unwrap();
        assert_eq!(slots.len(), 5);

        let quorum = vec![slots[0].clone(), slots[1].clone(), slots[2].clone()];
        let recovered = loaded_policy.execute_quorum_recovery(&quorum).unwrap();
        assert_eq!(*recovered, master_vault_key);

        // 4. Reject recovery with fewer than 3 guardians
        let insufficient = vec![slots[0].clone(), slots[1].clone()];
        assert!(loaded_policy.execute_quorum_recovery(&insufficient).is_err());
    }
}
pub mod ffi;
