use std::{env, fs};
use aegis::enterprise::GovernancePolicy;
use aegis::guardian::{IncomingEvent, MicroGuardian};
use aegis::{open_vault_blob, seal_vault_blob, sign_event, verify_event, HybridKeypair};
use ed25519_dalek::{Signature, SigningKey};
use hkdf::Hkdf;
use rand::rngs::OsRng;
use rand::RngCore;
use sha2::Sha256;

const FOUNDER_ID: &str = "A001404805";
const FOUNDER_PUBLIC_LABEL: &str = "Abdullahi Ahmed";

fn to_hex(b: &[u8]) -> String { b.iter().map(|x| format!("{:02x}", x)).collect() }
fn from_hex(h: &str) -> Vec<u8> { (0..h.len()).step_by(2).filter_map(|i| u8::from_str_radix(&h[i..i+2], 16).ok()).collect() }

fn main() {
    let args: Vec<String> = env::args().collect();
    match args.get(1).map(|s| s.as_str()).unwrap_or("") {
        "scan" => {
            let text = args.get(2).map(|s| s.as_str()).unwrap_or("");
            let g = MicroGuardian::new_offline().expect("AI load failed");
            let ev = if text.starts_with("http") { IncomingEvent::Link { url: text } } else { IncomingEvent::Sms { sender: "Unknown", body: text } };
            println!("{:?}", g.inspect(ev));
        }
        "founder-init" => {
            let dir = format!("{}/founder-vault-{}", env::var("HOME").unwrap(), FOUNDER_ID);
            fs::create_dir_all(&dir).unwrap();

            // Bind Founder ID A001404805 + Public Label "Abdullahi Ahmed" + 256-bit OS entropy
            let mut entropy = [0u8; 32];
            OsRng.fill_bytes(&mut entropy);
            let salt = format!("{}::{}", FOUNDER_ID, FOUNDER_PUBLIC_LABEL);
            let hk = Hkdf::<Sha256>::new(Some(salt.as_bytes()), &entropy);
            let mut seed = [0u8; 32];
            hk.expand(b"AEGIS-FOUNDER-ROOT-V1", &mut seed).unwrap();

            let sk = SigningKey::from_bytes(&seed);
            let vk = sk.verifying_key();

            fs::write(format!("{}/{}_private.hex", dir, FOUNDER_ID), to_hex(&seed)).unwrap();
            fs::write(format!("{}/{}_public.hex", dir, FOUNDER_ID), to_hex(vk.as_bytes())).unwrap();

            // Custom 2-of-3 Founder Recovery Policy with your exact 3 Guardian Labels
            let policy = GovernancePolicy::new_enterprise(
                FOUNDER_PUBLIC_LABEL,
                2,
                vec![
                    "Aegis60".into(),
                    "Ahmed Abdullahi".into(),
                    "Qute generation".into(),
                ],
            ).unwrap();
            let shards = policy.provision_guardian_shards(&seed).unwrap();

            println!("==================================================================");
            println!("  AEGIS FOUNDER AUTHORITY: {} (ID: {})", FOUNDER_PUBLIC_LABEL, FOUNDER_ID);
            println!("==================================================================");
            println!("Public Authority Label: {}", FOUNDER_PUBLIC_LABEL);
            println!("Public Verifying Key:   {}", to_hex(vk.as_bytes()));
            println!("Private Key Saved To:   {}/{}_private.hex", dir, FOUNDER_ID);
            println!("
2-of-3 Named Recovery Shards (Any 2 recover the Founder Root Key):");
            for s in shards {
                println!("  [Shard {} — {}] {}", s.slot_index, s.role_label, s.shard_hex);
            }
        }
        "sign-update" => {
            let path = args.get(2).expect("Pass path to .onnx file");
            let dir = format!("{}/founder-vault-{}", env::var("HOME").unwrap(), FOUNDER_ID);
            let hex = fs::read_to_string(format!("{}/{}_private.hex", dir, FOUNDER_ID)).expect("Run founder-init first");
            let mut kb = [0u8; 32];
            kb.copy_from_slice(&from_hex(hex.trim()));
            let sk = SigningKey::from_bytes(&kb);
            let data = fs::read(path).expect("File not found");
            assert!(data.len() <= 12 * 1024 * 1024, "Exceeds 12MB cap");
            let sig: Signature = sign_event(&sk, &data);
            assert!(verify_event(&sk.verifying_key(), &data, &sig).is_ok());
            fs::write(format!("{}.sig", path), to_hex(&sig.to_bytes())).unwrap();
            println!("[SIGNED BY {} ({})] {} -> {}.sig", FOUNDER_PUBLIC_LABEL, FOUNDER_ID, path, path);
        }
        "demo-vault" => {
            let a = HybridKeypair::generate();
            let (ct, epk, bk) = HybridKeypair::encapsulate_for(&a.mlkem_ek, &a.x25519_public).unwrap();
            let ak = a.decapsulate(&ct, &epk).unwrap();
            let sealed = seal_vault_blob(&ak, b"Zero Custody Post-Quantum").unwrap();
            let opened = open_vault_blob(&bk, &sealed).unwrap();
            println!("[OK] {}", String::from_utf8_lossy(&opened));
        }
        _ => println!("AEGIS ({} | {}) Commands: scan | founder-init | sign-update <file> | demo-vault", FOUNDER_PUBLIC_LABEL, FOUNDER_ID),
    }
}
