package com.aegis.security

object AegisBridge {
    init {
        System.loadLibrary("aegis")
    }

    external fun nativeScanSms(sender: String, body: String): String
    external fun nativeScanLink(url: String): String
    external fun nativeProvisionShards(userId: String): String
    external fun nativeRecoverVault(threshold: Int, shardsJson: String): String
}
