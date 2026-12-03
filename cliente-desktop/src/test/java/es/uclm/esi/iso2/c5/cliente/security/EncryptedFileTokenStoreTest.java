package es.uclm.esi.iso2.c5.cliente.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EncryptedFileTokenStoreTest {

    private static final String RAW_TOKEN =
            "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJkb2N0b3IuZ2FyY2lhIn0.firma-secreta";

    @TempDir
    Path directory;

    @Test
    void returnsEmptyWhenNothingHasBeenStored() {
        EncryptedFileTokenStore store = store();

        assertTrue(store.load().isEmpty());
    }

    @Test
    void savesAndLoadsSessionRoundTrip() {
        EncryptedFileTokenStore store = store();
        SessionToken session = session(Instant.now().plusSeconds(3600));

        store.save(session);

        Optional<SessionToken> loaded = store.load();
        assertTrue(loaded.isPresent());
        assertEquals(session, loaded.get());
        assertEquals(RAW_TOKEN, loaded.get().token());
    }

    @Test
    void createsKeyAndEncryptedPayloadFiles() throws IOException {
        EncryptedFileTokenStore store = store();

        store.save(session(Instant.now().plusSeconds(3600)));

        Path keyFile = directory.resolve(EncryptedFileTokenStore.keyFileName());
        Path tokenFile = directory.resolve(EncryptedFileTokenStore.tokenFileName());
        assertTrue(Files.isRegularFile(keyFile));
        assertTrue(Files.isRegularFile(tokenFile));
        assertEquals(32, Files.readAllBytes(keyFile).length);
        assertTrue(Files.size(tokenFile) > 12);
    }

    @Test
    void neverWritesTokenInClearText() throws IOException {
        EncryptedFileTokenStore store = store();
        store.save(session(Instant.now().plusSeconds(3600)));

        Path tokenFile = directory.resolve(EncryptedFileTokenStore.tokenFileName());
        String storedBytes = EncryptedFileTokenStore.readAsLatin1(tokenFile);

        assertFalse(storedBytes.contains(RAW_TOKEN));
        assertFalse(storedBytes.contains("doctor.garcia"));
        assertFalse(storedBytes.contains("DOCTOR"));
    }

    @Test
    void persistsAcrossStoreInstances() {
        store().save(session(Instant.now().plusSeconds(3600)));

        Optional<SessionToken> loaded = store().load();

        assertTrue(loaded.isPresent());
        assertEquals(RAW_TOKEN, loaded.get().token());
    }

    @Test
    void clearDeletesStoredSessionButKeepsKey() {
        EncryptedFileTokenStore store = store();
        store.save(session(Instant.now().plusSeconds(3600)));

        store.clear();

        assertTrue(store.load().isEmpty());
        assertFalse(Files.exists(directory.resolve(EncryptedFileTokenStore.tokenFileName())));
        assertTrue(Files.exists(directory.resolve(EncryptedFileTokenStore.keyFileName())));
    }

    @Test
    void discardsTamperedPayload() throws IOException {
        EncryptedFileTokenStore store = store();
        store.save(session(Instant.now().plusSeconds(3600)));

        Path tokenFile = directory.resolve(EncryptedFileTokenStore.tokenFileName());
        byte[] payload = Files.readAllBytes(tokenFile);
        payload[payload.length - 1] ^= 0x01;
        Files.write(tokenFile, payload);

        assertTrue(store.load().isEmpty());
        assertFalse(Files.exists(tokenFile));
    }

    @Test
    void discardsSessionWhenKeyIsCorrupted() throws IOException {
        EncryptedFileTokenStore store = store();
        store.save(session(Instant.now().plusSeconds(3600)));

        Path keyFile = directory.resolve(EncryptedFileTokenStore.keyFileName());
        Files.write(keyFile, new byte[]{1, 2, 3, 4});

        assertTrue(store.load().isEmpty());
        assertFalse(Files.exists(directory.resolve(EncryptedFileTokenStore.tokenFileName())));
    }

    @Test
    void discardsExpiredStoredSession() {
        EncryptedFileTokenStore store = store();
        store.save(session(Instant.now().minusSeconds(60)));

        assertTrue(store.load().isEmpty());
        assertFalse(Files.exists(directory.resolve(EncryptedFileTokenStore.tokenFileName())));
    }

    @Test
    void wrapsWriteFailuresInTokenPersistenceException() throws IOException {
        Path notADirectory = Files.createFile(directory.resolve("archivo"));
        EncryptedFileTokenStore store = new EncryptedFileTokenStore(notADirectory, new ObjectMapper());

        TokenPersistenceException ex = assertThrows(TokenPersistenceException.class,
                () -> store.save(session(Instant.now().plusSeconds(3600))));

        assertTrue(ex.getMessage().contains("segura"));
    }

    @Test
    void exposesAbsoluteStorageDirectory() {
        assertEquals(directory.toAbsolutePath().normalize(), store().getDirectory());
    }

    private EncryptedFileTokenStore store() {
        return new EncryptedFileTokenStore(directory, new ObjectMapper());
    }

    private static SessionToken session(Instant expiresAt) {
        return new SessionToken(
                RAW_TOKEN,
                "DOCTOR",
                "doctor.garcia",
                Instant.now().getEpochSecond(),
                expiresAt.getEpochSecond());
    }
}
