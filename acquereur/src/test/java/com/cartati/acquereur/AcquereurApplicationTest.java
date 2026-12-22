package com.cartati.acquereur;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AcquereurApplicationTest {
    @Test
    void demarreSurH2SansEureka() {}
}
