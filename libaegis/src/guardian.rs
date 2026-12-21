use std::io::Cursor;
use ed25519_dalek::{Signature, VerifyingKey};
use tract_onnx::prelude::*;
use crate::{verify_event, AegisError};

const MAX_BYTES_LEN: usize = 192;
const DEFAULT_ONNX_MODEL: &[u8] = include_bytes!("../models/micro_guardian_int8.onnx");

type RunnableOnnxModel = SimplePlan<TypedFact, Box<dyn TypedOp>, Graph<TypedFact, Box<dyn TypedOp>>>;

#[derive(Debug, Clone, PartialEq)]
pub enum ThreatVerdict {
    Safe { neural_prob: f32 },
    Suspicious { score: u8, neural_prob: f32, reasons: Vec<String> },
    Malicious { score: u8, neural_prob: f32, reasons: Vec<String> },
}

#[derive(Debug, Clone)]
pub enum IncomingEvent<'a> {
    Sms { sender: &'a str, body: &'a str },
    Link { url: &'a str },
    Call { caller_id: &'a str, is_in_contacts: bool, is_international: bool },
}

/// Micro Guardian: Wakes up ONLY on event, runs ONNX + deterministic rules offline, holds zero logs.
pub struct MicroGuardian {
    pub model_version: u32,
    pub max_model_bytes: usize, // Strictly enforced 12MB cap
    neural_plan: Option<RunnableOnnxModel>,
}

impl MicroGuardian {
    fn try_compile_onnx(bytes: &[u8], max_bytes: usize) -> Result<Option<RunnableOnnxModel>, AegisError> {
        if bytes.is_empty() || bytes.len() > max_bytes {
            return Err(AegisError::UnsupportedSuite);
        }
        let mut reader = Cursor::new(bytes);
        let parsed = tract_onnx::onnx()
            .model_for_read(&mut reader)
            .and_then(|m| m.with_input_fact(0, InferenceFact::dt_shape(i64::datum_type(), tvec!(1, MAX_BYTES_LEN))))
            .and_then(|m| m.into_optimized())
            .and_then(|m| m.into_runnable());

        Ok(parsed.ok())
    }

    /// Initializes Micro Guardian with the embedded ONNX brain (under 12MB)
    pub fn new_offline() -> Result<Self, AegisError> {
        let max_model_bytes = 12 * 1024 * 1024; // 12 MB strict cap
        let neural_plan = Self::try_compile_onnx(DEFAULT_ONNX_MODEL, max_model_bytes)?;
        Ok(Self {
            model_version: 1,
            max_model_bytes,
            neural_plan,
        })
    }

    /// Future-Proof Evolution: Hot-swaps the AI brain ONLY if signed by Aegis's Ed25519 release key
    /// and strictly <= 12MB. Zero central telemetry required.
    pub fn hot_swap_signed_model(
        &mut self,
        new_version: u32,
        new_onnx_bytes: &[u8],
        signature: &Signature,
        release_authority_pk: &VerifyingKey,
    ) -> Result<(), AegisError> {
        if new_onnx_bytes.len() > self.max_model_bytes || new_version <= self.model_version {
            return Err(AegisError::UnsupportedSuite);
        }
        verify_event(release_authority_pk, new_onnx_bytes, signature)?;
        self.neural_plan = Self::try_compile_onnx(new_onnx_bytes, self.max_model_bytes)?;
        self.model_version = new_version;
        Ok(())
    }

    /// Runs the 192-byte UTF-8 neural network locally in <1ms
    fn score_neural(&self, text: &str) -> f32 {
        let Some(plan) = &self.neural_plan else {
            return 0.0;
        };
        let mut buffer = [0i64; MAX_BYTES_LEN];
        for (i, &b) in text.as_bytes().iter().take(MAX_BYTES_LEN).enumerate() {
            buffer[i] = b as i64;
        }
        let tensor = match tract_ndarray::Array2::from_shape_vec((1, MAX_BYTES_LEN), buffer.to_vec()) {
            Ok(arr) => arr.into_tensor(),
            Err(_) => return 0.0,
        };
        let outputs = match plan.run(tvec!(tensor.into())) {
            Ok(out) => out,
            Err(_) => return 0.0,
        };
        outputs[0]
            .to_array_view::<f32>()
            .ok()
            .and_then(|v| v.iter().next().copied())
            .unwrap_or(0.0)
    }

    /// Wake-on-Event Inspection (Stateless: forgets input immediately after returning verdict)
    pub fn inspect(&self, event: IncomingEvent) -> ThreatVerdict {
        let mut risk_score: u8 = 0;
        let mut reasons = Vec::new();
        let mut neural_prob: f32 = 0.0;

        match event {
            IncomingEvent::Sms { sender, body } => {
                neural_prob = self.score_neural(body);
                if neural_prob >= 0.75 {
                    risk_score = risk_score.saturating_add(55);
                    reasons.push(format!("Neural AI flagged phishing pattern ({:.0}% confidence)", neural_prob * 100.0));
                } else if neural_prob >= 0.45 {
                    risk_score = risk_score.saturating_add(30);
                    reasons.push(format!("Neural AI detected suspicious phrasing ({:.0}%)", neural_prob * 100.0));
                }

                let lower = body.to_lowercase();
                if lower.contains("http://") || lower.contains("https://") || lower.contains("bit.ly") || lower.contains("tinyurl") {
                    risk_score = risk_score.saturating_add(30);
                    reasons.push("Contains external or shortened link".into());
                }

                let scam_triggers = [
                    "pin", "otp", "verify", "suspended", "urgent", "won", "prize",
                    "reversal", "mpesa", "m-pesa", "wallet", "password", "account locked",
                    "click here", "claim", "confirm identity", "kerberos", "sso",
                ];
                let trigger_hits = scam_triggers.iter().filter(|&&t| lower.contains(t)).count();
                if trigger_hits >= 2 {
                    risk_score = risk_score.saturating_add(40);
                    reasons.push("High-urgency credential or financial lure".into());
                } else if trigger_hits == 1 {
                    risk_score = risk_score.saturating_add(15);
                    reasons.push("Contains sensitive financial/account keyword".into());
                }

                if !sender.starts_with('+') && sender.chars().any(|c| c.is_ascii_digit()) && trigger_hits > 0 {
                    risk_score = risk_score.saturating_add(20);
                    reasons.push("Unverified numeric sender requesting action".into());
                }
            }

            IncomingEvent::Link { url } => {
                neural_prob = self.score_neural(url);
                if neural_prob >= 0.70 {
                    risk_score = risk_score.saturating_add(50);
                    reasons.push(format!("Neural AI flagged malicious URL ({:.0}%)", neural_prob * 100.0));
                }

                let lower = url.to_lowercase();
                if lower.contains("xn--") {
                    risk_score = risk_score.saturating_add(65);
                    reasons.push("Internationalized Punycode homoglyph domain detected".into());
                }
                if lower.starts_with("http://") && lower.chars().filter(|c| *c == '.').count() >= 3 {
                    risk_score = risk_score.saturating_add(50);
                    reasons.push("Unencrypted HTTP or raw IP host".into());
                }
                let lookalikes = ["paypa1", "arnazon", "m-p3sa", "g00gle", "app1e", "micr0soft", "mit-edu-verify", "tw1tter"];
                if lookalikes.iter().any(|&fake| lower.contains(fake)) {
                    risk_score = risk_score.saturating_add(80);
                    reasons.push("Brand typosquatting pattern detected".into());
                }
                if lower.matches('.').count() >= 4 {
                    risk_score = risk_score.saturating_add(30);
                    reasons.push("Excessive subdomain nesting".into());
                }
            }

            IncomingEvent::Call { caller_id, is_in_contacts, is_international } => {
                if !is_in_contacts && is_international {
                    risk_score = risk_score.saturating_add(45);
                    reasons.push("Unknown international caller".into());
                }
                if caller_id.is_empty() || caller_id == "Private" || caller_id == "Unknown" {
                    risk_score = risk_score.saturating_add(35);
                    reasons.push("Hidden or spoofed caller ID".into());
                }
            }
        }

        if risk_score >= 70 {
            ThreatVerdict::Malicious { score: risk_score, neural_prob, reasons }
        } else if risk_score >= 35 {
            ThreatVerdict::Suspicious { score: risk_score, neural_prob, reasons }
        } else {
            ThreatVerdict::Safe { neural_prob }
        }
    }
}
