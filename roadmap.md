# KMS Roadmap

## Current milestone
- [ ] better DI (make it so that I can perform tests on tempDirs):
    - [x] make AppConfig independent of Env with an option of AppConfig.fromEnv(Env) but normally AppConfigBuilder
    - [x] make KekFileStore independent of AppConfig
    - [ ] make all tests independent of the current directory state, make temporary directories and fill them with data
        - [x] KekStorageTests
        - [ ] KekManagerTests
        - [ ] KeyServiceTests

## Planned
- [ ] manifest format versions for backwards compatibility
- [ ] make kekStorage.saveKey() atomic
- [ ] make kekStorage validate the directory before getAll in the constructor
- [ ] backup support
- [ ] restore from backup support
- [ ] better startup validation
- [ ] error.lock
- [ ] instance.lock
- [ ] incident diagnostics directory
- [ ] gRPC authorization and stuff like that

## Latest Completed
- [x] gRPC API
- [x] TLS
- [x] mTLS
- [x] add KEK manifest to detect missing KEKs
- [x] integrate manifest with the rest of the system
- [x] perform e2e tests on it