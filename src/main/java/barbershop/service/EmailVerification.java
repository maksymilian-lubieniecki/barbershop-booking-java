package barbershop.service;

import java.security.SecureRandom;

// Makes a 6-digit code and checks what the customer types in
public class EmailVerification {

    private final SecureRandom random = new SecureRandom();
    private String code;

    public String generateCode() {
        code = String.valueOf(100_000 + random.nextInt(900_000));
        return code;
    }

    public boolean verify(String enteredCode) {
        return code != null && code.equals(enteredCode);
    }
}
