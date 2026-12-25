package com.realestate.repository.property;

import com.realestate.domain.entity.PropertyDocument;
import com.realestate.domain.entity.PropertyImage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PropertyMediaRepository {

    void insertImage(PropertyImage image);

    Optional<PropertyImage> findImageById(UUID imageId);

    List<PropertyImage> findImagesByPropertyId(UUID propertyId);

    int countImagesByPropertyId(UUID propertyId);

    void clearPrimaryImage(UUID propertyId);

    int updateImageOrderAndPrimary(UUID imageId, int displayOrder, boolean primary);

    int deleteImage(UUID imageId);

    void insertDocument(PropertyDocument doc);

    Optional<PropertyDocument> findDocumentById(UUID docId);

    List<PropertyDocument> findDocumentsByPropertyId(UUID propertyId);

    long countDocumentsByPropertyId(UUID propertyId);
}
