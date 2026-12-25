package com.brightforth.hakikisha.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ErasureTest {

    @Test
    void theListFromAuthIsOneIdPerLine() {
        assertEquals(List.of("u1", "u2", "u3"), List.copyOf(Erasure.parse("u1\nu2\r\n\n  u3  \nu2\n")));
    }

    @Test
    void anEmptyAnswerListsNobody() {
        assertTrue(Erasure.parse(null).isEmpty());
        assertTrue(Erasure.parse("").isEmpty());
        assertTrue(Erasure.parse("\n \n").isEmpty());
    }
}
