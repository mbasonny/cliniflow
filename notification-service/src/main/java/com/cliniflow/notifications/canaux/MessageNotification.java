package com.cliniflow.notifications.canaux;

/** Message prêt à partir sur un canal. */
public record MessageNotification(String destinataire, String sujet, String corps, String referenceInterne) {
}
