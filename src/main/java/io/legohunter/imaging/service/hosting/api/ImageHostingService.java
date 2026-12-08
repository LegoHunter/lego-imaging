package io.legohunter.imaging.service.hosting.api;

import io.legohunter.imaging.model.HostedAccountUsage;
import io.legohunter.imaging.model.HostedAlbum;
import io.legohunter.imaging.model.HostedAlbumCreateRequest;
import io.legohunter.imaging.model.HostedAlbumPage;
import io.legohunter.imaging.model.HostedAlbumPhotoSearchRequest;
import io.legohunter.imaging.model.HostedAlbumSearchRequest;
import io.legohunter.imaging.model.HostedAlbumMembershipRequest;
import io.legohunter.imaging.model.HostedAlbumMetadataUpdate;
import io.legohunter.imaging.model.HostedPhoto;
import io.legohunter.imaging.model.HostedPhotoMetadataUpdate;
import io.legohunter.imaging.model.HostedPhotoPage;
import io.legohunter.imaging.model.HostedPhotoSearchRequest;
import io.legohunter.imaging.model.PhotoMetaDataV1;
import io.legohunter.imaging.model.PhotoServiceRequest;
import io.legohunter.imaging.model.PhotoServiceResponse;

public interface ImageHostingService {
    PhotoServiceResponse<String> uploadPhoto(PhotoServiceRequest<PhotoMetaDataV1> request);

    PhotoServiceResponse<String> replacePhoto(PhotoServiceRequest<PhotoMetaDataV1> request);

    PhotoServiceResponse<Void> deletePhoto(PhotoServiceRequest<String> request);

    PhotoServiceResponse<HostedAlbum> createAlbum(PhotoServiceRequest<HostedAlbumCreateRequest> request);

    PhotoServiceResponse<HostedAlbumPage> listAlbums(PhotoServiceRequest<HostedAlbumSearchRequest> request);

    PhotoServiceResponse<HostedPhotoPage> listAlbumPhotos(PhotoServiceRequest<HostedAlbumPhotoSearchRequest> request);

    /**
     * The account's photos that are in no album. Together with {@link #listAlbums} and {@link #listAlbumPhotos}
     * this reaches every photo the account holds.
     */
    PhotoServiceResponse<HostedPhotoPage> listPhotosNotInAlbum(PhotoServiceRequest<HostedPhotoSearchRequest> request);

    PhotoServiceResponse<Void> updateAlbumMembership(PhotoServiceRequest<HostedAlbumMembershipRequest> request);

    PhotoServiceResponse<Void> updateAlbumMetadata(PhotoServiceRequest<HostedAlbumMetadataUpdate> request);

    PhotoServiceResponse<Void> updatePhotoMetadata(PhotoServiceRequest<HostedPhotoMetadataUpdate> request);

    PhotoServiceResponse<HostedPhoto> getPhoto(PhotoServiceRequest<String> request);

    /**
     * The bytes of a photo exactly as they were uploaded, read from {@link HostedPhoto#getOriginalUrl()}. An error
     * response when the photo carries no such address or the download fails.
     */
    PhotoServiceResponse<byte[]> downloadOriginal(PhotoServiceRequest<HostedPhoto> request);

    /** How many items the account holds and how many it may hold. */
    PhotoServiceResponse<HostedAccountUsage> getAccountUsage();
}
