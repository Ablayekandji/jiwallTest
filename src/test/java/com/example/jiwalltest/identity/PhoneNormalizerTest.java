package com.example.jiwalltest.identity;

import com.example.jiwalltest.identity.services.PhoneNormalizer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PhoneNormalizerTest {

    @Test
    void normaliseLesFormatsSenegalaisAcceptes() {
        assertEquals("221770000001", PhoneNormalizer.normalize("770000001"));
        assertEquals("221770000001", PhoneNormalizer.normalize("0770000001"));
        assertEquals("221770000001", PhoneNormalizer.normalize("221770000001"));
        assertEquals("221770000001", PhoneNormalizer.normalize("+221 77 000 00 01"));
        assertEquals("221770000001", PhoneNormalizer.normalize("00221770000001"));
        assertEquals("221770000001", PhoneNormalizer.normalize("77-000-00-01"));
    }

    @Test
    void refuseLesNumerosInvalides() {
        assertThrows(IllegalArgumentException.class, () -> PhoneNormalizer.normalize(null));
        assertThrows(IllegalArgumentException.class, () -> PhoneNormalizer.normalize(""));
        assertThrows(IllegalArgumentException.class, () -> PhoneNormalizer.normalize("12345"));
        assertThrows(IllegalArgumentException.class, () -> PhoneNormalizer.normalize("2217700000019"));
        assertThrows(IllegalArgumentException.class, () -> PhoneNormalizer.normalize("77AB00001"));
    }
}
