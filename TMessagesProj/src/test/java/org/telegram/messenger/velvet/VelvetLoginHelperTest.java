package org.telegram.messenger.velvet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class VelvetLoginHelperTest {

    @Test
    public void isDefaultAppId_checksOfficialIdInvalidIdsAndBuildFlag() {
        assertTrue(VelvetLoginHelper.isDefaultAppId(4, false));
        assertTrue(VelvetLoginHelper.isDefaultAppId(0, false));
        assertTrue(VelvetLoginHelper.isDefaultAppId(-1, false));
        assertTrue(VelvetLoginHelper.isDefaultAppId(12345678, true));
        assertFalse(VelvetLoginHelper.isDefaultAppId(12345678, false));
    }

    @Test
    public void shouldShowFallbackError_skipsCancelledCodeOnly() {
        assertFalse(VelvetLoginHelper.shouldShowFallbackError(-1000));
        assertTrue(VelvetLoginHelper.shouldShowFallbackError(0));
        assertTrue(VelvetLoginHelper.shouldShowFallbackError(400));
        assertTrue(VelvetLoginHelper.shouldShowFallbackError(403));
        assertTrue(VelvetLoginHelper.shouldShowFallbackError(406));
        assertTrue(VelvetLoginHelper.shouldShowFallbackError(500));
        assertTrue(VelvetLoginHelper.shouldShowFallbackError(-999));
    }

    @Test
    public void isOfficialAppIdRestrictionError_detectsKnownErrorsAndIgnoresOthers() {
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(406, "UPDATE_APP_TO_LOGIN"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(406, null));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(400, "UPDATE_APP_TO_LOGIN"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(400, "APP_VERSION_OUTDATED"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(400, "API_ID_PUBLISHED_FLOOD"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(400, "api_id_invalid"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(403, "RECAPTCHA_CHECK_FAILED"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(403, "RECAPTCHA_FAILED_TIMEOUT"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(403, "INTEGRITY_CHECK_CLASSIC_123_NONCE"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(403, "PLAYINTEGRITY_FAILED_EXCEPTION_TIMEOUT"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(0, "FIREBASE_SMS_REQUIRED"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(406, "SEND_CODE_UNAVAILABLE"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(400, "SEND_CODE_UNAVAILABLE"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(400, "PHONE_NUMBER_APP_SIGNUP_FORBIDDEN"));
        assertTrue(VelvetLoginHelper.isOfficialAppIdRestrictionError(400, "SMS_CODE_CREATE_FAILED"));

        assertFalse(VelvetLoginHelper.isOfficialAppIdRestrictionError(406, "AUTH_KEY_DUPLICATED"));
        assertFalse(VelvetLoginHelper.isOfficialAppIdRestrictionError(400, "PHONE_NUMBER_INVALID"));
        assertFalse(VelvetLoginHelper.isOfficialAppIdRestrictionError(420, "FLOOD_WAIT_30"));
        assertFalse(VelvetLoginHelper.isOfficialAppIdRestrictionError(500, "AUTH_RESTART"));
        assertFalse(VelvetLoginHelper.isOfficialAppIdRestrictionError(400, null));
        assertFalse(VelvetLoginHelper.isOfficialAppIdRestrictionError(400, "   "));
    }

    @Test
    public void formatErrorCodeAndText_handlesNullBlankAndZeroCode() {
        assertEquals("406: UPDATE_APP_TO_LOGIN", VelvetLoginHelper.formatErrorCodeAndText(406, "UPDATE_APP_TO_LOGIN"));
        assertEquals("400: API_ID_INVALID", VelvetLoginHelper.formatErrorCodeAndText(400, "  API_ID_INVALID  "));
        assertEquals("EMPTY_AUTH_RESPONSE", VelvetLoginHelper.formatErrorCodeAndText(0, "EMPTY_AUTH_RESPONSE"));
        assertEquals("Error 500", VelvetLoginHelper.formatErrorCodeAndText(500, null));
        assertEquals("Error 406", VelvetLoginHelper.formatErrorCodeAndText(406, "   "));
    }

    @Test
    public void formatUnhandledSendCodeError_usesDefaultAppIdHintOnlyWhenApplicable() {
        String defaultHint = "Set VELVET_APP_ID and VELVET_APP_HASH.";
        String genericPrefix = "Could not send login code.";

        // Default APP_ID + official restriction error -> actionable default hint + exact code/text
        assertEquals(
                "Set VELVET_APP_ID and VELVET_APP_HASH.\n\n(406: UPDATE_APP_TO_LOGIN)",
                VelvetLoginHelper.formatUnhandledSendCodeError(406, "UPDATE_APP_TO_LOGIN", true, defaultHint, genericPrefix)
        );
        assertEquals(
                "Set VELVET_APP_ID and VELVET_APP_HASH.\n\n(400: API_ID_PUBLISHED_FLOOD)",
                VelvetLoginHelper.formatUnhandledSendCodeError(400, "API_ID_PUBLISHED_FLOOD", true, defaultHint, genericPrefix)
        );

        // Default APP_ID + 406 AUTH_KEY_DUPLICATED -> NOT blamed on APP_ID=4
        assertEquals(
                "Could not send login code.\n\n(406: AUTH_KEY_DUPLICATED)",
                VelvetLoginHelper.formatUnhandledSendCodeError(406, "AUTH_KEY_DUPLICATED", true, defaultHint, genericPrefix)
        );

        // Custom APP_ID + same error -> generic prefix + exact code/text (does not blame APP_ID=4)
        assertEquals(
                "Could not send login code.\n\n(406: UPDATE_APP_TO_LOGIN)",
                VelvetLoginHelper.formatUnhandledSendCodeError(406, "UPDATE_APP_TO_LOGIN", false, defaultHint, genericPrefix)
        );

        // Default APP_ID + unrelated server error -> generic prefix + exact code/text
        assertEquals(
                "Could not send login code.\n\n(500: AUTH_RESTART)",
                VelvetLoginHelper.formatUnhandledSendCodeError(500, "AUTH_RESTART", true, defaultHint, genericPrefix)
        );

        // Null/empty prefix and hint fall back cleanly to raw details
        assertEquals(
                "Error 502",
                VelvetLoginHelper.formatUnhandledSendCodeError(502, null, false, null, "  ")
        );
        assertEquals(
                "Could not send login code.\n\n(406: UPDATE_APP_TO_LOGIN)",
                VelvetLoginHelper.formatUnhandledSendCodeError(406, "UPDATE_APP_TO_LOGIN", true, "", genericPrefix)
        );
    }

    @Test
    public void formatResendError_handlesSimpleAndDiagnosticOverloads() {
        assertEquals("SafetyNet failed\n\n(SEND_CODE_UNAVAILABLE)",
                VelvetLoginHelper.formatResendError("SafetyNet failed", "SEND_CODE_UNAVAILABLE"));
        assertEquals("SafetyNet failed",
                VelvetLoginHelper.formatResendError("SafetyNet failed", null));
        assertEquals("SafetyNet failed",
                VelvetLoginHelper.formatResendError("SafetyNet failed", "   "));
        assertEquals("SEND_CODE_UNAVAILABLE",
                VelvetLoginHelper.formatResendError("", "SEND_CODE_UNAVAILABLE"));
        assertEquals("",
                VelvetLoginHelper.formatResendError(null, null));

        String defaultHint = "Set VELVET_APP_ID and VELVET_APP_HASH.";
        assertEquals(
                "Set VELVET_APP_ID and VELVET_APP_HASH.\n\n(406: SEND_CODE_UNAVAILABLE)",
                VelvetLoginHelper.formatResendError(406, "SEND_CODE_UNAVAILABLE", true, defaultHint, "SafetyNet failed")
        );
        assertEquals(
                "Set VELVET_APP_ID and VELVET_APP_HASH.\n\n(FIREBASE_SMS_REQUIRED)",
                VelvetLoginHelper.formatResendError(0, "FIREBASE_SMS_REQUIRED", true, defaultHint, "SafetyNet failed")
        );
        assertEquals(
                "SafetyNet failed\n\n(Error 500)",
                VelvetLoginHelper.formatResendError(500, null, true, defaultHint, "SafetyNet failed")
        );
        assertEquals(
                "SafetyNet failed",
                VelvetLoginHelper.formatResendError(0, null, true, defaultHint, "SafetyNet failed")
        );
    }

    @Test
    public void formatSendCodeTimeoutError_selectsOfflineOrServerMessageWithFallbacks() {
        assertTrue(VelvetLoginHelper.SEND_CODE_TIMEOUT_MS > VelvetLoginHelper.VERIFICATION_TIMEOUT_MS * 2);
        assertEquals("Offline msg",
                VelvetLoginHelper.formatSendCodeTimeoutError(true, "  Offline msg  ", "Server msg"));
        assertEquals("Server msg",
                VelvetLoginHelper.formatSendCodeTimeoutError(false, "Offline msg", "  Server msg  "));
        assertEquals("Server msg",
                VelvetLoginHelper.formatSendCodeTimeoutError(true, "   ", "Server msg"));
        assertEquals("Offline msg",
                VelvetLoginHelper.formatSendCodeTimeoutError(false, "Offline msg", null));
        assertEquals("SEND_CODE_TIMEOUT",
                VelvetLoginHelper.formatSendCodeTimeoutError(true, null, ""));
    }
}
