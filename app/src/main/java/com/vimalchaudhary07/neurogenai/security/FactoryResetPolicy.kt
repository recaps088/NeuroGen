package com.vimalchaudhary07.neurogenai.security

/** Fail closed on missing confirmation, device authentication, or required app PIN. */
internal object FactoryResetPolicy {
    const val CONFIRMATION = "DELETE"
    fun permits(confirmation: String, deviceAuthenticated: Boolean, deviceSecure: Boolean,
                pinConfigured: Boolean, pinVerified: Boolean): Boolean =
        confirmation == CONFIRMATION && deviceAuthenticated && deviceSecure &&
            (!pinConfigured || pinVerified)
}
