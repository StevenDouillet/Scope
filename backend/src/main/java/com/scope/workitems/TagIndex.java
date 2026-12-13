package com.scope.workitems;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Étiquettes déduites automatiquement des libellés, sans configuration
 * (port fidèle de {@code domain/tags.ts}) :
 * <ul>
 *   <li>{@code #mot} explicite n'importe où dans le texte ;</li>
 *   <li>premier mot partagé par au moins deux éléments (« Site … », « TT … ») ;</li>
 *   <li>une étiquette ainsi connue est aussi reconnue ailleurs dans un texte
 *       (« Montage pneu audi tt » → {@code tt}).</li>
 * </ul>
 * Les verbes d'action (« Check », « Préparer »…) ne deviennent jamais des étiquettes.
 *
 * <p>Les étiquettes sont identifiées par une clé normalisée (minuscules, sans
 * accents) ; le libellé affiché est la casse la plus fréquente. L'index est
 * construit pour une requête puis jeté : il n'est pas thread-safe.</p>
 */
public final class TagIndex {

    private static final Set<String> VERB_STOPLIST =
            Set.of("check", "remove", "fix", "add", "buy", "call", "test", "go");
    private static final int MIN_OCCURRENCES = 2;
    private static final Pattern WORD = Pattern.compile("#?[\\p{L}\\p{N}]+");
    private static final Pattern DIACRITICS = Pattern.compile("[\\u0300-\\u036f]");
    private static final Pattern INFINITIVE = Pattern.compile(".*(er|ir|re)$");
    private static final Pattern DIGITS = Pattern.compile("\\d+");

    private final Set<String> known;
    private final Map<String, String> labels;

    private TagIndex(Set<String> known, Map<String, String> labels) {
        this.known = known;
        this.labels = labels;
    }

    /**
     * Construit l'index à partir de tous les libellés de l'utilisateur.
     *
     * @param titles libellés des tâches, projets et candidatures
     * @return l'index
     */
    public static TagIndex build(Collection<String> titles) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, Map<String, Integer>> casings = new HashMap<>();
        for (var title : titles) {
            var tokens = words(title);
            if (tokens.isEmpty()) {
                continue;
            }
            var first = tokens.getFirst();
            if (!first.startsWith("#") && isTagCandidate(first)) {
                var key = normalize(first);
                counts.merge(key, 1, Integer::sum);
                casings.computeIfAbsent(key, k -> new LinkedHashMap<>()).merge(first, 1, Integer::sum);
            }
        }

        Map<String, String> labels = new LinkedHashMap<>();
        for (var entry : counts.entrySet()) {
            if (entry.getValue() >= MIN_OCCURRENCES) {
                labels.put(entry.getKey(), mostFrequent(casings.get(entry.getKey())));
            }
        }
        return new TagIndex(Set.copyOf(labels.keySet()), labels);
    }

    /**
     * Étiquettes d'un texte, dans leur ordre d'apparition et sans doublon.
     * Une étiquette explicite inconnue ({@code #courses}) est ajoutée aux libellés.
     *
     * @param text libellé d'un élément
     * @return clés normalisées des étiquettes
     */
    public List<String> tagsOf(String text) {
        List<String> found = new ArrayList<>();
        for (var word : words(text)) {
            var explicit = word.startsWith("#");
            var raw = explicit ? word.substring(1) : word;
            var key = normalize(raw);
            if (key.isEmpty()) {
                continue;
            }
            if (explicit) {
                labels.putIfAbsent(key, raw);
            }
            if ((explicit || known.contains(key)) && !found.contains(key)) {
                found.add(key);
            }
        }
        return found;
    }

    /**
     * Étiquettes d'un texte avec leur libellé, prêtes à être renvoyées au client.
     *
     * @param text libellé d'un élément
     * @return étiquettes dans leur ordre d'apparition
     */
    public List<ItemTag> labelledTagsOf(String text) {
        return tagsOf(text).stream().map(key -> new ItemTag(key, labels.getOrDefault(key, key))).toList();
    }

    /** Clé normalisée → libellé affiché. */
    public Map<String, String> labels() {
        return Collections.unmodifiableMap(labels);
    }

    private static List<String> words(String text) {
        return WORD.matcher(text).results().map(match -> match.group()).toList();
    }

    private static String normalize(String word) {
        var decomposed = Normalizer.normalize(word, Normalizer.Form.NFD);
        return DIACRITICS.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT);
    }

    private static boolean looksLikeVerb(String normalized) {
        return VERB_STOPLIST.contains(normalized)
                || (normalized.length() > 4 && INFINITIVE.matcher(normalized).matches());
    }

    private static boolean isTagCandidate(String word) {
        var normalized = normalize(word);
        return normalized.length() >= 2 && !DIGITS.matcher(normalized).matches() && !looksLikeVerb(normalized);
    }

    /** Casse la plus fréquente ; à égalité, la première rencontrée. */
    private static String mostFrequent(Map<String, Integer> casings) {
        String best = "";
        int bestCount = 0;
        for (var entry : casings.entrySet()) {
            if (entry.getValue() > bestCount) {
                best = entry.getKey();
                bestCount = entry.getValue();
            }
        }
        return best;
    }
}
