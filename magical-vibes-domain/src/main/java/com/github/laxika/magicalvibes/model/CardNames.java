package com.github.laxika.magicalvibes.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The names an object has, and how they are compared. An object can have no name (face down), one name, two (a split
 * card, CR 709.4a) or every card name (Omnipresent Impostor), so two objects have the same name when they have at
 * least one name in common (CR 201.2a), never when a single name of each is equal. Every "same name" and "different
 * names" check goes through this class with the names {@link #of(Card)} gives for a card, or
 * {@code GameQueryService.namesOf} for a permanent.
 *
 * <p>Names are plain strings, so an effect can record them. {@link #EVERY} stands for every card name.
 */
public final class CardNames {

    /**
     * Stands for every card name among an object's names. It is in common with any name of a card, but not with that of
     * a token such as Zombie Token, which isn't a card's name (Omnipresent Impostor ruling, 2024-11-08).
     */
    public static final String EVERY = "every card name";

    private static final String TOKEN_NAME_SUFFIX = " Token";

    private CardNames() {
    }

    /** The names {@code card} has in every zone but the battlefield, where effects can change them; none for null. */
    public static List<String> of(Card card) {
        if (card == null) {
            return List.of();
        }
        return card.hasAllCardNames() ? List.of(EVERY)
                : card.getNames().stream().filter(name -> !name.isBlank()).toList();
    }

    /** Whether the two sets of names have one in common (CR 201.2a). An object with no name shares none. */
    public static boolean share(Collection<String> first, Collection<String> second) {
        return first.stream().anyMatch(name -> second.stream().anyMatch(other -> same(name, other)));
    }

    /** Whether the two cards have the same name (CR 201.2a). */
    public static boolean share(Card first, Card second) {
        return share(of(first), of(second));
    }

    /** Whether each object has a name and no two of them have one in common (CR 201.2b). */
    public static boolean allDifferent(Collection<? extends Collection<String>> objects) {
        List<Collection<String>> seen = new ArrayList<>();
        for (Collection<String> names : objects) {
            if (names.isEmpty() || seen.stream().anyMatch(other -> share(names, other))) {
                return false;
            }
            seen.add(names);
        }
        return true;
    }

    /**
     * How many of the objects can be taken together with different names (CR 201.2b): the number of different names
     * when each has one. An object with every card name has one in common with each other card, so it counts only
     * when it adds to objects none of which is named as a card is.
     */
    public static int mostDifferent(Collection<? extends Collection<String>> objects) {
        Set<Set<String>> distinct = new HashSet<>();
        objects.forEach(names -> distinct.add(Set.copyOf(names)));
        List<Collection<String>> taken = new ArrayList<>();
        // The object with the fewest names gets in the way of the fewest others.
        distinct.stream().filter(names -> !names.isEmpty())
                .sorted(Comparator.comparingInt(names -> names.contains(EVERY) ? Integer.MAX_VALUE : names.size()))
                .filter(names -> taken.stream().noneMatch(other -> share(names, other)))
                .forEach(taken::add);
        return taken.size();
    }

    /**
     * Whether a name is common to each of {@code included} and to at least {@code size} of {@code objects}: "N cards
     * with the same name". An object with every card name joins any of the others' groups without uniting them.
     */
    public static boolean oneNameGroup(int size, Collection<? extends Collection<String>> included,
                                       Collection<? extends Collection<String>> objects) {
        return objects.stream().flatMap(Collection::stream).distinct().anyMatch(name ->
                included.stream().allMatch(names -> has(names, name))
                        && objects.stream().filter(names -> has(names, name)).count() >= size);
    }

    /**
     * Whether {@code found} can be the cards with different names a search finds. In a search of a library, a card with
     * every card name can be found in place of any one of them, as often as there are such cards (Omnipresent Impostor
     * ruling, 2024-11-08), so it is no obstacle when {@code replacesAny} accepts it.
     */
    public static boolean differentInSearch(Collection<Card> found, Predicate<Card> replacesAny) {
        return allDifferent(namesUnlessReplacing(found, replacesAny));
    }

    /** The most of {@code cards} that together are {@link #differentInSearch}. */
    public static int mostDifferentInSearch(Collection<Card> cards, Predicate<Card> replacesAny) {
        List<List<String>> others = namesUnlessReplacing(cards, replacesAny);
        return cards.size() - others.size() + mostDifferent(others);
    }

    private static List<List<String>> namesUnlessReplacing(Collection<Card> cards, Predicate<Card> replacesAny) {
        return cards.stream().filter(card -> !card.hasAllCardNames() || !replacesAny.test(card))
                .map(CardNames::of).toList();
    }

    /** Whether {@code name} is one of {@code names}; {@link #EVERY} is only itself here. */
    private static boolean has(Collection<String> names, String name) {
        return EVERY.equals(name) ? names.contains(EVERY) : share(names, List.of(name));
    }

    private static boolean same(String name, String other) {
        return name != null && other != null && !name.isBlank() && !other.isBlank()
                && (name.equals(other) || EVERY.equals(name) && isCardName(other)
                || EVERY.equals(other) && isCardName(name));
    }

    private static boolean isCardName(String name) {
        return !name.endsWith(TOKEN_NAME_SUFFIX);
    }
}
