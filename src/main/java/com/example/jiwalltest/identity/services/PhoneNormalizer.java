package com.example.jiwalltest.identity.services;

import java.util.regex.Pattern;

public final class PhoneNormalizer {

    private static final Pattern VALID_PHONE = Pattern.compile("^221\\d{9}$");
    private static final Pattern SEPARATORS = Pattern.compile("[\\s+().-]");

    private PhoneNormalizer() {
    }

    public static String normalize(String rawPhone) {
        if (rawPhone == null) {
            throw new IllegalArgumentException("Le numéro de téléphone est obligatoire.");
        }

        String phone = SEPARATORS.matcher(rawPhone).replaceAll("");
        if (!VALID_PHONE.matcher(phone).matches()) {
            throw new IllegalArgumentException(
                    "Format de téléphone invalide : 221 suivi de 9 chiffres attendu."
            );
        }
        return phone;
    }
}
