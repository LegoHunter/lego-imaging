package io.legohunter.imaging.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class HostedPhoto {
    private String id;
    private String title;
    private String description;
    private String url;
    /**
     * Address of the file exactly as it was uploaded, when the provider gave one. Null when it did not, for
     * example when the caller may not download originals.
     */
    private String originalUrl;
    private Boolean primary;
}
