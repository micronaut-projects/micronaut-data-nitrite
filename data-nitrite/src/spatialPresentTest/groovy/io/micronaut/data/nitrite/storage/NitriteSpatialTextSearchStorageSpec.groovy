package io.micronaut.data.nitrite.storage

class NitriteSpatialTextSearchStorageSpec extends NitriteTextSearchStorageSpec {

    @Override
    protected List<String> storageModes() {
        super.storageModes() + ["ROCKSDB"]
    }

    @Override
    protected boolean spatialPresent() {
        true
    }
}
