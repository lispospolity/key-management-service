package app.api;

import app.config.AppConfig;
import app.key.KeyService;

public class KmsController {

    private final KeyService keyService;

    //appConfig for future use (might get deleted)
    public KmsController(KeyService keyService, AppConfig appConfig) {
        this.keyService = keyService;
    }
}
