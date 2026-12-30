package com.example.jiwalltest.identity.services;

import java.util.regex.Pattern;

public final class PhoneNormalizer {

    private static final Pattern VALID_PHONE = Pattern.compile("^221\\d{9}$");
    private static final Pattern SEPARATORS = Pattern.compile("[\\s+().-]");
    private static final Pattern DIGITS_ONLY = Pattern.compile("\\d+");

    private PhoneNormalizer() {
    }

    public static String normalize(String rawPhone) {
        if (rawPhone == null) {
            throw new IllegalArgumentException("Le numéro de téléphone est obligatoire.");
        }

        String phone = SEPARATORS.matcher(rawPhone).replaceAll("");
        if (!DIGITS_ONLY.matcher(phone).matches()) {
            throw invalidFormat();
        }

        if (phone.startsWith("00")) {
            phone = phone.substring(2);
        }
        if (phone.length() == 9) {
            phone = "221" + phone;
        } else if (phone.length() == 10 && phone.startsWith("0")) {
            phone = "221" + phone.substring(1);
        }

        if (!VALID_PHONE.matcher(phone).matches()) {
            throw invalidFormat();
        }
        return phone;
    }

    private static IllegalArgumentException invalidFormat() {
        return new IllegalArgumentException(
                "Format de téléphone invalide : 9 chiffres (ex: 770000001), "
                        + "10 chiffres avec 0 (ex: 0770000001) ou format international 221770000001."
        );
    }
}
