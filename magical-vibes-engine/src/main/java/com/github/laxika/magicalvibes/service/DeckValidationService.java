package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.carddata.CardPrintingRegistry;
import com.github.laxika.magicalvibes.carddata.DeckLegalityRegistry;
import com.github.laxika.magicalvibes.model.*;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class DeckValidationService {
    private static final Pattern FORBIDDEN = Pattern.compile("(?m)^forbidden\\b|this card can.t be in your starting deck");
    private static final Pattern REMINDER_TEXT = Pattern.compile(" *\\([^)]*\\)");
    private static final Pattern PARTNER = Pattern.compile("(?m)(?:^|, )partner(?=,|$)");
    private static final Pattern PARTNER_TEXT = Pattern.compile("(?m)^partner\u2014(.+)$");
    private static final Pattern PARTNER_WITH = Pattern.compile("(?m)^partner with (.+)$");
    private static final Pattern CHOOSE_A_BACKGROUND = Pattern.compile("(?m)^choose a background$");
    private static final Pattern DOCTORS_COMPANION = Pattern.compile("(?m)^doctor['\u2019]s companion$");
    private final DeckLegalityRegistry legalities;
    public DeckValidationService(DeckLegalityRegistry legalities) { this.legalities = legalities; }

    /**
     * Whether {@code card} can be a deck's commander: a legendary creature, Vehicle or Spacecraft card, the last only with
     * a power/toughness box (CR 903.3), or a card that says so itself.
     */
    public boolean eligibleCommander(Card card) {
        return ((card.hasType(CardType.CREATURE) || card.getSubtypes().contains(CardSubtype.VEHICLE)
                || card.getSubtypes().contains(CardSubtype.SPACECRAFT) && card.getPower() != null && card.getToughness() != null
                || card.getStaticEffects().stream()
                .anyMatch(com.github.laxika.magicalvibes.model.effect.BecomeCreatureOutsideBattlefieldEffect.class::isInstance))
                && card.getSupertypes().contains(CardSupertype.LEGENDARY))
                || text(card).contains("can be your commander");
    }

    /**
     * Whether a deck may designate {@code first} and {@code second} together as its commander: one partner ability has to
     * allow the pair, as different ones can't be combined (CR 702.124f). The card's text tells the abilities apart;
     * {@code Keyword.PARTNER} stands for several of them.
     */
    public boolean canBeCommandersTogether(Card first, Card second) {
        if (!first.getSupertypes().contains(CardSupertype.LEGENDARY)
                || !second.getSupertypes().contains(CardSupertype.LEGENDARY)) {
            return false;
        }
        return chosenBackground(first, second) || chosenBackground(second, first)
                || eligibleCommander(first) && eligibleCommander(second)
                && (sharePartner(first, second) || doctorAndCompanion(first, second) || doctorAndCompanion(second, first));
    }

    /** Partner (CR 702.124h), partner—[text] (CR 702.124i) or partner with [name] (CR 702.124j) on both cards. */
    private static boolean sharePartner(Card first, Card second) {
        String firstText = abilityText(first);
        String secondText = abilityText(second);
        if (PARTNER.matcher(firstText).find() && PARTNER.matcher(secondText).find()) return true;
        Set<String> shared = parameters(PARTNER_TEXT, firstText);
        shared.retainAll(parameters(PARTNER_TEXT, secondText));
        return !shared.isEmpty() || partnersWith(first, second) && partnersWith(second, first);
    }

    private static boolean partnersWith(Card card, Card other) {
        Set<String> names = parameters(PARTNER_WITH, abilityText(card));
        return names.contains(other.getName().toLowerCase(Locale.ROOT))
                || names.contains("itself") && card.getName().equals(other.getName());
    }

    /** "Choose a Background" on {@code commander}, with {@code background} a legendary Background enchantment (CR 702.124k). */
    private boolean chosenBackground(Card commander, Card background) {
        return eligibleCommander(commander) && CHOOSE_A_BACKGROUND.matcher(abilityText(commander)).find()
                && background.hasType(CardType.ENCHANTMENT) && background.getSubtypes().contains(CardSubtype.BACKGROUND);
    }

    /** "Doctor's companion" on {@code companion}, with {@code doctor} a Time Lord Doctor of no other creature type (CR 702.124m). */
    private static boolean doctorAndCompanion(Card doctor, Card companion) {
        return doctor.hasType(CardType.CREATURE) && companion.hasType(CardType.CREATURE)
                && DOCTORS_COMPANION.matcher(abilityText(companion)).find()
                && !doctor.getKeywords().contains(Keyword.CHANGELING)
                && doctor.getSubtypes().stream().filter(CardSubtype::isCreatureType).collect(java.util.stream.Collectors.toSet())
                .equals(Set.of(CardSubtype.TIME_LORD, CardSubtype.DOCTOR));
    }

    private static Set<String> parameters(Pattern ability, String text) {
        Set<String> parameters = new HashSet<>();
        ability.matcher(text).results().forEach(match -> parameters.add(match.group(1)));
        return parameters;
    }

    public DeckValidation validate(DeckDefinition deck, DeckFormat format) {
        List<String> errors = new ArrayList<>();
        List<Card> all = new ArrayList<>(deck.mainDeck());
        all.addAll(deck.sideboard());
        List<Card> commanders = deck.commanders();
        all.addAll(commanders);
        Set<CardColor> commanderIdentity = new HashSet<>();
        commanders.forEach(commander -> commanderIdentity.addAll(commander.getColorIdentity()));
        commanderIdentity.addAll(deck.commanderColors().values());
        if (deck.mainDeck().size() < 7) errors.add("The main deck needs at least seven cards to draw an opening hand.");
        if (format == DeckFormat.COMMANDER) {
            if (commanders.isEmpty()) errors.add("Select a commander.");
            else if (commanders.size() > 2) errors.add("A deck can't have more than two commanders.");
            else if (commanders.size() == 2) {
                if (!canBeCommandersTogether(commanders.getFirst(), commanders.getLast()))
                    errors.add(commanders.getFirst().getName() + " and " + commanders.getLast().getName()
                            + " can't be your commanders together: no partner ability allows this pair.");
            } else if (!eligibleCommander(commanders.getFirst())) errors.add("The selected card cannot be your commander.");
            // CR 903.4b: the choice is made as the deck is built
            commanders.stream().filter(card -> card.choosesColorAsCommander() && !deck.commanderColors().containsKey(card.getId()))
                    .forEach(card -> errors.add("Choose a color for " + card.getName() + ", your commander."));
            // CR 702.124b, 903.5a: exactly 100 cards, including the commanders
            if (commanders.size() == 2 && deck.mainDeck().size() != 98)
                errors.add("Commander requires 98 main-deck cards plus two commanders.");
            else if (commanders.size() < 2 && deck.mainDeck().size() != 99)
                errors.add("Commander requires 99 main-deck cards plus one commander.");
            if (!deck.sideboard().isEmpty()) errors.add("Commander sideboards are not supported.");
        } else {
            if (!commanders.isEmpty()) errors.add("Only Commander decks may designate a commander.");
            if (format != DeckFormat.CASUAL && deck.mainDeck().size() < 60) errors.add("The main deck must contain at least 60 cards.");
            if (format != DeckFormat.CASUAL && deck.sideboard().size() > 15) errors.add("The sideboard may contain at most 15 cards.");
        }
        Map<String, List<Card>> byName = new LinkedHashMap<>();
        all.forEach(card -> byName.computeIfAbsent(card.getName(), key -> new ArrayList<>()).add(card));
        java.time.Instant oldest = null;
        for (var entry : byName.entrySet()) {
            Card card = entry.getValue().getFirst();
            int limit = copyLimit(card, format == DeckFormat.COMMANDER ? 1 : 4);
            if (format != DeckFormat.CASUAL) {
                String legality = legalities.status(card, format);
                if ("restricted".equals(legality) && format == DeckFormat.VINTAGE) limit = 1;
                else if (!"legal".equals(legality)) errors.add(card.getName() + ": " + legality + " in " + format + ".");
                var date = legalities.snapshot(card).updatedAt();
                if (date != null && (oldest == null || date.isBefore(oldest))) oldest = date;
            }
            if (entry.getValue().size() > limit) errors.add(card.getName() + ": maximum " + limit + " copies across the deck and sideboard.");
            if (card.getType() != null && card.getType().isPlanar()) errors.add(card.getName() + ": planar cards belong in the planar deck.");
            // CR 108.2b: tokens aren't cards, even when a class is registered for a token printing
            if (CardPrintingRegistry.isTokenClass(card.getClass().getSimpleName())) errors.add(card.getName() + ": tokens aren't cards and can't be in a deck.");
            // Forbidden (Can't Quite Recall): the card can't be in any starting deck
            if (FORBIDDEN.matcher(text(card)).find()) errors.add(card.getName() + ": forbidden cards can't be in a starting deck.");
            if (format == DeckFormat.COMMANDER && !commanders.isEmpty()) {
                Set<CardColor> colors = new HashSet<>(card.getColorIdentity());
                if (card.hasType(CardType.LAND)) {
                    for (var pair : Map.of(CardSubtype.PLAINS, CardColor.WHITE, CardSubtype.ISLAND, CardColor.BLUE,
                            CardSubtype.SWAMP, CardColor.BLACK, CardSubtype.MOUNTAIN, CardColor.RED, CardSubtype.FOREST, CardColor.GREEN).entrySet()) {
                        if (card.getSubtypes().contains(pair.getKey())) colors.add(pair.getValue());
                    }
                }
                if (!commanderIdentity.containsAll(colors)) errors.add(card.getName() + ": outside the commander's color identity.");
            }
        }
        return new DeckValidation(errors, oldest == null ? null : oldest.toString());
    }

    private static String text(Card card) { return Objects.toString(card.getCardText(), "").toLowerCase(Locale.ROOT); }
    /** The card's lower-case text without reminder text, for reading its abilities line by line. */
    private static String abilityText(Card card) { return REMINDER_TEXT.matcher(text(card)).replaceAll(""); }
    private static int copyLimit(Card card, int normal) {
        if (card.getSupertypes().contains(CardSupertype.BASIC) || text(card).contains("a deck can have any number of cards named")) return Integer.MAX_VALUE;
        var match = Pattern.compile("a deck can have up to (\\w+) cards named").matcher(text(card));
        if (match.find()) {
            String number = match.group(1);
            try { return Integer.parseInt(number); } catch (NumberFormatException ignored) { }
            return Map.of("two", 2, "three", 3, "four", 4, "five", 5, "six", 6, "seven", 7, "eight", 8, "nine", 9).getOrDefault(number, normal);
        }
        // "Partner with itself": a Commander deck can include two of the card, to be its commanders
        return parameters(PARTNER_WITH, abilityText(card)).contains("itself") ? Math.max(normal, 2) : normal;
    }
}
