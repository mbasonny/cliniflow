package com.cliniflow.rapports.stockage;

import java.util.Optional;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/**
 * Adaptateur S3 (AWS SDK v2). Le client HTTP UrlConnection démarre plus vite qu'Apache ou Netty :
 * c'est le choix recommandé pour réduire le démarrage à froid d'une Lambda Java.
 * La région et les identifiants viennent de l'environnement d'exécution Lambda (rôle IAM).
 */
public class StockageS3 implements StockageObjets {

    private final S3Client s3;

    public StockageS3() {
        this(S3Client.builder().httpClient(UrlConnectionHttpClient.create()).build());
    }

    public StockageS3(S3Client s3) {
        this.s3 = s3;
    }

    @Override
    public Optional<byte[]> lire(String bucket, String cle) {
        try {
            return Optional.of(s3.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(cle).build())
                    .asByteArray());
        } catch (NoSuchKeyException | NoSuchBucketException e) {
            return Optional.empty();
        }
    }

    @Override
    public void ecrire(String bucket, String cle, byte[] contenu, String typeContenu) {
        s3.putObject(PutObjectRequest.builder().bucket(bucket).key(cle).contentType(typeContenu).build(),
                RequestBody.fromBytes(contenu));
    }
}
