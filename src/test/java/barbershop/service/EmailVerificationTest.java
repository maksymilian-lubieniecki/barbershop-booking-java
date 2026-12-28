package barbershop.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EmailVerificationTest {

    @Test
    void acceptsOnlyTheCodeItMade() {
        var verification = new EmailVerification();
        String code = verification.generateCode();

        assertTrue(code.matches("\\d{6}"));
        assertTrue(verification.verify(code));
        assertFalse(verification.verify("000000"));
    }

    @Test
    void nothingIsAcceptedBeforeACodeIsMade() {
        assertFalse(new EmailVerification().verify(null));
    }
}
