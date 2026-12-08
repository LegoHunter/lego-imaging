package io.legohunter.imaging.metadata;

import io.legohunter.imaging.metadata.model.ConditionEnum;
import io.legohunter.imaging.metadata.model.ImageMetadata;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MetadataFingerprintServiceTest {
    private final MetadataFingerprintService service = new MetadataFingerprintService();

    @Test
    void calculateHash_isStableForEquivalentNormalizedMetadata() {
        String first = service.calculateHash(metadata(" ABC123 ", " 4558-1 ", "Front view"));
        String second = service.calculateHash(metadata("abc123", "4558-1", "Front view"));

        assertThat(first)
                .hasSize(64)
                .isEqualTo(second);
    }

    @Test
    void calculateHash_changesWhenSupportedMetadataChanges() {
        String first = service.calculateHash(metadata("abc123", "4558-1", "Front view"));
        String second = service.calculateHash(metadata("abc123", "4558-1", "Rear view"));

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void calculateHash_ofAPhotoWithoutAWoodenToyKeyIsWhatItWasBeforeTheKeywordExisted() {
        // The value computed by the release before the lwt keyword; every stored photo carries a hash like it.
        assertThat(service.calculateHash(metadata("abc123", "4558-1", "Front view")))
                .isEqualTo("75283f6e9ea5c06cb695c34fb559f4c0457a08ff8f19aeb67b046a8bd4f8f7c5");
    }

    @Test
    void calculateHash_changesWithTheWoodenToyKey() {
        ImageMetadata bricklinkOnly = new ImageMetadata("abc123", "330", null, null, null, null, null, null, null, null, null);
        ImageMetadata ferry = new ImageMetadata("abc123", "330", null, null, null, null, null, null, null, null, "330-ferry-1957");
        ImageMetadata train = new ImageMetadata("abc123", "330", null, null, null, null, null, null, null, null, "330-train-1943");

        assertThat(service.calculateHash(ferry))
                .isNotEqualTo(service.calculateHash(bricklinkOnly))
                .isNotEqualTo(service.calculateHash(train));
    }

    @Test
    void calculateHash_changesWithTheItemTypeAndIsUnchangedWithoutIt() {
        ImageMetadata untyped = new ImageMetadata("abc123", "918-1", null, null, null, null, null, null, null, null, null);
        ImageMetadata set = new ImageMetadata("abc123", "918-1", null, null, null, null, null, null, null, null, null, "S");
        ImageMetadata gear = new ImageMetadata("abc123", "918-1", null, null, null, null, null, null, null, null, null, "G");
        ImageMetadata noType = new ImageMetadata("abc123", "918-1", null, null, null, null, null, null, null, null, null, null);

        assertThat(service.calculateHash(set))
                .isNotEqualTo(service.calculateHash(untyped))
                .isNotEqualTo(service.calculateHash(gear));
        assertThat(service.calculateHash(noType)).isEqualTo(service.calculateHash(untyped));
    }

    @Test
    void calculateHash_requiresMetadata() {
        assertThatThrownBy(() -> service.calculateHash(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("metadata is required");
    }

    private ImageMetadata metadata(String uuid, String externalItemNumber, String caption) {
        return new ImageMetadata(
                uuid,
                externalItemNumber,
                true,
                false,
                true,
                ConditionEnum.M,
                ConditionEnum.E,
                ConditionEnum.G,
                caption
        );
    }
}
