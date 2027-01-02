# KMS Roadmap

## Current milestone
- [ ] manifest format versions for backwards compatibility
- [ ] manifest DEK for every KEK version to check if the KEK was not tampered with

- [ ] KmsIntegrityValidator or sth like that

- [ ] backup and restore support
    - [x] from local
        - [x] save
        - [x] pull
    - [ ] from smb
        - [ ] save
        - [ ] pull
    - [ ] from SFTP
        - [ ] save
        - [ ] pull

## Planned
- [ ] improve Debug class
- [ ] add explicit error messages in appConfig when performing Objects.requireNonNull()
- [ ] incident diagnostics directory 
- [ ] add a configurable choice to use atomic or not due to some file systems not supporting it
    - [ ] Manifest
    - [ ] KekStorage
- [ ] add more tests to backups storages to also check for failures
- [ ] return Envelope objects from KeyService instead of Base64 strings
    - [ ] move serialization responsibility to the transport layer
    - [ ] update KeyServiceTests
- [ ] gRPC authorization and stuff like that
- [ ] error.lock
- [ ] instance.lock

## Latest Completed
- [x] gRPC API
- [x] TLS
- [x] mTLS
- [x] add KEK manifest to detect missing KEKs
- [x] integrate manifest with the rest of the system
- [x] perform e2e tests on it
- [x] KekStorage improvements:
    - [x] make kekStorage.saveKey() atomic
    - [x] make kekStorage validate the directory before getAll in the constructor
    - [x] rename KekFileStorage to KekStorage
- [x] better DI (make it so that I can perform tests on tempDirs):
    - [x] make AppConfig independent of Env with an option of AppConfig.fromEnv(Env) but normally AppConfigBuilder
    - [x] make KekFileStore independent of AppConfig
    - [x] make all tests independent of the current directory state, make temporary directories and fill them with data
        - [x] KekStorageTests
        - [x] KekManagerTests
        - [x] KeyServiceTests