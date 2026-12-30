package com.example.jiwalltest.observation;

import com.example.jiwalltest.observation.services.ObservationDeduplicationKey;
import java.time.Instant;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ObservationDeduplicationKeyTest {

    @Test
    void memeAuteurMemeJourMemeTexteProduitLaMemeCleQuelQueSoitLInstant() {
        String morning = ObservationDeduplicationKey.generate(
                3L,
                Instant.parse("2026-12-21T10:05:00Z"),
                "L'infiltration est toujours là."
        );
        String afternoon = ObservationDeduplicationKey.generate(
                3L,
                Instant.parse("2026-12-21T15:05:00Z"),
                "  l'infiltration   est toujours là.  "
        );

        assertEquals(morning, afternoon);
    }

    @Test
    void laCleChangeSiLeJourLAuteurOuLeTexteChange() {
        Instant monday = Instant.parse("2026-12-21T10:05:00Z");
        String reference = ObservationDeduplicationKey.generate(3L, monday, "Fuite au B202.");

        assertNotEquals(
                reference,
                ObservationDeduplicationKey.generate(3L, Instant.parse("2026-12-22T10:05:00Z"), "Fuite au B202.")
        );
        assertNotEquals(
                reference,
                ObservationDeduplicationKey.generate(4L, monday, "Fuite au B202.")
        );
        assertNotEquals(
                reference,
                ObservationDeduplicationKey.generate(3L, monday, "Fuite au B202, toujours pas réparée.")
        );
    }
}
