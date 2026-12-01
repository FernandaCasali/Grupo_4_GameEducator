package org.example.grupo_4_gameeducator.shared.config;

import org.junit.jupiter.api.Test;

import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RelogioConfigTest {

    @Test
    void relogioEmUtc() {
        assertEquals(ZoneOffset.UTC, new RelogioConfig().relogio().getZone());
    }
}
