package io.legohunter.imaging.metadata.impl;

import com.drew.imaging.ImageMetadataReader;
import com.drew.metadata.Directory;
import com.drew.metadata.Metadata;
import com.drew.metadata.Tag;
import com.drew.metadata.exif.ExifSubIFDDirectory;
import io.legohunter.imaging.metadata.model.ConditionEnum;
import io.legohunter.imaging.metadata.model.ImageMetadata;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Hex;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Locale;
import java.util.Set;
import java.util.List;
import java.util.LinkedHashSet;
import java.util.Collection;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class MetadataExtractorService {
    private static final DateTimeFormatter EXIF_DATE_TIME = DateTimeFormatter.ofPattern("yyyy:MM:dd HH:mm:ss");

    public ImageMetadata extractMetadata(byte[] bytes) {
        try (InputStream is = new ByteArrayInputStream(bytes)) {
            Metadata metadata = ImageMetadataReader.readMetadata(is);
            Map<String, String> keywords = new HashMap<>();
            Set<String> rawKeywords = new LinkedHashSet<>();
            String caption = null;

            for (Directory dir : metadata.getDirectories()) {
                for (Tag tag : dir.getTags()) {
                    String tagName = tag.getTagName();

                    if (isKeywordTag(tagName)) {
                        keywords.putAll(parseKeywordString(tag.getDescription()));
                        rawKeywords.addAll(rawKeywords(tag.getDescription()));
                    }

                    if (caption == null && isCaptionTag(tagName)) {
                        String candidate = trimToNull(tag.getDescription());

                        if (isLikelyHumanCaption(candidate)) {
                            caption = candidate;
                        }
                    }
                }
            }

            ImageMetadata imageMetadata = toImageMetadata(keywords, caption, rawKeywords);

            log.debug(
                    "metadata.extracted keywords={} captionPresent={} uuidPresent={} externalItemPresent={}",
                    keywords.size(),
                    imageMetadata.hasCaption(),
                    imageMetadata.hasUuid(),
                    imageMetadata.hasExternalItemNumber()
            );

            return imageMetadata;
        } catch (Exception e) {
            throw new RuntimeException("Image metadata extraction failed", e);
        }
    }

    /**
     * The moment the picture was taken, as the camera wrote it (EXIF DateTimeOriginal): a wall-clock time with no
     * time zone. It survives a re-export of the same picture, which a checksum of the file does not. Empty when
     * the file carries none or cannot be read.
     */
    public Optional<LocalDateTime> extractCaptureTime(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return Optional.empty();
        }
        try (InputStream is = new ByteArrayInputStream(bytes)) {
            Metadata metadata = ImageMetadataReader.readMetadata(is);
            for (ExifSubIFDDirectory directory : metadata.getDirectoriesOfType(ExifSubIFDDirectory.class)) {
                String value = trimToNull(directory.getString(ExifSubIFDDirectory.TAG_DATETIME_ORIGINAL));
                if (value != null) {
                    return Optional.of(LocalDateTime.parse(value, EXIF_DATE_TIME));
                }
            }
            return Optional.empty();
        } catch (Exception e) {
            log.debug("metadata.captureTime.unreadable reason={}", e.getMessage());
            return Optional.empty();
        }
    }

    public String calculateMd5(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(bytes);
            return Hex.encodeHexString(digest);
        } catch (Exception e) {
            throw new RuntimeException("MD5 calculation failed", e);
        }
    }

    private boolean isKeywordTag(String tagName) {
        if (tagName == null) return false;

        String name = tagName.toLowerCase();

        return name.contains("keyword"); // catches IPTC + XMP variants
    }

    private boolean isCaptionTag(String tagName) {
        if (tagName == null) return false;

        String name = tagName.toLowerCase();

        return name.contains("caption")
                || "image description".equals(name)
                || "description".equals(name)
                || name.endsWith(":description");
    }

    ImageMetadata toImageMetadata(Map<String, String> keywords, String caption) {
        return toImageMetadata(keywords, caption, Set.of());
    }

    /** The keywords exactly as tagged (trimmed), without the duplicates IPTC and XMP both report. */
    List<String> rawKeywords(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(";")).map(String::trim).filter(keyword -> !keyword.isEmpty()).toList();
    }

    ImageMetadata toImageMetadata(Map<String, String> keywords, String caption, Collection<String> rawKeywords) {
        String normalizedCaption =
                trimToNull(caption);

        if (normalizedCaption == null) {
            normalizedCaption =
                    trimToNull(keywordValue(keywords, "cp").orElse(null));
        }

        return new ImageMetadata(
                trimToNull(keywordValue(keywords, "uuid").orElse(null)),
                trimToNull(keywordValue(keywords, "bl").orElse(null)),
                parseBooleanKeyword(keywords, "primary"),
                parseBooleanKeyword(keywords, "sealed"),
                parseBooleanKeyword(keywords, "bo", "built_once", "builtonce", "built-once"),
                parseConditionKeyword(keywords, "bc", "box_condition", "boxcondition", "box-condition"),
                parseConditionKeyword(keywords, "ic", "instructions_condition", "instructionscondition", "instructions-condition"),
                parseConditionKeyword(keywords, "item", "item_condition", "itemcondition", "item-condition"),
                normalizedCaption,
                rawKeywords == null || rawKeywords.isEmpty() ? null : String.join("; ", rawKeywords),
                trimToNull(keywordValue(keywords, "lwt").orElse(null)),
                upperCaseOrNull(trimToNull(keywordValue(keywords, "type").orElse(null)))
        );
    }

    private static String upperCaseOrNull(String value) {
        return value == null ? null : value.toUpperCase(Locale.ROOT);
    }

    Map<String, String> parseKeywordString(String raw) {

        Map<String, String> result = new HashMap<>();

        if (raw == null || raw.isBlank()) {
            return result;
        }

        String[] pairs = raw.split(";");

        for (String pair : pairs) {

            String trimmed = pair.trim();

            if (trimmed.isBlank()) {
                continue;
            }

            int idx = trimmed.indexOf(':');

            // Presence-only flag
            if (idx < 0) {

                result.put(
                        trimmed.toLowerCase(),
                        "true"
                );

                continue;
            }

            // Malformed
            if (idx == 0) {
                continue;
            }

            String key =
                    trimmed.substring(0, idx)
                            .trim()
                            .toLowerCase();

            String value =
                    trimmed.substring(idx + 1)
                            .trim();

            result.put(key, value);
        }

        return result;
    }

    Boolean parseBooleanKeyword(Map<String, String> keywords, String... keys) {
        Optional<String> value = keywordValue(keywords, keys);

        if (value.isEmpty()) {
            return null;
        }

        String normalizedValue = value.get().trim().toLowerCase();

        if (normalizedValue.isEmpty()) {
            return null;
        }

        if (isTrueValue(normalizedValue, keys)) {
            return true;
        }

        if (isFalseValue(normalizedValue)) {
            return false;
        }

        throw new IllegalArgumentException(
                "Invalid boolean metadata value [%s] for keyword [%s]"
                        .formatted(value.get(), keys[0])
        );
    }

    ConditionEnum parseConditionKeyword(Map<String, String> keywords, String... keys) {
        Optional<String> value = keywordValue(keywords, keys);

        if (value.isEmpty() || value.get().isBlank()) {
            return null;
        }

        return ConditionEnum.requireFromCode(value.get());
    }

    private Optional<String> keywordValue(Map<String, String> keywords, String... keys) {
        if (keywords == null || keys == null) {
            return Optional.empty();
        }

        for (String key : keys) {
            String value = keywords.get(normalizeKey(key));

            if (value != null) {
                return Optional.of(value);
            }
        }

        return Optional.empty();
    }

    private boolean isTrueValue(String normalizedValue, String... keys) {
        if ("true".equals(normalizedValue)
                || "yes".equals(normalizedValue)
                || "y".equals(normalizedValue)
                || "1".equals(normalizedValue)
                || "on".equals(normalizedValue)) {
            return true;
        }

        for (String key : keys) {
            if (normalizedValue.equals(normalizeKey(key))) {
                return true;
            }
        }

        return false;
    }

    private boolean isFalseValue(String normalizedValue) {
        return "false".equals(normalizedValue)
                || "no".equals(normalizedValue)
                || "n".equals(normalizedValue)
                || "0".equals(normalizedValue)
                || "off".equals(normalizedValue);
    }

    private boolean isLikelyHumanCaption(String value) {
        if (value == null) {
            return false;
        }

        return value.chars().anyMatch(Character::isLetter);
    }

    private String normalizeKey(String key) {
        return key == null ? null : key.trim().toLowerCase();
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
