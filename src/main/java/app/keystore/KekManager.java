package app.keystore;

import app.key.Kek;
import app.keystore.dto.KekIntegrityReport;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KekManager {
    private final FileKekStorage kekStorage;

    private final Map<Integer, Kek> kekMap;

    private Integer latestVersion = -1;

    public KekManager(FileKekStorage kekStorage) throws IOException {
        this.kekStorage = kekStorage;

        this.kekMap = new HashMap<>(kekStorage.getAll());

        if (kekMap.isEmpty()) createNewKek();

        for (Integer ver : kekMap.keySet()) {
            if (ver>latestVersion) latestVersion = ver;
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

    public synchronized Kek createNewKek() throws IOException {
        Kek newKek = new Kek(latestVersion + 1);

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