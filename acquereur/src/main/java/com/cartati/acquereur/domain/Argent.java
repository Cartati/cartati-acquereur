package com.cartati.acquereur.domain;

import com.cartati.acquereur.exception.BusinessException;
import java.math.BigDecimal;

public final class Argent {
    private Argent() {}

    public static BigDecimal mad(long centimes) {
        if (centimes < 1) throw BusinessException.invalid();
        return BigDecimal.valueOf(centimes, 2);
    }

    public static long centimes(BigDecimal mad) {
        if (mad.signum() < 0 || mad.scale() > 2) throw BusinessException.invalid();
        try {
            return mad.movePointRight(2).longValueExact();
        } catch (ArithmeticException invalid) {
            throw BusinessException.invalid();
        }
    }
}
