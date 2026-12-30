package io.micronaut.data.nitrite.storage

class NitriteRocksDbTextSearchStorageSpec extends NitriteTextSearchStorageSpec {

    @Override
    protected List<String> storageModes() {
        ["ROCKSDB"]
    }
}
