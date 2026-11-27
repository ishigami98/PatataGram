package org.telegram.messenger.patatagram.network;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.patatagram.PatataConfig;
import org.telegram.tgnet.ConnectionsManager;

/**
 * Optimizador de transferencias de red (descargas y subidas) de PatataGram.
 *
 * Resuelve los cuellos de botella del cliente Android de Telegram manteniendo
 * compatibilidad total con las reglas del protocolo MTProto:
 *
 * 1. Tamaño adaptativo de fragmentos de descarga (upload.getFile):
 *    - En Telegram original, los archivos < 10 MB usan fragmentos de 32 KB y los >= 10 MB
 *      usan 128 KB (salvo preload). Un archivo de 8 MB requiere 256 peticiones RPC de 32 KB.
 *    - Con PatataTransferOptimizer:
 *      • Archivos < 128 KB (miniaturas/stickers): 32 KB
 *      • Archivos de 128 KB a 1 MB (fotos/notas de voz): 128 KB (4x menos RTTs)
 *      • Archivos >= 1 MB en redes normales/rápidas (no CDN): 512 KB (hasta 16x menos RTTs que 32 KB
 *        y 4x menos que 128 KB; 1048576 % 524288 == 0 cumple estrictamente MTProto).
 *
 * 2. Pool de conexiones de descarga y ventana en vuelo (BDP):
 *    - En Telegram original, los usuarios no-Premium o las descargas de vídeo/audio
 *      (supportsPreloading / isAudioDocument) quedan limitadas a 2 conexiones TCP y 4 peticiones.
 *    - Con PatataTransferOptimizer en redes normales/rápidas:
 *      • Se habilitan 4 conexiones paralelas de descarga (potencia de 2 requerida por el máscara bit)
 *        u 8 cuando el presupuesto lo permite.
 *      • Se amplía el presupuesto en vuelo (byteBudget) de 2 MB a 8 MB (16 MB en Premium) y la
 *        ventana de solicitudes concurrentes por archivo de 4 a 8–12 fragmentos.
 *
 * 3. Tamaño adaptativo de fragmentos de subida (upload.saveFilePart / upload.saveBigFilePart):
 *    - En Telegram original, minUploadChunkSize = 128 KB hace que cualquier archivo de hasta
 *      500 MB se suba en fragmentos de 128 KB con un límite en vuelo de solo 2 MB.
 *    - Con PatataTransferOptimizer en redes normales/rápidas:
 *      • Archivos < 512 KB: 128 KB
 *      • Archivos de 512 KB a 2 MB: 256 KB
 *      • Archivos >= 2 MB: 512 KB (máximo fragmento permitido por MTProto, divisor exacto de 512 KB).
 *      • Presupuesto en vuelo de subida ampliado de 2 MB a 6 MB (hasta 12 fragmentos concurrentes
 *        repartidos entre las 4 conexiones de subida, muy por debajo de MAX_UPLOAD_REQUESTS = 30).
 */
public final class PatataTransferOptimizer {

    // Tamaños de fragmento válidos en MTProto (potencias de 2 que dividen 1 MB = 1048576 bytes)
    public static final int CHUNK_32KB = 32 * 1024;
    public static final int CHUNK_128KB = 128 * 1024;
    public static final int CHUNK_256KB = 256 * 1024;
    public static final int CHUNK_512KB = 512 * 1024;

    // Umbrales de tamaño de archivo para descarga
    private static final long DOWNLOAD_MEDIUM_THRESHOLD = 128 * 1024L;       // 128 KB
    private static final long DOWNLOAD_LARGE_THRESHOLD = 1024 * 1024L;       // 1 MB

    // Umbrales de tamaño de archivo para subida (en bytes)
    private static final long UPLOAD_MEDIUM_THRESHOLD = 512 * 1024L;         // 512 KB
    private static final long UPLOAD_LARGE_THRESHOLD = 2 * 1024 * 1024L;     // 2 MB

    // Presupuesto de subida en KB para redes normales/rápidas (6 MB = 6144 KB)
    public static final int FAST_MAX_UPLOADING_KBYTES = 1024 * 6;
    public static final int MAX_CONCURRENT_UPLOAD_REQUESTS = 12;

    private PatataTransferOptimizer() {
    }

    public static boolean isActive() {
        return PatataConfig.isTransferOptimizerEnabled() && !ApplicationLoader.isConnectionSlow();
    }

    /**
     * Determina el tamaño óptimo de fragmento de descarga (en bytes) respetando las restricciones de MTProto.
     */
    public static int getOptimalDownloadChunkSize(
            long totalBytesCount,
            boolean forceSmallChunk,
            boolean isCdn,
            int defaultChunkSize
    ) {
        if (forceSmallChunk) {
            return CHUNK_32KB;
        }
        if (!isActive()) {
            return defaultChunkSize;
        }
        // En CDN los hashes SHA-256 se verifican en bloques de 128 KB (cdnChunkCheckSize)
        if (isCdn) {
            return CHUNK_128KB;
        }
        if (totalBytesCount <= 0) {
            return Math.max(defaultChunkSize, CHUNK_128KB);
        }
        if (totalBytesCount < DOWNLOAD_MEDIUM_THRESHOLD) {
            return CHUNK_32KB;
        }
        if (totalBytesCount < DOWNLOAD_LARGE_THRESHOLD) {
            return CHUNK_128KB;
        }
        return CHUNK_512KB;
    }

    /**
     * Determina el número de conexiones TCP de descarga (debe ser potencia de 2: 2, 4 u 8).
     */
    public static int getOptimalDownloadConnectionsCount(boolean premium, long totalBytesCount) {
        if (!isActive()) {
            return premium ? ConnectionsManager.DownloadConnectionsCount : 2;
        }
        if (premium || totalBytesCount >= 4 * 1024 * 1024L) {
            return ConnectionsManager.DownloadConnectionsCount; // 8 conexiones
        }
        return 4; // 4 conexiones paralelas para archivos medianos/pequeños
    }

    /**
     * Determina el presupuesto de bytes en vuelo (byteBudget) para una descarga.
     */
    public static int getOptimalDownloadByteBudget(boolean premium) {
        if (!isActive()) {
            return (premium ? 16 : 2) * 1024 * 1024;
        }
        return (premium ? 16 : 8) * 1024 * 1024;
    }

    /**
     * Determina el número máximo de solicitudes concurrentes para operaciones que no usan byteBudget
     * (como vídeos con supportsPreloading o notas de voz/música).
     */
    public static int getOptimalMaxDownloadRequests(long totalBytesCount, boolean forceSmallChunk, int defaultMaxRequests) {
        if (forceSmallChunk || !isActive()) {
            return defaultMaxRequests;
        }
        if (totalBytesCount >= DOWNLOAD_LARGE_THRESHOLD) {
            return Math.max(defaultMaxRequests, 10);
        }
        if (totalBytesCount >= DOWNLOAD_MEDIUM_THRESHOLD) {
            return Math.max(defaultMaxRequests, 8);
        }
        return Math.max(defaultMaxRequests, 4);
    }

    /**
     * Calcula el tamaño mínimo de fragmento de subida en KB (divisor exacto de 512 KB: 32, 64, 128, 256, 512).
     */
    public static int getOptimalMinUploadChunkSizeKB(long totalFileSize, boolean slowNetwork) {
        if (slowNetwork || !PatataConfig.isTransferOptimizerEnabled()) {
            return slowNetwork ? 32 : 128;
        }
        if (totalFileSize >= UPLOAD_LARGE_THRESHOLD) {
            return 512;
        }
        if (totalFileSize >= UPLOAD_MEDIUM_THRESHOLD) {
            return 256;
        }
        return 128;
    }

    /**
     * Calcula el número máximo de solicitudes de subida en vuelo simultáneas para una operación.
     */
    public static int getOptimalMaxUploadRequestsCount(int uploadChunkSizeKB, boolean slowNetwork, int defaultMaxUploadingKBytes) {
        if (slowNetwork || !PatataConfig.isTransferOptimizerEnabled() || uploadChunkSizeKB <= 0) {
            return Math.max(1, (slowNetwork ? 32 : defaultMaxUploadingKBytes) / Math.max(1, uploadChunkSizeKB));
        }
        int rawCount = FAST_MAX_UPLOADING_KBYTES / uploadChunkSizeKB;
        return Math.max(2, Math.min(MAX_CONCURRENT_UPLOAD_REQUESTS, rawCount));
    }

    /**
     * Número máximo de operaciones activas en la cola de descargas de archivos grandes/pequeños.
     */
    public static int getOptimalQueueMaxActiveOperations(boolean isLargeQueue, int serverConfiguredMax) {
        if (!isActive()) {
            return serverConfiguredMax;
        }
        if (isLargeQueue) {
            return Math.max(serverConfiguredMax, 4);
        } else {
            return Math.max(serverConfiguredMax, 8);
        }
    }

    /**
     * Número máximo de archivos que pueden subirse en paralelo en FileLoader.
     */
    public static int getMaxConcurrentFileUploads(boolean smallFile) {
        if (!isActive()) {
            return 1;
        }
        return smallFile ? 2 : 1;
    }
}
