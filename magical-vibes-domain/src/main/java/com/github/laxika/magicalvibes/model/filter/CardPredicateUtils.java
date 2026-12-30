package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public final class CardPredicateUtils {

    private CardPredicateUtils() {
    }

    /**
     * A predicate matching basic land cards (a land card with the Basic supertype), composed from
     * existing predicates so no new dispatch handling is required in {@code PredicateEvaluationService}
     * or {@link #describeFilter}. Describes as "basic land card".
     */
    public static CardPredicate basicLand() {
        return new CardAllOfPredicate(List.of(
                new CardSupertypePredicate(CardSupertype.BASIC),
                new CardTypePredicate(CardType.LAND)));
    }

    /** A basic land card of the given type ("a basic Forest card"). Describes as "basic Forest card". */
    public static CardPredicate basicLand(CardSubtype basicLandType) {
        return new CardAllOfPredicate(List.of(
                new CardSupertypePredicate(CardSupertype.BASIC),
                new CardSubtypePredicate(basicLandType)));
    }

    /** A predicate matching instant and sorcery cards. Describes as "instant or sorcery card". */
    public static CardPredicate instantOrSorcery() {
        return new CardAnyOfPredicate(List.of(
                new CardTypePredicate(CardType.INSTANT),
                new CardTypePredicate(CardType.SORCERY)));
    }

    /**
     * A predicate matching instant and sorcery cards with mana value {@code maxManaValue} or less ("an instant or
     * sorcery spell with mana value 2 or less").
     */
    public static CardPredicate instantOrSorceryWithManaValueAtMost(int maxManaValue) {
        return new CardAllOfPredicate(List.of(instantOrSorcery(), new CardMaxManaValuePredicate(maxManaValue)));
    }

    public static String describeFilter(CardPredicate predicate) {
        if (predicate == null) return "card";
        if (predicate instanceof CardTruePredicate) {
            return "card";
        }
        if (predicate instanceof CardTypePredicate p) {
            return p.cardType().name().toLowerCase() + " card";
        }
        if (predicate instanceof CardSubtypePredicate p) {
            return p.subtype().getDisplayName() + " card";
        }
        if (predicate instanceof CardHasSourceChosenSubtypePredicate p) {
            return p.creatureOnly() ? "creature card of the chosen type" : "card of the chosen type";
        }
        if (predicate instanceof CardSharesCreatureTypeWithSourcePredicate) {
            return "card sharing a creature type with this creature";
        }
        if (predicate instanceof CardSharesColorWithControlledPermanentPredicate) {
            return "card sharing a color with a permanent you control";
        }
        if (predicate instanceof CardSharesCreatureTypeWithCommanderPredicate) {
            return "creature card sharing a creature type with your commander";
        }
        if (predicate instanceof CardSharesCreatureTypeWithLibraryCreaturePredicate) {
            return "creature card sharing a creature type with a creature card in your library";
        }
        if (predicate instanceof CardHasSourceChosenColorPredicate) {
            return "card of the chosen color";
        }
        if (predicate instanceof CardHasSourceChosenNamePredicate
                || predicate instanceof CardHasNameChosenThisResolutionPredicate) {
            return "card with the chosen name";
        }
        if (predicate instanceof CardSharesNameWithCardExiledWithSourcePredicate) {
            return "card with the same name as a card exiled with this permanent";
        }
        if (predicate instanceof CardKeywordPredicate p) {
            return "card with " + p.keyword().name().toLowerCase().replace('_', ' ');
        }
        if (predicate instanceof CardHasAwakenPredicate) {
            return "card with awaken";
        }
        if (predicate instanceof CardDoesNotShareNameWithControlledRoomPredicate) {
            return "card that doesn't share a name with an unlocked door of a Room you control";
        }
        if (predicate instanceof CardHasNoAbilitiesPredicate) {
            return "card with no abilities";
        }
        if (predicate instanceof CardDoesNotShareLandTypeWithControlledLandPredicate) {
            return "card with no shared land type";
        }
        if (predicate instanceof CardHasManaAbilityPredicate) {
            return "card with a mana ability";
        }
        if (predicate instanceof CardHasKickerPredicate) {
            return "card with kicker";
        }
        if (predicate instanceof CardIsAuraPredicate) {
            return "Aura card";
        }
        if (predicate instanceof CardIsAuraEnchantCreaturePredicate) {
            return "Aura card with enchant creature";
        }
        if (predicate instanceof CardIsColorlessPredicate) {
            return "colorless card";
        }
        if (predicate instanceof CardIsDoubleFacedPredicate) {
            return "double-faced card";
        }
        if (predicate instanceof CardIsPermanentPredicate) {
            return "permanent card";
        }
        if (predicate instanceof CardHasFlashbackPredicate) {
            return "card with flashback";
        }
        if (predicate instanceof CardHasUnearthPredicate) {
            return "card with unearth";
        }
        if (predicate instanceof CardHasXInManaCostPredicate) {
            return "card with {X} in its mana cost";
        }
        if (predicate instanceof CardHasAdventurePredicate) {
            return "card with Adventure";
        }
        if (predicate instanceof CardHasDisturbPredicate) {
            return "card with disturb";
        }
        if (predicate instanceof CardIsHistoricPredicate) {
            return "historic card";
        }
        if (predicate instanceof CardSupertypePredicate p) {
            return p.supertype().getDisplayName().toLowerCase() + " card";
        }
        if (predicate instanceof CardColorPredicate p) {
            return p.color().name().toLowerCase() + " card";
        }
        if (predicate instanceof CardHasColorManaSymbolPredicate p) {
            return "card with a " + p.color().name().toLowerCase() + " mana symbol";
        }
        if (predicate instanceof CardHasHybridManaPredicate) {
            return "card with hybrid mana in its mana cost";
        }
        if (predicate instanceof CardIsMulticoloredPredicate) {
            return "multicolored card";
        }
        if (predicate instanceof CardHasExactlyTwoColorsPredicate) {
            return "card that's exactly two colors";
        }
        if (predicate instanceof CardHasExactlyNColorsPredicate p) {
            return "card that's exactly " + p.colorCount() + " colors";
        }
        if (predicate instanceof CardManaValueEqualsXPredicate) {
            return "card with mana value X";
        }
        if (predicate instanceof CardManaValueAtMostSourcePowerPredicate) {
            return "card with mana value at most this creature's power";
        }
        if (predicate instanceof CardManaValueEqualsSourceIntensityPredicate) {
            return "card with mana value equal to this card's intensity";
        }
        if (predicate instanceof CardManaValueGreaterThanControllerHandSizePredicate) {
            return "card with mana value greater than the number of cards in your hand";
        }
        if (predicate instanceof CardManaValueEqualsControllerHandSizePredicate) {
            return "card with mana value equal to the number of cards in your hand";
        }
        if (predicate instanceof CardManaValueAtMostSourceCountersPredicate) {
            return "card with mana value at most this permanent's counters";
        }
        if (predicate instanceof CardManaValueLessThanSourcePowerPredicate) {
            return "card with mana value less than this creature's power";
        }
        if (predicate instanceof CardManaValueEqualsSourceCountersPredicate) {
            return "card with mana value equal to this permanent's counters";
        }
        if (predicate instanceof CardManaValueLessThanSourceCountersPredicate) {
            return "card with mana value less than this permanent's counters";
        }
        if (predicate instanceof CardManaValueAtMostPermanentCardsInControllerGraveyardPredicate) {
            return "card with mana value at most the number of permanent cards in your graveyard";
        }
        if (predicate instanceof CardManaValueAtMostControlledLandsPredicate) {
            return "card with mana value at most the number of lands you control";
        }
        if (predicate instanceof CardManaValueAtMostControlledCountPredicate p) {
            return "card with mana value at most the number of matching permanents you control ("
                    + describePermanentFilter(p.countFilter()) + ")";
        }
        if (predicate instanceof CardManaValueLessThanSourceLoyaltyPredicate) {
            return "card with mana value less than this planeswalker's loyalty";
        }
        if (predicate instanceof CardManaValueParityPredicate p) {
            return "card with " + p.parity().name().toLowerCase() + " mana value";
        }
        if (predicate instanceof CardMaxManaValuePredicate p) {
            return "card with mana value " + p.maxManaValue() + " or less";
        }
        if (predicate instanceof CardGenericManaCostAtMostPredicate p) {
            return "card with mana cost {" + p.maxGenericCost() + "} or less made only of generic mana";
        }
        if (predicate instanceof CardMaxManaValueXPredicate) {
            return "card with mana value X or less";
        }
        if (predicate instanceof CardManaValueEqualsXPredicate) {
            return "card with mana value X";
        }
        if (predicate instanceof CardManaValueLessThanXPredicate) {
            return "card with mana value less than X";
        }
        if (predicate instanceof CardManaValueEqualsTriggeringSpellPredicate) {
            return "card with that spell's mana value";
        }
        if (predicate instanceof CardSharesColorWithSpellPredicate) {
            return "card that shares a color with that spell";
        }
        if (predicate instanceof CardManaValueEqualsEventValuePredicate) {
            return "card with mana value equal to the event's value";
        }
        if (predicate instanceof CardManaValueAtMostEventValuePredicate) {
            return "card with mana value less than or equal to the event's value";
        }
        if (predicate instanceof CardMinManaValuePredicate p) {
            return "card with mana value " + p.minManaValue() + " or greater";
        }
        if (predicate instanceof CardPowerAtMostPredicate p) {
            return "card with power " + p.maxPower() + " or less";
        }
        if (predicate instanceof CardPowerAtMostXPredicate) {
            return "card with power X or less";
        }
        if (predicate instanceof CardPowerAtMostSourcePowerPredicate) {
            return "card with power at most this creature's power";
        }
        if (predicate instanceof CardPowerLessThanSourcePowerPredicate) {
            return "card with power less than this creature's power";
        }
        if (predicate instanceof CardManaValueAtMostSourcePowerPredicate) {
            return "card with mana value less than or equal to this creature's power";
        }
        if (predicate instanceof CardToughnessLessThanSourceToughnessPredicate) {
            return "card with toughness less than this creature's toughness";
        }
        if (predicate instanceof CardToughnessAtMostPredicate p) {
            return "card with toughness " + p.maxToughness() + " or less";
        }
        if (predicate instanceof CardNamedPredicate p) {
            return "card named " + p.cardName();
        }
        if (predicate instanceof CardSharesCardTypeWithCardsPredicate) {
            return "card that shares a card type with that card";
        }
        if (predicate instanceof CardPutIntoGraveyardPredicate p) {
            return p.description();
        }
        if (predicate instanceof CardPutIntoExileFromGraveyardThisTurnPredicate) {
            return "card put into exile from a graveyard this turn";
        }
        if (predicate instanceof CardCouldEnchantPredicate) {
            return "Aura card that could enchant it";
        }
        if (predicate instanceof CardSharesNameWithPermanentsPredicate) {
            return "card with the same name as one of those permanents";
        }
        if (predicate instanceof CardSharesCardTypeWithPermanentsPredicate) {
            return "card that shares a card type with that permanent";
        }
        if (predicate instanceof CardSharesColorWithPermanentsPredicate) {
            return "card that shares a color with that permanent";
        }
        if (predicate instanceof CardSharesCreatureTypeWithPermanentsPredicate) {
            return "card that shares a creature type with that creature";
        }
        if (predicate instanceof CardSharesNameWithCardsPredicate) {
            return "card with the same name as that card";
        }
        if (predicate instanceof CardIsAmongCardsPredicate) {
            return "that card";
        }
        if (predicate instanceof CardStatAmountPredicate p) {
            return "card with a " + switch (p.comparison()) {
                case LESS_THAN, AT_MOST -> "low enough ";
                case EXACTLY -> "fitting ";
                case AT_LEAST, GREATER_THAN -> "high enough ";
            } + p.stat().words();
        }
        if (predicate instanceof CardHasGreatestAmongCardsPredicate p) {
            return "card with the greatest " + p.stat().words() + " among those cards";
        }
        if (predicate instanceof CardNotPredicate p && p.predicate() instanceof CardSharesNameWithPermanentsPredicate) {
            return "card with a different name";
        }
        if (predicate instanceof CardNotPredicate p) {
            if (p.predicate() instanceof CardAnyOfPredicate any) {
                return describeFilter(new CardAllOfPredicate(any.predicates().stream()
                        .<CardPredicate>map(CardNotPredicate::new).toList()));
            }
            String inner = describeFilter(p.predicate());
            if (endsWithNoun(inner)) {
                return "non-" + inner;
            }
            return inner.startsWith("card with ") ? "card without " + inner.substring("card with ".length())
                    : "card that isn't a " + inner;
        }
        if (predicate instanceof CardAllOfPredicate p) {
            // "card" is said once: the words before it in each part come first, in their usual order, and what follows it
            // ("card with infect") after it.
            StringBuilder adjectives = new StringBuilder();
            StringBuilder qualities = new StringBuilder();
            p.predicates().stream().sorted(Comparator.comparingInt(CardPredicateUtils::adjectiveOrder)).forEach(part -> {
                String text = describeFilter(part);
                int noun = text.startsWith("card") ? 0 : text.indexOf(" card") + 1;
                if (part instanceof CardAnyOfPredicate && text.indexOf("card", noun + 1) >= 0) {
                    qualities.append(" that is ").append(text);
                } else {
                    adjectives.append(text, 0, noun);
                    qualities.append(text.substring(noun + "card".length()));
                }
            });
            return adjectives + "card" + qualities;
        }
        if (predicate instanceof CardAnyOfPredicate p) {
            List<String> parts = p.predicates().stream().map(CardPredicateUtils::describeFilter).toList();
            if (parts.stream().allMatch(CardPredicateUtils::endsWithNoun)) {
                // "artifact card or creature card" is an "artifact or creature card".
                return oneOf(parts.stream().map(part -> part.substring(0, part.length() - " card".length())).toList())
                        + " card";
            }
            return parts.stream().allMatch(part -> part.startsWith("card "))
                    ? "card " + oneOf(parts.stream().map(part -> part.substring("card ".length())).toList())
                    : oneOf(parts);
        }
        return "card";
    }

    /** The amounts {@code filter} compares a card with ("with mana value less than or equal to [amount]"). */
    public static Stream<DynamicAmount> amountsOf(CardPredicate filter) {
        return switch (filter) {
            case CardStatAmountPredicate compared -> Stream.of(compared.amount());
            case CardColorCountEqualsAmountPredicate equal -> Stream.of(equal.amount());
            case CardAllOfPredicate all -> all.predicates().stream().flatMap(CardPredicateUtils::amountsOf);
            case CardAnyOfPredicate any -> any.predicates().stream().flatMap(CardPredicateUtils::amountsOf);
            case CardNotPredicate not -> amountsOf(not.predicate());
            case null, default -> Stream.empty();
        };
    }

    /** Whether {@code description} is words before "card" alone: "black creature card", not "card with that card's name". */
    private static boolean endsWithNoun(String description) {
        return description.endsWith(" card") && !description.startsWith("card ");
    }

    /** Where the words for {@code predicate} stand before "card": "legendary black Human creature card". */
    private static int adjectiveOrder(CardPredicate predicate) {
        return switch (predicate) {
            case CardSupertypePredicate ignored -> 0;
            case CardNotPredicate not -> Math.min(adjectiveOrder(not.predicate()), 2);
            case CardAnyOfPredicate any -> any.predicates().stream().mapToInt(CardPredicateUtils::adjectiveOrder).max()
                    .orElse(1);
            case CardSubtypePredicate ignored -> 2;
            case CardIsAuraPredicate ignored -> 2;
            case CardTypePredicate ignored -> 3;
            case CardIsPermanentPredicate ignored -> 3;
            default -> 1;
        };
    }

    /** "A", "A or B", "A, B, or C". */
    private static String oneOf(List<String> parts) {
        int last = parts.size() - 1;
        return last < 1 ? String.join("", parts)
                : String.join(", ", parts.subList(0, last)) + (last > 1 ? ", or " : " or ") + parts.get(last);
    }

    private static String describePermanentFilter(PermanentPredicate predicate) {
        if (predicate instanceof PermanentHasSubtypePredicate p) {
            return p.subtype().getDisplayName().toLowerCase();
        }
        return "matching";
    }
}
