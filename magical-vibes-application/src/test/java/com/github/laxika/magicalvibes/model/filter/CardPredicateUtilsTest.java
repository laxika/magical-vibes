package com.github.laxika.magicalvibes.model.filter;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.github.laxika.magicalvibes.model.filter.CardPredicateUtils.describeFilter;
import static org.assertj.core.api.Assertions.assertThat;

class CardPredicateUtilsTest {

    private static final CardPredicate CREATURE = new CardTypePredicate(CardType.CREATURE);
    private static final CardPredicate ARTIFACT = new CardTypePredicate(CardType.ARTIFACT);
    private static final CardPredicate LAND = new CardTypePredicate(CardType.LAND);
    private static final CardPredicate CHEAP = new CardMaxManaValuePredicate(2);

    @Test
    @DisplayName("Every card is a card, and one quality is said before it or after it")
    void oneQuality() {
        assertThat(describeFilter(null)).isEqualTo("card");
        assertThat(describeFilter(CREATURE)).isEqualTo("creature card");
        assertThat(describeFilter(new CardColorPredicate(CardColor.BLACK))).isEqualTo("black card");
        assertThat(describeFilter(new CardSupertypePredicate(CardSupertype.LEGENDARY))).isEqualTo("legendary card");
        assertThat(describeFilter(CHEAP)).isEqualTo("card with mana value 2 or less");
    }

    @Test
    @DisplayName("Supertype, color and subtype come before the card type, however the filter lists them")
    void wordsInTheirUsualOrder() {
        assertThat(describeFilter(all(CREATURE, subtype(CardSubtype.ZOMBIE), new CardColorPredicate(CardColor.BLACK),
                new CardSupertypePredicate(CardSupertype.LEGENDARY)))).isEqualTo("legendary black Zombie creature card");
        assertThat(describeFilter(all(new CardIsPermanentPredicate(), new CardNotPredicate(LAND))))
                .isEqualTo("non-land permanent card");
        assertThat(describeFilter(all(ARTIFACT, CREATURE))).isEqualTo("artifact creature card");
    }

    @Test
    @DisplayName("A basic land card is named by its land type, a named card by its name after its card type")
    void basicLandTypesAndNames() {
        assertThat(describeFilter(CardPredicateUtils.basicLand(CardSubtype.FOREST))).isEqualTo("basic Forest card");
        assertThat(describeFilter(all(CREATURE, new CardNamedPredicate("Squadron Hawk"))))
                .isEqualTo("creature card named Squadron Hawk");
    }

    @Test
    @DisplayName("A subtype alone, a keyword of two words and an Aura are described in their own words")
    void singleQualitiesInTheirOwnWords() {
        assertThat(describeFilter(subtype(CardSubtype.ZOMBIE))).isEqualTo("Zombie card");
        assertThat(describeFilter(new CardKeywordPredicate(Keyword.FIRST_STRIKE))).isEqualTo("card with first strike");
        assertThat(describeFilter(new CardIsAuraPredicate())).isEqualTo("Aura card");
        assertThat(describeFilter(new CardAnyOfPredicate(List.of(CREATURE, new CardIsAuraPredicate()))))
                .isEqualTo("creature or Aura card");
    }

    @Test
    @DisplayName("What follows the card follows it once, whatever the filter lists first")
    void qualitiesFollowTheCard() {
        assertThat(describeFilter(all(CHEAP, CREATURE, new CardKeywordPredicate(Keyword.FLYING))))
                .isEqualTo("creature card with mana value 2 or less with flying");
        assertThat(describeFilter(all(new CardColorPredicate(CardColor.RED), CHEAP)))
                .isEqualTo("red card with mana value 2 or less");
        assertThat(describeFilter(all(CREATURE, CardPutIntoGraveyardPredicate.thisTurn())))
                .isEqualTo("creature card put into a graveyard this turn");
    }

    @Test
    @DisplayName("Alternatives are a list with commas and one \"or\", before the card type if they are subtypes")
    void alternatives() {
        CardPredicate party = new CardAnyOfPredicate(List.of(subtype(CardSubtype.CLERIC), subtype(CardSubtype.ROGUE),
                subtype(CardSubtype.WARRIOR), subtype(CardSubtype.WIZARD)));

        assertThat(describeFilter(all(CREATURE, party)))
                .isEqualTo("Cleric, Rogue, Warrior, or Wizard creature card");
        assertThat(describeFilter(new CardAnyOfPredicate(List.of(ARTIFACT, CREATURE))))
                .isEqualTo("artifact or creature card");
        assertThat(describeFilter(new CardAnyOfPredicate(List.of(CHEAP, new CardKeywordPredicate(Keyword.FLYING)))))
                .isEqualTo("card with mana value 2 or less or with flying");
        assertThat(describeFilter(all(CREATURE, new CardAnyOfPredicate(List.of(ARTIFACT, CHEAP)))))
                .isEqualTo("creature card that is artifact card or card with mana value 2 or less");
    }

    @Test
    @DisplayName("Neither of two is each of them denied, and a quality after the card is denied there")
    void neitherOfTwo() {
        assertThat(describeFilter(new CardNotPredicate(new CardAnyOfPredicate(List.of(CREATURE, LAND)))))
                .isEqualTo("non-creature non-land card");
        assertThat(describeFilter(all(CREATURE, new CardNotPredicate(new CardKeywordPredicate(Keyword.FLYING)))))
                .isEqualTo("creature card without flying");
    }

    private static CardPredicate all(CardPredicate... predicates) {
        return new CardAllOfPredicate(List.of(predicates));
    }

    private static CardPredicate subtype(CardSubtype subtype) {
        return new CardSubtypePredicate(subtype);
    }
}
