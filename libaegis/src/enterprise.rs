use ed25519_dalek::{Signature, SigningKey, VerifyingKey};
use serde::{Deserialize, Serialize};
use zeroize::Zeroizing;
use crate::{recover_master_key, sign_event, split_master_key, verify_event, AegisError};

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub enum DeploymentTier {
    PersonalSovereign, // Default: 2-of-3 trusted friends/family
    EnterpriseQuorum,  // Custom M-of-N (e.g., MIT, Amazon, Twitter/X, Scale AI)
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct GuardianSlot {
    pub slot_index: u8,
    pub role_label: String, // e.g., "Friend 1", "Department Head", "Major Shareholder", "CISO"
    pub shard_hex: String,
}

#[derive(Debug, Clone, Serialize, Deserialize)]
pub struct GovernancePolicy {
    pub org_or_user_id: String,
    pub tier: DeploymentTier,
    pub threshold_m: u8,
    pub total_guardians_n: u8,
    pub allowed_roles: Vec<String>,
    pub enforce_zero_telemetry: bool, // Strictly true: Aegis never collects user data
    pub max_ai_model_bytes: usize,    // Enforced <= 12MB
}

impl GovernancePolicy {
    /// Standard Personal Policy: 3-Friend Social Recovery (2-of-3 threshold)
    pub fn new_personal(user_label: &str) -> Self {
        Self {
            org_or_user_id: user_label.to_string(),
            tier: DeploymentTier::PersonalSovereign,
            threshold_m: 2,
            total_guardians_n: 3,
            allowed_roles: vec!["Trusted Friend 1".into(), "Trusted Friend 2".into(), "Trusted Friend 3".into()],
            enforce_zero_telemetry: true,
            max_ai_model_bytes: 12 * 1024 * 1024,
        }
    }

    /// Custom Enterprise Policy: Institution chooses its own M-of-N roles (Dept Head, Shareholder, etc.)
    pub fn new_enterprise(org_name: &str, threshold_m: u8, roles: Vec<String>) -> Result<Self, AegisError> {
        let total_n = roles.len() as u8;
        if threshold_m < 2 || total_n < threshold_m {
            return Err(AegisError::RecoveryFailed);
        }
        Ok(Self {
            org_or_user_id: org_name.to_string(),
            tier: DeploymentTier::EnterpriseQuorum,
            threshold_m,
            total_guardians_n: total_n,
            allowed_roles: roles,
            enforce_zero_telemetry: true,
            max_ai_model_bytes: 12 * 1024 * 1024,
        })
    }

    /// Splits the user/org master key across the chosen guardians with role labels
    pub fn provision_guardian_shards(&self, master_key: &[u8; 32]) -> Result<Vec<GuardianSlot>, AegisError> {
        if !self.enforce_zero_telemetry {
            return Err(AegisError::UnsupportedSuite);
        }
        let raw_shards = split_master_key(master_key, self.threshold_m, self.total_guardians_n)?;
        let mut slots = Vec::with_capacity(raw_shards.len());
        for (i, shard) in raw_shards.into_iter().enumerate() {
            let role = self.allowed_roles.get(i).cloned().unwrap_or_else(|| format!("Guardian {}", i + 1));
            slots.push(GuardianSlot {
                slot_index: (i + 1) as u8,
                role_label: role,
                shard_hex: encode_hex(&shard),
            });
        }
        Ok(slots)
    }

    /// Recovers the master key offline once M guardians present their shards
    pub fn execute_quorum_recovery(&self, presented_slots: &[GuardianSlot]) -> Result<Zeroizing<[u8; 32]>, AegisError> {
        if (presented_slots.len() as u8) < self.threshold_m {
            return Err(AegisError::RecoveryFailed);
        }
        let mut raw_shards = Vec::with_capacity(presented_slots.len());
        for slot in presented_slots {
            raw_shards.push(decode_hex(&slot.shard_hex)?);
        }
        recover_master_key(self.threshold_m, &raw_shards)
    }

    /// Signs the policy with the user's or organization's Ed25519 root key so no third party can alter it
    pub fn sign_manifest(&self, admin_signing_key: &SigningKey) -> Result<(String, Signature), AegisError> {
        let json = serde_json::to_string(self).map_err(|_| AegisError::CryptoFailure)?;
        let sig = sign_event(admin_signing_key, json.as_bytes());
        Ok((json, sig))
    }

    /// Verifies an offline policy manifest before a device enforces it
    pub fn verify_and_load(
        json_manifest: &str,
        signature: &Signature,
        admin_verifying_key: &VerifyingKey,
    ) -> Result<Self, AegisError> {
        verify_event(admin_verifying_key, json_manifest.as_bytes(), signature)?;
        let policy: GovernancePolicy = serde_json::from_str(json_manifest).map_err(|_| AegisError::CryptoFailure)?;
        if !policy.enforce_zero_telemetry || policy.max_ai_model_bytes > 12 * 1024 * 1024 {
            return Err(AegisError::UnsupportedSuite);
        }
        Ok(policy)
    }
}

fn encode_hex(bytes: &[u8]) -> String {
    bytes.iter().map(|b| format!("{:02x}", b)).collect()
}

fn decode_hex(hex: &str) -> Result<Vec<u8>, AegisError> {
    if hex.len() % 2 != 0 {
        return Err(AegisError::RecoveryFailed);
    }
    (0..hex.len())
        .step_by(2)
        .map(|i| u8::from_str_radix(&hex[i..i + 2], 16).map_err(|_| AegisError::RecoveryFailed))
        .collect()
}
