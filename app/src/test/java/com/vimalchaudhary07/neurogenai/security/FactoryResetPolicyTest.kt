package com.vimalchaudhary07.neurogenai.security

import org.junit.Assert.*
import org.junit.Test

class FactoryResetPolicyTest {
    @Test fun requiresAllConfiguredFactors() {
        assertTrue(FactoryResetPolicy.permits("DELETE", true, true, true, true))
        assertFalse(FactoryResetPolicy.permits("DELETE", true, true, true, false))
        assertFalse(FactoryResetPolicy.permits("DELETE", false, true, true, true))
        assertFalse(FactoryResetPolicy.permits("DELETE", true, false, true, true))
        assertFalse(FactoryResetPolicy.permits("delete", true, true, true, true))
    }
    @Test fun noAppPinStillRequiresDeviceCredential() {
        assertTrue(FactoryResetPolicy.permits("DELETE", true, true, false, false))
        assertFalse(FactoryResetPolicy.permits("DELETE", false, true, false, false))
        assertFalse(FactoryResetPolicy.permits("DELETE", true, false, false, false))
    }
}
