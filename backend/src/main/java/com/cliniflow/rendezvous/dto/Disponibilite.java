package com.cliniflow.rendezvous.dto;

import java.time.LocalDateTime;

/** Plage libre proposée au patient dans le portail. */
public record Disponibilite(String professionnel, LocalDateTime debut, LocalDateTime fin) {
}
