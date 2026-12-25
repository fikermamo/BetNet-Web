package com.realestate.service.property;

import com.realestate.domain.entity.Property;
import com.realestate.presentation.dto.PropertyDtos.SearchSuggestionsView;
import com.realestate.repository.property.PropertyRepository.PropertySummaryRow;
import com.realestate.repository.property.PropertyRepository.SearchCriteria;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Shared intelligent, typo-tolerant property search & ranking engine.
 * Supports partial words, normalized spacing/case, common Ethiopian location and
 * property-type spelling variations, and bounded Levenshtein typo tolerance.
 */
public final class PropertySearchMatcher {

    private static final Map<String, String> TERM_ALIASES = Map.ofEntries(
            Map.entry("addis", "addis ababa"),
            Map.entry("adiss", "addis ababa"),
            Map.entry("adis", "addis ababa"),
            Map.entry("addisababa", "addis ababa"),
            Map.entry("bahrdar", "bahir dar"),
            Map.entry("bahirdar", "bahir dar"),
            Map.entry("diredawa", "dire dawa"),
            Map.entry("awasa", "hawassa"),
            Map.entry("hawaasa", "hawassa"),
            Map.entry("megengana", "megenagna"),
            Map.entry("megangna", "megenagna"),
            Map.entry("kazanchiz", "kazanchis"),
            Map.entry("kasanchis", "kazanchis"),
            Map.entry("oldairport", "old airport"),
            Map.entry("gerge", "gerji"),
            Map.entry("piyassa", "piassa"),
            Map.entry("birhan", "berhan"),
            Map.entry("debrebirhan", "debre berhan"),
            Map.entry("debreberhan", "debre berhan"),
            Map.entry("bolee", "bole"),
            Map.entry("sarbett", "sarbet"),
            Map.entry("apartmnt", "apartment"),
            Map.entry("appartmant", "apartment"),
            Map.entry("apartement", "apartment"),
            Map.entry("aprtment", "apartment"),
            Map.entry("apartama", "apartment"),
            Map.entry("flat", "apartment"),
            Map.entry("condo", "apartment"),
            Map.entry("condominium", "apartment"),
            Map.entry("hous", "house"),
            Map.entry("hose", "house"),
            Map.entry("vila", "house"),
            Map.entry("villa", "house"),
            Map.entry("home", "house"),
            Map.entry("townhose", "townhouse"),
            Map.entry("plot", "land"),
            Map.entry("commecial", "commercial"),
            Map.entry("comercial", "commercial"),
            Map.entry("shop", "commercial")
    );

    public record RankedRow(PropertySummaryRow row, int score) {
    }

    private PropertySearchMatcher() {
    }

    public static boolean hasTextFilter(SearchCriteria criteria) {
        return criteria != null && ((criteria.query() != null && !criteria.query().isBlank())
                || (criteria.city() != null && !criteria.city().isBlank()));
    }

    public static List<PropertySummaryRow> rankAndFilter(List<PropertySummaryRow> rows, SearchCriteria criteria) {
        if (rows == null || rows.isEmpty()) {
            return List.of();
        }
        String rawQuery = normalize(criteria.query());
        String rawCity = normalize(criteria.city());
        List<String> queryTokens = tokenizeAndExpand(rawQuery);
        List<String> cityTokens = tokenizeAndExpand(rawCity);

        List<RankedRow> matched = new ArrayList<>();
        for (PropertySummaryRow row : rows) {
            int score = scoreRow(row.property(), rawQuery, queryTokens, rawCity, cityTokens);
            if (score > 0) {
                matched.add(new RankedRow(row, score));
            }
        }

        String sort = criteria.sort() == null ? "newest" : criteria.sort();
        Comparator<RankedRow> comparator = switch (sort) {
            case "price_asc" -> Comparator.comparing((RankedRow r) -> r.row().property().price())
                    .thenComparing(Comparator.comparingInt(RankedRow::score).reversed());
            case "price_desc" -> Comparator.comparing((RankedRow r) -> r.row().property().price()).reversed()
                    .thenComparing(Comparator.comparingInt(RankedRow::score).reversed());
            case "area_desc" -> Comparator.comparing((RankedRow r) -> r.row().property().areaSize()).reversed()
                    .thenComparing(Comparator.comparingInt(RankedRow::score).reversed());
            default -> Comparator.comparingInt(RankedRow::score).reversed()
                    .thenComparing((RankedRow r) -> r.row().property().createdAt(), Comparator.reverseOrder());
        };

        return matched.stream().sorted(comparator).map(RankedRow::row).toList();
    }

    public static SearchSuggestionsView buildSuggestions(List<PropertySummaryRow> eligibleRows, String rawInput, int limit) {
        int maxItems = Math.max(1, Math.min(12, limit));
        String normInput = normalize(rawInput);
        List<String> tokens = tokenizeAndExpand(normInput);

        Set<String> locationPool = new LinkedHashSet<>();
        Set<String> titlePool = new LinkedHashSet<>();
        Set<String> typePool = new LinkedHashSet<>();

        for (PropertySummaryRow row : eligibleRows) {
            Property p = row.property();
            if (p.city() != null && !p.city().isBlank()) {
                locationPool.add(p.city().trim());
            }
            if (p.subCity() != null && !p.subCity().isBlank()) {
                locationPool.add(p.subCity().trim() + ", " + p.city().trim());
            }
            if (p.neighborhood() != null && !p.neighborhood().isBlank()) {
                locationPool.add(p.neighborhood().trim() + ", " + p.city().trim());
            }
            if (p.title() != null && !p.title().isBlank()) {
                titlePool.add(p.title().trim());
            }
            typePool.add(formatEnum(p.propertyType().name()));
        }

        if (normInput.isEmpty()) {
            return new SearchSuggestionsView(
                    locationPool.stream().limit(maxItems).toList(),
                    titlePool.stream().limit(maxItems).toList(),
                    typePool.stream().limit(maxItems).toList(),
                    List.of()
            );
        }

        List<String> matchedLocations = rankCandidates(locationPool, normInput, tokens, maxItems);
        List<String> matchedTitles = rankCandidates(titlePool, normInput, tokens, maxItems);
        List<String> matchedTypes = rankCandidates(typePool, normInput, tokens, maxItems);

        Set<String> didYouMean = new LinkedHashSet<>();
        didYouMean.addAll(matchedLocations);
        didYouMean.addAll(matchedTypes);
        didYouMean.addAll(matchedTitles);

        return new SearchSuggestionsView(
                matchedLocations,
                matchedTitles,
                matchedTypes,
                didYouMean.stream().limit(5).toList()
        );
    }

    private static List<String> rankCandidates(Set<String> pool, String normInput, List<String> tokens, int limit) {
        record ScoredText(String text, int score) {}
        List<ScoredText> scored = new ArrayList<>();
        for (String candidate : pool) {
            String normCand = normalize(candidate);
            int score = scoreField(normCand, normInput, tokens, 20, 14, 9);
            if (score > 0) {
                scored.add(new ScoredText(candidate, score));
            }
        }
        return scored.stream()
                .sorted(Comparator.comparingInt(ScoredText::score).reversed().thenComparing(ScoredText::text))
                .limit(limit)
                .map(ScoredText::text)
                .toList();
    }

    private static int scoreRow(Property p,
                                String rawQuery,
                                List<String> queryTokens,
                                String rawCity,
                                List<String> cityTokens) {
        String title = normalize(p.title());
        String type = normalize(p.propertyType().name().replace('_', ' '));
        String listing = normalize(p.listingType().name().replace('_', ' '));
        String city = normalize(p.city());
        String subCity = normalize(p.subCity());
        String neighborhood = normalize(p.neighborhood());
        String region = normalize(p.region());
        String address = normalize(p.addressDetails());
        String description = normalize(p.description());

        String combinedLocation = String.join(" ", city, subCity, neighborhood, region, address).trim();
        String combinedAll = String.join(" ", title, type, listing, combinedLocation, description).trim();

        int totalScore = 0;

        if (!cityTokens.isEmpty()) {
            int cityScore = scoreLocation(combinedLocation, rawCity, cityTokens);
            if (cityScore == 0) {
                return 0;
            }
            totalScore += cityScore;
        }

        if (!queryTokens.isEmpty()) {
            // Every query token must match at least one searchable field (prevents unrelated matches)
            for (String token : queryTokens) {
                int tokenScore = Math.max(
                        scoreTokenAgainstField(combinedAll, token, 18, 12, 7),
                        0
                );
                if (tokenScore == 0) {
                    return 0;
                }
            }

            int phraseAndFieldScore = 0;
            phraseAndFieldScore += scoreField(title, rawQuery, queryTokens, 45, 28, 14);
            phraseAndFieldScore += scoreField(combinedLocation, rawQuery, queryTokens, 36, 22, 12);
            phraseAndFieldScore += scoreField(type, rawQuery, queryTokens, 30, 20, 11);
            phraseAndFieldScore += scoreField(listing, rawQuery, queryTokens, 20, 14, 8);
            phraseAndFieldScore += scoreField(description, rawQuery, queryTokens, 12, 8, 4);

            if (phraseAndFieldScore == 0) {
                return 0;
            }
            totalScore += phraseAndFieldScore;
        }

        return totalScore;
    }

    private static int scoreLocation(String combinedLocation, String rawCity, List<String> cityTokens) {
        if (combinedLocation.isEmpty()) {
            return 0;
        }
        String expanded = expandPhrase(rawCity);
        if (combinedLocation.contains(expanded) || combinedLocation.contains(rawCity)) {
            return 60;
        }
        int score = 0;
        for (String token : cityTokens) {
            int s = scoreTokenAgainstField(combinedLocation, token, 28, 18, 10);
            if (s == 0) {
                return 0;
            }
            score += s;
        }
        return score;
    }

    private static int scoreField(String fieldValue,
                                  String rawPhrase,
                                  List<String> tokens,
                                  int exactWeight,
                                  int prefixWeight,
                                  int fuzzyWeight) {
        if (fieldValue.isEmpty()) {
            return 0;
        }
        int score = 0;
        String expandedPhrase = expandPhrase(rawPhrase);
        if (!rawPhrase.isEmpty() && (fieldValue.equals(rawPhrase) || fieldValue.equals(expandedPhrase))) {
            score += exactWeight * 2;
        } else if (!rawPhrase.isEmpty() && (fieldValue.contains(rawPhrase) || fieldValue.contains(expandedPhrase))) {
            score += exactWeight;
        }
        for (String token : tokens) {
            score += scoreTokenAgainstField(fieldValue, token, exactWeight, prefixWeight, fuzzyWeight);
        }
        return score;
    }

    private static int scoreTokenAgainstField(String fieldValue,
                                              String token,
                                              int exactWeight,
                                              int prefixWeight,
                                              int fuzzyWeight) {
        if (fieldValue.isEmpty() || token.isEmpty()) {
            return 0;
        }
        if (fieldValue.contains(token)) {
            return exactWeight;
        }
        String[] words = fieldValue.split("\\s+");
        int best = 0;
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (word.startsWith(token)) {
                best = Math.max(best, prefixWeight);
                continue;
            }
            if (token.length() >= 4 && word.length() >= 3) {
                int maxDist = token.length() >= 6 ? 2 : 1;
                int dist = levenshtein(token, word);
                if (dist <= maxDist) {
                    best = Math.max(best, Math.max(2, fuzzyWeight - (dist - 1) * 3));
                }
            }
        }
        return best;
    }

    static List<String> tokenizeAndExpand(String normalized) {
        if (normalized == null || normalized.isBlank()) {
            return List.of();
        }
        String expanded = expandPhrase(normalized);
        String[] rawParts = expanded.split("\\s+");
        Map<String, Boolean> unique = new LinkedHashMap<>();
        for (String part : rawParts) {
            if (!part.isBlank()) {
                unique.put(part, Boolean.TRUE);
            }
        }
        return new ArrayList<>(unique.keySet());
    }

    static String expandPhrase(String normalized) {
        if (normalized == null || normalized.isBlank()) {
            return "";
        }
        String[] parts = normalized.split("\\s+");
        List<String> out = new ArrayList<>();
        for (String p : parts) {
            out.add(TERM_ALIASES.getOrDefault(p, p));
        }
        return String.join(" ", out);
    }

    static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    static int levenshtein(String a, String b) {
        int m = a.length();
        int n = b.length();
        if (Math.abs(m - n) > 3) {
            return 4;
        }
        int[] prev = new int[n + 1];
        int[] curr = new int[n + 1];
        for (int j = 0; j <= n; j++) {
            prev[j] = j;
        }
        for (int i = 1; i <= m; i++) {
            curr[0] = i;
            for (int j = 1; j <= n; j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                curr[j] = Math.min(
                        Math.min(curr[j - 1] + 1, prev[j] + 1),
                        prev[j - 1] + cost
                );
            }
            int[] tmp = prev;
            prev = curr;
            curr = tmp;
        }
        return prev[n];
    }

    private static String formatEnum(String raw) {
        String[] parts = raw.toLowerCase(Locale.ROOT).replace('_', ' ').split(" ");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }
}
