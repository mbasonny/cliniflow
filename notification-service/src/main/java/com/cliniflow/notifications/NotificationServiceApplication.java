package com.cliniflow.notifications;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Service de notifications CliniFlow : il écoute rendezvous.confirmes, compose l'avis dans la langue du patient,
 * l'envoie par courriel et SMS (adaptateurs bac à sable) et publie un compte rendu sur notifications.envoyees.
 */
@SpringBootApplication
public class NotificationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(NotificationServiceApplication.class, args);
    }
}
