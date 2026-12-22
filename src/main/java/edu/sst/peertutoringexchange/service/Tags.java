package edu.sst.peertutoringexchange.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Tag helpers shared by both services. Tags are stored trimmed and lower-cased, without duplicates. */
final class Tags {

    private Tags() {
    }

    static Set<String> normalize(List<String> tags) {
        Set<String> result = new LinkedHashSet<>();
        if (tags != null) {
            for (String tag : tags) {
                result.add(tag.trim().toLowerCase(Locale.ROOT));
            }
        }
        return result;
    }

    static String requireSearchTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Query parameter 'tag' must not be blank");
        }
        return tag.trim();
    }

    static List<String> sorted(Set<String> tags) {
        return tags.stream().sorted().toList();
    }
}
