use jni::objects::{JClass, JString};
use jni::sys::{jint, jstring};
use jni::JNIEnv;
use rand::rngs::OsRng;
use rand::RngCore;
use serde_json::json;

use crate::enterprise::{DeploymentTier, GovernancePolicy, GuardianSlot};
use crate::guardian::{IncomingEvent, MicroGuardian, ThreatVerdict};

fn to_jstring(env: &mut JNIEnv, val: String) -> jstring {
    env.new_string(val)
        .expect("Failed to create Java string")
        .into_raw()
}

/// 1. Wake-on-SMS: Inspects incoming SMS offline in <1ms and returns JSON verdict
#[no_mangle]
pub extern "system" fn Java_com_aegis_security_AegisBridge_nativeScanSms<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    sender: JString<'local>,
    body: JString<'local>,
) -> jstring {
    let sender_str: String = env.get_string(&sender).map(|s| s.into()).unwrap_or_default();
    let body_str: String = env.get_string(&body).map(|s| s.into()).unwrap_or_default();

    let result_json = match MicroGuardian::new_offline() {
        Ok(guardian) => match guardian.inspect(IncomingEvent::Sms {
            sender: &sender_str,
            body: &body_str,
        }) {
            ThreatVerdict::Safe { neural_prob } => json!({
                "status": "SAFE",
                "score": 0,
                "neural_prob": neural_prob,
                "reasons": []
            }),
            ThreatVerdict::Suspicious { score, neural_prob, reasons } => json!({
                "status": "SUSPICIOUS",
                "score": score,
                "neural_prob": neural_prob,
                "reasons": reasons
            }),
            ThreatVerdict::Malicious { score, neural_prob, reasons } => json!({
                "status": "MALICIOUS",
                "score": score,
                "neural_prob": neural_prob,
                "reasons": reasons
            }),
        },
        Err(_) => json!({ "status": "ERROR", "score": 0, "reasons": ["Engine init failed"] }),
    };

    to_jstring(&mut env, result_json.to_string())
}

/// 2. Wake-on-Link: Inspects URL before browser opens
#[no_mangle]
pub extern "system" fn Java_com_aegis_security_AegisBridge_nativeScanLink<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    url: JString<'local>,
) -> jstring {
    let url_str: String = env.get_string(&url).map(|s| s.into()).unwrap_or_default();

    let result_json = match MicroGuardian::new_offline() {
        Ok(guardian) => match guardian.inspect(IncomingEvent::Link { url: &url_str }) {
            ThreatVerdict::Safe { neural_prob } => json!({ "status": "SAFE", "score": 0, "neural_prob": neural_prob, "reasons": [] }),
            ThreatVerdict::Suspicious { score, neural_prob, reasons } => json!({ "status": "SUSPICIOUS", "score": score, "neural_prob": neural_prob, "reasons": reasons }),
            ThreatVerdict::Malicious { score, neural_prob, reasons } => json!({ "status": "MALICIOUS", "score": score, "neural_prob": neural_prob, "reasons": reasons }),
        },
        Err(_) => json!({ "status": "ERROR", "score": 0, "reasons": ["Engine init failed"] }),
    };

    to_jstring(&mut env, result_json.to_string())
}

/// 3. Sovereign 3-Friend / Enterprise Provisioning (Zero Custody)
#[no_mangle]
pub extern "system" fn Java_com_aegis_security_AegisBridge_nativeProvisionShards<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    user_id: JString<'local>,
) -> jstring {
    let user_str: String = env.get_string(&user_id).map(|s| s.into()).unwrap_or_else(|_| "SovereignUser".into());
    let mut master_key = [0u8; 32];
    OsRng.fill_bytes(&mut master_key);

    let policy = GovernancePolicy::new_personal(&user_str);
    let output = match policy.provision_guardian_shards(&master_key) {
        Ok(slots) => json!({
            "ok": true,
            "threshold": policy.threshold_m,
            "guardians": slots
        }),
        Err(_) => json!({ "ok": false }),
    };

    to_jstring(&mut env, output.to_string())
}

/// 4. Offline Quorum Recovery from Guardian QR Shards
#[no_mangle]
pub extern "system" fn Java_com_aegis_security_AegisBridge_nativeRecoverVault<'local>(
    mut env: JNIEnv<'local>,
    _class: JClass<'local>,
    threshold: jint,
    shards_json: JString<'local>,
) -> jstring {
    let raw_json: String = env.get_string(&shards_json).map(|s| s.into()).unwrap_or_default();
    let slots: Vec<GuardianSlot> = match serde_json::from_str(&raw_json) {
        Ok(s) => s,
        Err(_) => return to_jstring(&mut env, json!({ "ok": false, "error": "Invalid QR shards" }).to_string()),
    };

    let policy = GovernancePolicy {
        org_or_user_id: "Recovery".into(),
        tier: DeploymentTier::PersonalSovereign,
        threshold_m: threshold as u8,
        total_guardians_n: slots.len() as u8,
        allowed_roles: vec![],
        enforce_zero_telemetry: true,
        max_ai_model_bytes: 12 * 1024 * 1024,
    };

    let output = match policy.execute_quorum_recovery(&slots) {
        Ok(key) => json!({
            "ok": true,
            "recovered_key_preview": format!("{:02x}{:02x}...{:02x}{:02x}", key[0], key[1], key[30], key[31])
        }),
        Err(_) => json!({ "ok": false, "error": "Insufficient or invalid guardian shards" }),
    };

    to_jstring(&mut env, output.to_string())
}
