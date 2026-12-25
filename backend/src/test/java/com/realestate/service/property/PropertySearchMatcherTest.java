package com.realestate.service.property;

import com.realestate.domain.entity.Property;
import com.realestate.domain.enums.AccountStatus;
import com.realestate.domain.enums.ListingStatus;
import com.realestate.domain.enums.ListingType;
import com.realestate.domain.enums.PropertyType;
import com.realestate.domain.enums.SellerType;
import com.realestate.domain.enums.VerificationStatus;
import com.realestate.presentation.dto.PropertyDtos.SearchSuggestionsView;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.property.PropertyRepository.SearchCriteria;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PropertySearchMatcherTest {

    private PropertySummaryRow sampleRow(String title,
                                         PropertyType type,
                                         ListingType listingType,
                                         String city,
                                         String subCity,
                                         String neighborhood,
                                         BigDecimal price) {
        UUID propId = UUID.randomUUID();
        UUID sellerId = UUID.randomUUID();
        Property property = new Property(
                propId, sellerId, title, "Verified Ethiopian real estate listing.",
                type, listingType, price, "ETB", 3, 2, new BigDecimal("220"), "sqm",
                null, null, "Ethiopia", city, city, subCity, neighborhood, null,
                null, null, null, ListingStatus.PUBLISHED, Instant.now(), Instant.now());
        return new PropertySummaryRow(
                property, UUID.randomUUID(), "Bet Net Demo Seller", "Demo Seller",
                SellerType.OWNER, VerificationStatus.APPROVED, AccountStatus.ACTIVE,
                UUID.randomUUID(), VerificationStatus.APPROVED, false);
    }

    @Test
    void matchesPartialWordsCaseVariationsAndCommonTyposWithoutUnrelatedHits() {
        PropertySummaryRow boleVilla = sampleRow(
                "Modern Bole Compound House", PropertyType.HOUSE, ListingType.FOR_SALE,
                "Addis Ababa", "Bole", "Bole Atlas", new BigDecimal("25000000"));
        PropertySummaryRow cmcApt = sampleRow(
                "CMC Luxury Apartment", PropertyType.APARTMENT, ListingType.FOR_RENT,
                "Addis Ababa", "Yeka", "CMC", new BigDecimal("45000"));
        PropertySummaryRow hawassaComm = sampleRow(
                "Hawassa Commercial Building", PropertyType.COMMERCIAL, ListingType.FOR_SALE,
                "Hawassa", "Tabor", "Piassa", new BigDecimal("40000000"));

        List<PropertySummaryRow> pool = List.of(boleVilla, cmcApt, hawassaComm);

        // Typo + uppercase + extra spaces: "  ADISS   abBa  " -> Addis Ababa listings
        List<PropertySummaryRow> addisMatches = PropertySearchMatcher.rankAndFilter(
                pool, new SearchCriteria(null, "  ADISS   abBa  ", null, null, null, null, null, null, null, null, "newest"));
        assertThat(addisMatches).containsExactlyInAnyOrder(boleVilla, cmcApt);

        // Typo in property type + neighborhood: "apartmnt cmc"
        List<PropertySummaryRow> aptMatches = PropertySearchMatcher.rankAndFilter(
                pool, new SearchCriteria("apartmnt cmc", null, null, null, null, null, null, null, null, null, "newest"));
        assertThat(aptMatches).containsExactly(cmcApt);

        // Typo in Hawassa: "hawasa"
        List<PropertySummaryRow> hawassaMatches = PropertySearchMatcher.rankAndFilter(
                pool, new SearchCriteria("hawasa", null, null, null, null, null, null, null, null, null, "newest"));
        assertThat(hawassaMatches).containsExactly(hawassaComm);

        // Unrelated term returns empty (no false positives)
        List<PropertySummaryRow> none = PropertySearchMatcher.rankAndFilter(
                pool, new SearchCriteria("zzzzunknown", null, null, null, null, null, null, null, null, null, "newest"));
        assertThat(none).isEmpty();
    }

    @Test
    void buildsRealSuggestionsAndDidYouMeanForPartialAndTypoQueries() {
        PropertySummaryRow boleVilla = sampleRow(
                "Modern Bole Compound House", PropertyType.HOUSE, ListingType.FOR_SALE,
                "Addis Ababa", "Bole", "Bole Atlas", new BigDecimal("25000000"));
        PropertySummaryRow hawassaComm = sampleRow(
                "Hawassa Commercial Building", PropertyType.COMMERCIAL, ListingType.FOR_SALE,
                "Hawassa", "Tabor", "Piassa", new BigDecimal("40000000"));

        SearchSuggestionsView suggestions = PropertySearchMatcher.buildSuggestions(
                List.of(boleVilla, hawassaComm), "hawasa", 5);

        assertThat(suggestions.locations()).contains("Hawassa");
        assertThat(suggestions.titles()).contains("Hawassa Commercial Building");
        assertThat(suggestions.didYouMean()).isNotEmpty();
    }
}
