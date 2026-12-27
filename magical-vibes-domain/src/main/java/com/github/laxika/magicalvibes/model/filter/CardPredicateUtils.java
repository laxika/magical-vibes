package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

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
            return p.supertype().getDisplayName().toLowerCase();
        }
        if (predicate instanceof CardColorPredicate p) {
            return p.color().name().toLowerCase();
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
        if (predicate instanceof CardManaValueGreaterThanSourceManaValuePredicate) {
            return "card with mana value greater than this card's mana value";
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
        if (predicate instanceof CardPutIntoGraveyardThisTurnPredicate) {
            return "card put into a graveyard this turn";
        }
        if (predicate instanceof CardSharesCardTypeWithCardsPredicate) {
            return "card that shares a card type with that card";
        }
        if (predicate instanceof CardMilledThisTurnPredicate) {
            return "card milled this turn";
        }
        if (predicate instanceof CardPutIntoGraveyardFromLibraryThisTurnPredicate) {
            return "card put into a graveyard from a library this turn";
        }
        if (predicate instanceof CardPutIntoExileFromGraveyardThisTurnPredicate) {
            return "card put into exile from a graveyard this turn";
        }
        if (predicate instanceof CardPutIntoGraveyardFromNonBattlefieldThisTurnPredicate) {
            return "card put into a graveyard from a non-battlefield zone this turn";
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
        if (predicate instanceof CardHasGreatestManaValueAmongCardsPredicate) {
            return "card with the greatest mana value among those cards";
        }
        if (predicate instanceof CardNotPredicate p && p.predicate() instanceof CardSharesNameWithPermanentsPredicate) {
            return "card with a different name";
        }
        if (predicate instanceof CardNotPredicate p) {
            String inner = describeFilter(p.predicate());
            if (inner.endsWith(" card")) {
                return "non-" + inner;
            }
            return "not " + inner;
        }
        if (predicate instanceof CardAllOfPredicate p) {
            // Render supertype adjectives ("basic", "legendary", "snow") first so a composed
            // predicate reads naturally, e.g. CardAllOf(LAND, BASIC) → "basic land card".
            List<CardPredicate> ordered = new ArrayList<>(p.predicates());
            ordered.sort(Comparator.comparingInt(sub -> sub instanceof CardSupertypePredicate ? 0 : 1));
            List<String> parts = new ArrayList<>();
            for (CardPredicate sub : ordered) {
                parts.add(describeFilter(sub));
            }
            // Merge type/subtype "X card" adjectives: strip trailing " card" from every part that
            // ends in " card" except the last such part, so ["Myr card","creature card"] reads
            // "Myr creature card" (not "Myr card creature card"). Parts like "card with mana value 1
            // or less" (no " card" suffix) and bare adjectives ("basic", "green") are untouched.
            int lastCardIdx = -1;
            for (int i = 0; i < parts.size(); i++) {
                if (parts.get(i).endsWith(" card")) {
                    lastCardIdx = i;
                }
            }
            for (int i = 0; i < parts.size(); i++) {
                if (i != lastCardIdx && parts.get(i).endsWith(" card")) {
                    parts.set(i, parts.get(i).substring(0, parts.get(i).length() - " card".length()));
                }
            }
            // "creature card" + "card with infect" → "creature card with infect"
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.size(); i++) {
                String part = parts.get(i);
                if (i > 0 && (part.startsWith("card with ") || part.startsWith("card named "))) {
                    sb.append(part.substring("card".length()));
                } else if (i > 0) {
                    sb.append(" ").append(part);
                } else {
                    sb.append(part);
                }
            }
            return sb.toString();
        }
        if (predicate instanceof CardAnyOfPredicate p) {
            List<String> parts = new ArrayList<>();
            for (CardPredicate sub : p.predicates()) {
                parts.add(describeFilter(sub));
            }
            // "artifact card or creature card" → "artifact or creature card"
            if (parts.size() >= 2 && parts.stream().allMatch(part -> part.endsWith(" card"))) {
                List<String> stripped = parts.stream()
                        .map(part -> part.substring(0, part.length() - " card".length()))
                        .toList();
                return String.join(" or ", stripped) + " card";
            }
            return String.join(" or ", parts);
        }
        return "card";
    }

    private static String describePermanentFilter(PermanentPredicate predicate) {
        if (predicate instanceof PermanentHasSubtypePredicate p) {
            return p.subtype().getDisplayName().toLowerCase();
        }
        return "matching";
    }
}
