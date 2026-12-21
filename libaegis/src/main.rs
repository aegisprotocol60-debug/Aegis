use std::env;
use aegis::enterprise::GovernancePolicy;
use aegis::guardian::{IncomingEvent, MicroGuardian, ThreatVerdict};
use aegis::{open_vault_blob, seal_vault_blob, HybridKeypair};
use rand::rngs::OsRng;
use ed25519_dalek::SigningKey;

fn main() {
    let args: Vec<String> = env::args().collect();
    if args.len() < 2 {
        print_help();
        return;
    }

    match args[1].as_str() {
        "scan" => {
            let text = args.get(2).map(|s| s.as_str()).unwrap_or("");
            if text.is_empty() {
                println!("Usage: aegis scan \"<message or URL>\"");
                return;
            }
            let guardian = MicroGuardian::new_offline().expect("Failed to load Micro Guardian AI");
            let event = if text.starts_with("http://") || text.starts_with("https://") {
                IncomingEvent::Link { url: text }
            } else {
                IncomingEvent::Sms { sender: "Unknown", body: text }
            };

            match guardian.inspect(event) {
                ThreatVerdict::Safe { neural_prob } => {
                    println!("[SAFE] No threat detected (AI risk prob: {:.1}%)", neural_prob * 100.0);
                }
                ThreatVerdict::Suspicious { score, neural_prob, reasons } => {
                    println!("[SUSPICIOUS] Score: {}/100 | AI prob: {:.1}%", score, neural_prob * 100.0);
                    for r in reasons { println!("  - {}", r); }
                }
                ThreatVerdict::Malicious { score, neural_prob, reasons } => {
                    println!("[BLOCKED - MALICIOUS] Score: {}/100 | AI prob: {:.1}%", score, neural_prob * 100.0);
                    for r in reasons { println!("  - {}", r); }
                }
            }
        }

        "demo-vault" => {
            println!("=== AEGIS SOVEREIGN POST-QUANTUM VAULT DEMO ===");
            let alice = HybridKeypair::generate();
            let (pq_ct, eph_pk, bob_key) =
                HybridKeypair::encapsulate_for(&alice.mlkem_ek, &alice.x25519_public).unwrap();
            let alice_key = alice.decapsulate(&pq_ct, &eph_pk).unwrap();
            assert_eq!(*alice_key, *bob_key);
            println!("[1] ML-KEM-512 + X25519 Hybrid Session Key Established (32 bytes, zero custody)");

            let secret = b"Sovereign Secret: Zero Custody, Offline-First, User-Owned.";
            let sealed = seal_vault_blob(&alice_key, secret).unwrap();
            let opened = open_vault_blob(&bob_key, &sealed).unwrap();
            println!("[2] ChaCha20-Poly1305 Vault Sealed & Verified: {:?}", String::from_utf8_lossy(&opened));

            let policy = GovernancePolicy::new_personal("User-001");
            let shards = policy.provision_guardian_shards(&alice_key).unwrap();
            println!("[3] 3-Friend Social Recovery Shards Generated (2-of-3 required):");
            for s in &shards {
                println!("    - {}: {}...", s.role_label, &s.shard_hex[..16]);
            }
            let recovered = policy.execute_quorum_recovery(&[shards[0].clone(), shards[2].clone()]).unwrap();
            println!("[4] Offline 2-of-3 Recovery Success: Key Match = {}", *recovered == *alice_key);
        }

        "demo-enterprise" => {
            let org = args.get(2).map(|s| s.as_str()).unwrap_or("MIT-CSAIL");
            let root_key = SigningKey::generate(&mut OsRng);
            let master_key = [0x99u8; 32];
            let policy = GovernancePolicy::new_enterprise(
                org,
                3,
                vec![
                    "Department Head".into(),
                    "Major Shareholder".into(),
                    "Chief Security Officer".into(),
                    "Lead Architect".into(),
                ],
            ).unwrap();
            let (json, sig) = policy.sign_manifest(&root_key).unwrap();
            let verified = GovernancePolicy::verify_and_load(&json, &sig, &root_key.verifying_key()).unwrap();
            let shards = verified.provision_guardian_shards(&master_key).unwrap();
            println!("=== AEGIS ENTERPRISE QUORUM ({}) ===", verified.org_or_user_id);
            println!("Policy Signed & Verified Offline (Zero Telemetry = {})", verified.enforce_zero_telemetry);
            for s in &shards {
                println!("  Slot {}: {} -> {}...", s.slot_index, s.role_label, &s.shard_hex[..16]);
            }
        }

        _ => print_help(),
    }
}

fn print_help() {
    println!("AEGIS CYBERSECURITY CLI (Post-Quantum + Micro Guardian 12MB AI)");
    println!("Commands:");
    println!("  cargo run -- scan \"<sms or url>\"       Scan a message or link offline");
    println!("  cargo run -- demo-vault               Run ML-KEM-512 + 3-Friend Shamir demo");
    println!("  cargo run -- demo-enterprise [ORG]    Run Enterprise M-of-N Quorum demo");
}
