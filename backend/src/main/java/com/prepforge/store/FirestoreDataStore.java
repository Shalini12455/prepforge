package com.prepforge.store;

import com.google.api.core.ApiFuture;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/** Cloud Firestore implementation using the Firebase Admin SDK (server side only). */
@Repository
@ConditionalOnProperty(name = "app.store", havingValue = "firestore")
public class FirestoreDataStore implements DataStore {
    private final Firestore db;

    public FirestoreDataStore(@Value("${app.firebase.service-account}") String base64Key) throws IOException {
        GoogleCredentials credentials = base64Key.isBlank()
                // Falls back to the GOOGLE_APPLICATION_CREDENTIALS file path.
                ? GoogleCredentials.getApplicationDefault()
                : GoogleCredentials.fromStream(new ByteArrayInputStream(Base64.getMimeDecoder().decode(base64Key.trim())));
        FirebaseApp app = FirebaseApp.getApps().isEmpty()
                ? FirebaseApp.initializeApp(FirebaseOptions.builder().setCredentials(credentials).build())
                : FirebaseApp.getInstance();
        this.db = FirestoreClient.getFirestore(app);
    }

    @Override
    public Optional<Map<String, Object>> get(String collection, String id) {
        var snapshot = await(db.collection(collection).document(id).get());
        return snapshot.exists() ? Optional.ofNullable(snapshot.getData()) : Optional.empty();
    }

    @Override
    public boolean create(String collection, String id, Map<String, Object> data) {
        try {
            await(db.collection(collection).document(id).create(data));
            return true;
        } catch (IllegalStateException e) {
            for (Throwable t = e; t != null; t = t.getCause()) {
                if (String.valueOf(t.getMessage()).contains("ALREADY_EXISTS")) {
                    return false;
                }
            }
            throw e;
        }
    }

    @Override
    public void put(String collection, String id, Map<String, Object> data) {
        await(db.collection(collection).document(id).set(data));
    }

    @Override
    public List<Map<String, Object>> findBy(String collection, String field, Object value) {
        List<Map<String, Object>> found = new ArrayList<>();
        for (QueryDocumentSnapshot doc : await(db.collection(collection).whereEqualTo(field, value).get()).getDocuments()) {
            found.add(doc.getData());
        }
        return found;
    }

    private static <T> T await(ApiFuture<T> future) {
        try {
            return future.get(15, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Database call interrupted", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Database call failed: " + e.getMessage(), e);
        }
    }
}
