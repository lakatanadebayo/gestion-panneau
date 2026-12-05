package com.projet.gestion_panneau.util;

import lombok.Data;

import java.time.LocalDate;

@Data
public class RecherchePanneauRequest {
    private String ville;
    private LocalDate dateDebut;
    private LocalDate dateFin;
}
