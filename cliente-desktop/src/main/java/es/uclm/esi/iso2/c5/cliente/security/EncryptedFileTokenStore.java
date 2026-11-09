package es.uclm.esi.iso2.c5.cliente.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import es.uclm.esi.iso2.c5.cliente.model.SessionToken;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclEntryPermission;
import java.nio.file.attribute.AclEntryType;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.UserPrincipal;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/**
 * Almacén local de sesión cifrado con AES-256-GCM.
 *
 * El token JWT nunca se escribe en claro. Se cifra junto con el rol, el
 * nombre y las marcas temporales de la sesión. La clave de 256 bits se genera
 * la primera vez y se guarda en un fichero aparte bajo el perfil del usuario,
 * con permisos restringidos al propietario cuando el sistema de ficheros lo
 * permite (POSIX o ACL de Windows).
 *
 * Limitación conocida: sin un almacén de credenciales del sistema operativo
 * (DPAPI en Windows, Keychain en macOS, libsecret en Linux), una aplicación de
 * escritorio sin contraseña maestra no puede proteger la clave frente a código
 * malicioso que se ejecute con la misma cuenta de usuario. Para producción se
 * recomienda sustituir esta implementación por el almacén nativo del SO. La
 * decisión queda documentada en el README del módulo.
 */
public class EncryptedFileTokenStore implements TokenStore {

    private static final String KEY_FILE = "session.key";
    private static final String TOKEN_FILE = "session.dat";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int KEY_BYTES = 32;
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final Path directory;
    private final ObjectMapper objectMapper;

    public EncryptedFileTokenStore(Path directory, ObjectMapper objectMapper) {
        this.directory = Objects.requireNonNull(directory, "directory").toAbsolutePath().normalize();
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper");
    }

    /**
     * Crea el almacén en la ubicación de datos de usuario del sistema operativo.
     */
    public static EncryptedFileTokenStore createDefault() {
        return new EncryptedFileTokenStore(defaultDirectory(), new ObjectMapper());
    }

    private static Path defaultDirectory() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String localAppData = System.getenv("LOCALAPPDATA");
        String xdgDataHome = System.getenv("XDG_DATA_HOME");
        Path directory;

        if (os.contains("win") && localAppData != null && !localAppData.isBlank()) {
            directory = Path.of(localAppData, "Radiodiagnostico");
        } else if (os.contains("mac")) {
            directory = Path.of(System.getProperty("user.home"),
                    "Library", "Application Support", "Radiodiagnostico");
        } else if (!os.contains("win") && xdgDataHome != null && !xdgDataHome.isBlank()) {
            directory = Path.of(xdgDataHome, "radiodiagnostico");
        } else {
            directory = Path.of(System.getProperty("user.home"),
                    ".local", "share", "radiodiagnostico");
        }

        return directory;
    }

    @Override
    public Optional<SessionToken> load() {
        Path tokenPath = directory.resolve(TOKEN_FILE);
        Path keyPath = directory.resolve(KEY_FILE);
        Optional<SessionToken> result = Optional.empty();

        if (Files.isRegularFile(tokenPath) && Files.isRegularFile(keyPath)) {
            result = decryptSession(tokenPath, keyPath);
        }

        return result;
    }

    private Optional<SessionToken> decryptSession(Path tokenPath, Path keyPath) {
        Optional<SessionToken> result = Optional.empty();

        try {
            byte[] key = Files.readAllBytes(keyPath);
            byte[] payload = Files.readAllBytes(tokenPath);

            if (key.length == KEY_BYTES && payload.length > IV_BYTES) {
                SessionToken session = decryptPayload(key, payload);
                if (session != null
                        && session.token() != null
                        && !session.token().isBlank()
                        && !session.isExpired()) {
                    result = Optional.of(session);
                } else {
                    clear();
                }
            } else {
                clear();
            }
        } catch (GeneralSecurityException | IOException | RuntimeException ex) {
            // Almacén corrupto, clave cambiada o manipulación: se descarta.
            clear();
            result = Optional.empty();
        }

        return result;
    }

    private SessionToken decryptPayload(byte[] key, byte[] payload)
            throws GeneralSecurityException, IOException {
        byte[] iv = Arrays.copyOfRange(payload, 0, IV_BYTES);
        byte[] ciphertext = Arrays.copyOfRange(payload, IV_BYTES, payload.length);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE,
                new SecretKeySpec(key, "AES"),
                new GCMParameterSpec(TAG_BITS, iv));
        byte[] plaintext = cipher.doFinal(ciphertext);

        return objectMapper.readValue(plaintext, SessionToken.class);
    }

    @Override
    public void save(SessionToken session) {
        Objects.requireNonNull(session, "session");
        try {
            Files.createDirectories(directory);
            byte[] key = loadOrCreateKey();
            byte[] plaintext = objectMapper.writeValueAsBytes(session);
            byte[] iv = new byte[IV_BYTES];
            RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE,
                    new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(TAG_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext);

            byte[] payload = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(ciphertext, 0, payload, iv.length, ciphertext.length);

            atomicWrite(directory.resolve(TOKEN_FILE), payload);
        } catch (GeneralSecurityException | IOException ex) {
            throw new TokenPersistenceException(
                    "No se pudo almacenar la sesión de forma segura", ex);
        }
    }

    @Override
    public void clear() {
        try {
            Files.deleteIfExists(directory.resolve(TOKEN_FILE));
        } catch (IOException ignored) {
            // El cierre de sesión no debe fallar si el fichero ya no existe o
            // está bloqueado por el sistema de ficheros.
        }
    }

    private byte[] loadOrCreateKey() throws IOException {
        Path keyPath = directory.resolve(KEY_FILE);
        byte[] key = null;

        if (Files.isRegularFile(keyPath)) {
            byte[] existing = Files.readAllBytes(keyPath);
            if (existing.length == KEY_BYTES) {
                key = existing;
            }
        }

        if (key == null) {
            key = generateAndStoreKey(keyPath);
        }

        return key;
    }

    private byte[] generateAndStoreKey(Path keyPath) throws IOException {
        byte[] key = new byte[KEY_BYTES];
        RANDOM.nextBytes(key);
        atomicWrite(keyPath, key);
        return key;
    }

    private void atomicWrite(Path target, byte[] data) throws IOException {
        Path parent = target.getParent();
        Path temporary = Files.createTempFile(parent, target.getFileName().toString(), ".tmp");
        try {
            Files.write(temporary, data,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
            restrictToOwner(temporary);
            try {
                Files.move(temporary, target,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            restrictToOwner(target);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    /**
     * Restringe el acceso al fichero al propietario actual. Es una medida de
     * defensa en profundidad; en Windows se aplica mediante ACL y en sistemas
     * POSIX mediante permisos {@code rw-------}.
     */
    private static void restrictToOwner(Path path) {
        try {
            if (Files.getFileStore(path).supportsFileAttributeView("posix")) {
                Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
            } else {
                applyOwnerAcl(path);
            }
        } catch (IOException | RuntimeException ignored) {
            // Mejor esfuerzo: el fichero sigue dentro del perfil del usuario.
        }
    }

    private static void applyOwnerAcl(Path path) throws IOException {
        AclFileAttributeView aclView = Files.getFileAttributeView(path, AclFileAttributeView.class);
        if (aclView != null) {
            UserPrincipal owner = aclView.getOwner();
            AclEntry ownerEntry = AclEntry.newBuilder()
                    .setType(AclEntryType.ALLOW)
                    .setPrincipal(owner)
                    .setPermissions(EnumSet.allOf(AclEntryPermission.class))
                    .build();
            aclView.setAcl(List.of(ownerEntry));
        }
    }

    /**
     * Expone la ruta del directorio de almacenamiento para diagnóstico y pruebas.
     */
    public Path getDirectory() {
        return directory;
    }

    /**
     * Nombre del fichero que contiene el token cifrado.
     */
    public static String tokenFileName() {
        return TOKEN_FILE;
    }

    /**
     * Nombre del fichero que contiene la clave AES.
     */
    public static String keyFileName() {
        return KEY_FILE;
    }

    /**
     * Utilidad para leer un fichero como texto ISO-8859-1 en pruebas de no
     * exposición de secretos.
     */
    static String readAsLatin1(Path path) throws IOException {
        return new String(Files.readAllBytes(path), StandardCharsets.ISO_8859_1);
    }
}
