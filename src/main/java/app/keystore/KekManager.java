package app.keystore;

import app.config.Env;
import app.key.Envelope;
import app.key.EnvelopeGenerator;
import app.key.Kek;
import app.keystore.dto.KekIntegrityReport;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.*;

public class KekManager {
    private final KekStorage kekStorage;
    private final Manifest manifest;

    private final Map<Integer, Kek> kekMap;

    private Integer latestVersion = -1;

    public KekManager(KekStorage kekStorage, Manifest manifest) throws IOException, GeneralSecurityException {
        this.kekStorage = kekStorage;
        this.manifest = manifest;

        compareManifestToStorage();

        this.kekMap = new HashMap<>(kekStorage.getAll());

        if (kekMap.isEmpty()) createNewKek();

        for (Integer ver : kekMap.keySet()) {
            if (ver>latestVersion) latestVersion = ver;
        }
    }

    private void compareManifestToStorage() throws IOException {
        List<Integer> manifestList = manifest.getRegisteredVersions();

        Map<Integer, Kek> kekMap = kekStorage.getAll();

        if (!manifestList.containsAll(kekMap.keySet()) || !kekMap.keySet().containsAll(manifestList)) {
            throw new IllegalStateException("Manifest does not match the current KEK list.");
        }
    }

    public @Nullable Kek get(Integer version) {
        return kekMap.get(version);
    }

    public Kek getNewest() {
        return kekMap.get(latestVersion);
    }

    public boolean isNewest(int version) {
        return version == latestVersion;
    }

    public synchronized Kek createNewKek() throws IOException, GeneralSecurityException {
        Kek newKek = new Kek(latestVersion + 1);

        manifest.addVersion(newKek.getVersion(), EnvelopeGenerator.generate(newKek));
        kekStorage.saveKey(newKek);

        latestVersion++;
        kekMap.put(latestVersion, newKek);

        return newKek;
    }

    public boolean saveAll() {
        boolean success = true;

        for (Kek kek : kekMap.values()) {
            KekIntegrityReport report = kekStorage.checkKeyIntegrity(kek);

            if (report.getStatus() == KekIntegrityReport.Status.SUCCESS) continue;

            try {
                kekStorage.saveKey(kek);
            } catch (IOException ex) {
                success = false;
                continue;
            }
        }

        return success;
    }

    public List<KekIntegrityReport> getIntegrityReport() {
        List<KekIntegrityReport> reportList = new ArrayList<>();

        for (Kek kek : kekMap.values()) {
            KekIntegrityReport report = kekStorage.checkKeyIntegrity(kek);

            reportList.add(report);
        }

        return reportList;
    }
}