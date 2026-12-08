package io.legohunter.imaging.metadata.model;

import java.util.Optional;

/**
 * What a photo's keywords and caption say.
 *
 * <p>A photo names the catalog entry of its item with one or both of two keywords: {@code bl} names a
 * BrickLink item ({@link #externalItemNumber}), and {@code lwt} names an entry of the LEGO wooden toys
 * catalog by its key ({@link #woodenToyKey}).
 *
 * <p>BrickLink numbers each item type on its own, so one number can name a set and a gear item. The optional
 * {@code type} keyword ({@link #externalItemTypeCode}) says which item type the {@code bl} number belongs to.
 */
public record ImageMetadata(
        String uuid,
        /** The value of the {@code bl} keyword: a BrickLink item number. Null when the photo has none. */
        String externalItemNumber,

        Boolean primary,
        Boolean sealed,
        Boolean builtOnce,

        ConditionEnum boxCondition,
        ConditionEnum instructionsCondition,
        ConditionEnum itemCondition,

        String caption,

        /** Every keyword as read from the photo, in order, joined with "; ". Null when the photo has none. */
        String keywords,

        /** The value of the {@code lwt} keyword: the key of a wooden toys catalog entry. Null when the photo has none. */
        String woodenToyKey,

        /**
         * The value of the {@code type} keyword in upper case: the BrickLink item type of the {@code bl} number
         * ({@code S} set, {@code G} gear, {@code B} book). Null when the photo has none.
         */
        String externalItemTypeCode
) {

    /** Without the item type. */
    public ImageMetadata(
            String uuid,
            String externalItemNumber,
            Boolean primary,
            Boolean sealed,
            Boolean builtOnce,
            ConditionEnum boxCondition,
            ConditionEnum instructionsCondition,
            ConditionEnum itemCondition,
            String caption,
            String keywords,
            String woodenToyKey
    ) {
        this(uuid, externalItemNumber, primary, sealed, builtOnce, boxCondition, instructionsCondition, itemCondition,
                caption, keywords, woodenToyKey, null);
    }

    /** Without the wooden toy key. */
    public ImageMetadata(
            String uuid,
            String externalItemNumber,
            Boolean primary,
            Boolean sealed,
            Boolean builtOnce,
            ConditionEnum boxCondition,
            ConditionEnum instructionsCondition,
            ConditionEnum itemCondition,
            String caption,
            String keywords
    ) {
        this(uuid, externalItemNumber, primary, sealed, builtOnce, boxCondition, instructionsCondition, itemCondition,
                caption, keywords, null, null);
    }

    /** Without the raw keyword list. */
    public ImageMetadata(
            String uuid,
            String externalItemNumber,
            Boolean primary,
            Boolean sealed,
            Boolean builtOnce,
            ConditionEnum boxCondition,
            ConditionEnum instructionsCondition,
            ConditionEnum itemCondition,
            String caption
    ) {
        this(uuid, externalItemNumber, primary, sealed, builtOnce, boxCondition, instructionsCondition, itemCondition,
                caption, null, null, null);
    }

    public boolean hasUuid() {
        return hasText(uuid);
    }

    public boolean hasExternalItemNumber() {
        return hasText(externalItemNumber);
    }

    public boolean hasWoodenToyKey() {
        return hasText(woodenToyKey);
    }

    public boolean hasExternalItemTypeCode() {
        return hasText(externalItemTypeCode);
    }

    /** The uuid, and a catalog entry named by {@code bl}, by {@code lwt}, or by both. */
    public boolean hasRequiredIdentifiers() {
        return hasUuid() && (hasExternalItemNumber() || hasWoodenToyKey());
    }

    public boolean hasPrimary() {
        return primary != null;
    }

    public boolean hasSealed() {
        return sealed != null;
    }

    public boolean hasBuiltOnce() {
        return builtOnce != null;
    }

    public boolean isPrimary() {
        return Boolean.TRUE.equals(primary);
    }

    public boolean isSealed() {
        return Boolean.TRUE.equals(sealed);
    }

    public boolean isBuiltOnce() {
        return Boolean.TRUE.equals(builtOnce);
    }

    public Optional<Boolean> primaryOptional() {
        return Optional.ofNullable(primary);
    }

    public Optional<Boolean> sealedOptional() {
        return Optional.ofNullable(sealed);
    }

    public Optional<Boolean> builtOnceOptional() {
        return Optional.ofNullable(builtOnce);
    }

    public boolean hasBoxCondition() {
        return boxCondition != null;
    }

    public boolean hasInstructionsCondition() {
        return instructionsCondition != null;
    }

    public boolean hasItemCondition() {
        return itemCondition != null;
    }

    public boolean hasAnyCondition() {
        return hasBoxCondition()
                || hasInstructionsCondition()
                || hasItemCondition();
    }

    public Optional<ConditionEnum> boxConditionOptional() {
        return Optional.ofNullable(boxCondition);
    }

    public Optional<ConditionEnum> instructionsConditionOptional() {
        return Optional.ofNullable(instructionsCondition);
    }

    public Optional<ConditionEnum> itemConditionOptional() {
        return Optional.ofNullable(itemCondition);
    }

    public boolean hasCaption() {
        return hasText(caption);
    }

    public Optional<String> captionOptional() {
        return Optional.ofNullable(trimToNull(caption));
    }

    public boolean hasInventoryUpdates() {
        return hasSealed()
                || hasBuiltOnce()
                || hasAnyCondition();
    }

    public boolean hasPhotoUpdates() {
        return hasPrimary()
                || hasCaption();
    }

    public boolean isCompleteForIngestion() {
        return hasRequiredIdentifiers();
    }

    public String requireUuid() {
        if (!hasUuid()) {
            throw new IllegalStateException("Image metadata is missing required uuid");
        }

        return uuid.trim();
    }

    public String requireExternalItemNumber() {
        if (!hasExternalItemNumber()) {
            throw new IllegalStateException("Image metadata is missing required external item number");
        }

        return externalItemNumber.trim();
    }

    public Optional<String> externalItemNumberOptional() {
        return Optional.ofNullable(trimToNull(externalItemNumber));
    }

    public Optional<String> woodenToyKeyOptional() {
        return Optional.ofNullable(trimToNull(woodenToyKey));
    }

    public Optional<String> externalItemTypeCodeOptional() {
        return Optional.ofNullable(trimToNull(externalItemTypeCode));
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String trimToNull(String value) {
        if (!hasText(value)) {
            return null;
        }

        return value.trim();
    }
}
