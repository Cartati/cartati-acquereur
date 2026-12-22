package com.cartati.acquereur.domain;

public enum Statut {
    EN_ATTENTE, OTP_REQUIS, AUTORISEE, REFUSEE, ANNULEE, CAPTUREE, REMBOURSEE;

    public boolean permet(Statut cible) {
        return switch (this) {
            case EN_ATTENTE -> cible == OTP_REQUIS || OTP_REQUIS.permet(cible);
            case OTP_REQUIS -> cible == AUTORISEE || cible == REFUSEE || cible == ANNULEE;
            case AUTORISEE -> cible == CAPTUREE || cible == ANNULEE;
            case CAPTUREE, REMBOURSEE -> cible == REMBOURSEE;
            case REFUSEE, ANNULEE -> false;
        };
    }
}
