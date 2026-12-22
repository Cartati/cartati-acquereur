package com.cartati.acquereur.merchant;

import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import com.cartati.acquereur.domain.*;

@Service
public class Releves {
    public record Total(Statut statut, int nombre, long montant) {}
    public record Jour(LocalDate date, List<Total> totaux, long net) {
        public long montant(Statut statut) {
            return totaux.stream().filter(t -> t.statut == statut).findFirst().map(Total::montant).orElse(0L);
        }

        public String csv() {
            StringBuilder csv = new StringBuilder("date_utc,statut,nombre,centimes,devise\r\n");
            for (var t : totaux) csv.append(date).append(",").append(t.statut).append(",").append(t.nombre)
                    .append(",").append(t.montant).append(",MAD\r\n");
            return csv.toString();
        }
    }
    public record Semaine(List<Jour> jours, Map<Refus,Integer> refus, int enAttente) {}

    private final JdbcTemplate jdbc;
    public Releves(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    private static final String JOINTURE = """
             from historique h join paiement p on p.id=h.paiement_id join commande c on c.id=p.commande_id
             where c.commercant=? and h.date_heure>=? and h.date_heure<?
            """;

    public Jour jour(String marchand, LocalDate date) {
        var debut = date.atStartOfDay().atOffset(ZoneOffset.UTC);
        var lignes = jdbc.query("""
                select h.statut, count(*), sum(c.montant), sum(h.centimes_rembourses)
                """ + JOINTURE + " group by h.statut order by h.statut", (rs,n) -> {
            var etat = Statut.valueOf(rs.getString(1));
            long centimes = etat == Statut.REMBOURSEE ? rs.getBigDecimal(4).longValueExact() :
                    rs.getBigDecimal(3).movePointRight(2).longValueExact();
            return new Total(etat, rs.getInt(2), centimes);
        }, marchand, debut, debut.plusDays(1));
        var jour = new Jour(date, lignes, 0);
        return new Jour(date, lignes, jour.montant(Statut.CAPTUREE) - jour.montant(Statut.REMBOURSEE));
    }

    public Semaine semaine(String marchand, LocalDate date) {
        var jours = date.minusDays(6).datesUntil(date.plusDays(1)).map(j -> jour(marchand,j)).toList();
        var fin = date.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC);
        Map<Refus,Integer> motifs = new EnumMap<>(Refus.class);
        jdbc.query("select p.code_refus, count(*) " + JOINTURE + " and h.statut='REFUSEE' group by p.code_refus",
                rs -> { motifs.put(Refus.valueOf(rs.getString(1)),rs.getInt(2)); }, marchand, fin.minusDays(7), fin);
        int attente = jdbc.queryForObject("""
                select count(*) from paiement p join commande c on c.id=p.commande_id
                where c.commercant=? and p.statut in ('EN_ATTENTE','OTP_REQUIS') and p.cree_le>=? and p.cree_le<?
                """, Integer.class, marchand, fin.minusDays(1), fin);
        return new Semaine(jours,motifs,attente);
    }
}
