package utp.transformerds.data;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class Archivos {
    private Archivos() {}

    @FunctionalInterface
    public interface Escritor {
        void escribir(OutputStream destino) throws IOException;
    }

    public static void guardar(Path destino, Escritor escritor) throws IOException {
        Path finalPath = destino.toAbsolutePath();
        Files.createDirectories(finalPath.getParent());
        Path temporal = Files.createTempFile(finalPath.getParent(), "transformer-", ".tmp");
        try {
            try (OutputStream flujo = Files.newOutputStream(temporal)) {
                escritor.escribir(flujo);
            }
            try {
                Files.move(temporal, finalPath, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporal, finalPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    public static String sha256(Path ruta) throws IOException {
        MessageDigest digest = digestSha256();
        try (InputStream entrada = new DigestInputStream(Files.newInputStream(ruta), digest)) {
            entrada.transferTo(OutputStream.nullOutputStream());
        }
        return hexadecimal(digest);
    }

    public static MessageDigest digestSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public static String hexadecimal(MessageDigest digest) {
        return HexFormat.of().formatHex(digest.digest());
    }
}
