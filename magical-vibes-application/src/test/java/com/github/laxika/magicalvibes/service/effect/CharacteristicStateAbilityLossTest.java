package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CantHaveOrGainKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** What a {@link CharacteristicState} keeps of the grants made before and after a removal in layer 6. */
class CharacteristicStateAbilityLossTest {

    @Test
    @DisplayName("Losing all abilities removes the grants made before it and keeps the later ones")
    void allAbilitiesLostKeepsLaterGrants() {
        CharacteristicState state = state();
        state.addKeywords(Set.of(Keyword.HASTE));
        state.addProtectionColors(Set.of(CardColor.RED));
        state.loseAllAbilities(10);
        assertThat(state.getKeywords()).isEmpty();
        assertThat(state.getProtectionColors()).isEmpty();

        state.addKeywords(Set.of(Keyword.HASTE));
        state.addProtectionColors(Set.of(CardColor.RED));
        assertThat(state.getKeywords()).containsExactly(Keyword.HASTE);
        assertThat(state.getProtectionColors()).containsExactly(CardColor.RED);
    }

    @Test
    @DisplayName("Losing all abilities except mana abilities keeps an earlier mana ability only")
    void nonManaAbilitiesLostKeepsManaAbilities() {
        ActivatedAbility mana = ManaAbilities.tapFor(ManaColor.GREEN);
        ActivatedAbility draw = new ActivatedAbility(true, null, List.of(new DrawCardEffect(1)), "{T}: Draw a card.");
        CharacteristicState state = state();
        state.addActivatedAbility(mana);
        state.addActivatedAbility(draw);
        state.loseAllNonManaAbilities(10);
        assertThat(state.getGrantedActivatedAbilities()).containsExactly(mana);

        state.addActivatedAbility(draw);
        assertThat(state.getGrantedActivatedAbilities()).containsExactly(mana, draw);
    }

    @Test
    @DisplayName("A keyword granted after its removal is there again, but the printed one stays lost")
    void laterGrantDoesNotRestoreThePrintedKeyword() {
        CharacteristicState state = state();
        state.snapshotSeededCharacteristics();
        state.addKeywords(Set.of(Keyword.FLYING, Keyword.HASTE));
        state.removeKeyword(Keyword.FLYING);
        assertThat(state.getKeywords()).containsExactly(Keyword.HASTE);

        state.addKeywords(Set.of(Keyword.FLYING));

        assertThat(state.hasKeyword(Keyword.FLYING)).isTrue();
        assertThat(state.isPrintedKeywordRemoved(Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Losing all landwalk abilities removes the landwalk keywords given before")
    void landwalkRemovalTakesEarlierGrants() {
        CharacteristicState state = state();
        state.addKeywords(Set.of(Keyword.SWAMPWALK));
        state.removeLandwalk();
        assertThat(state.hasKeyword(Keyword.SWAMPWALK)).isFalse();

        state.addKeywords(Set.of(Keyword.SWAMPWALK));
        assertThat(state.hasKeyword(Keyword.SWAMPWALK)).isTrue();
    }

    @Test
    @DisplayName("A permanent that can't be turned face up says so in a copy of its state too")
    void copyKeepsTheFaceUpPrevention() {
        CharacteristicState state = state();
        state.setTurnFaceUpPrevented(true);

        assertThat(new CharacteristicState(state).isTurnFaceUpPrevented()).isTrue();
    }

    @Test
    @DisplayName("Losing all abilities doesn't lift a restriction on having a keyword")
    void keywordRestrictionSurvivesAbilityLoss() {
        CharacteristicState state = state();
        state.addStaticEffect(new CantHaveOrGainKeywordEffect(Keyword.FLYING));
        state.loseAllAbilities(10);
        state.addKeywords(Set.of(Keyword.FLYING, Keyword.HASTE));

        assertThat(state.hasKeyword(Keyword.FLYING)).isFalse();
        assertThat(state.hasKeyword(Keyword.HASTE)).isTrue();
        assertThat(state.isPrintedKeywordRemoved(Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Losing hexproof removes hexproof from a quality, which a later grant can give again")
    void losingHexproofRemovesItsVariants() {
        TargetingRestrictionEffect fromMonocolored = TargetingRestrictionEffect.hexproofFromMonocolored();
        CharacteristicState state = state();
        state.addStaticEffect(fromMonocolored);
        state.removeKeyword(Keyword.HEXPROOF);
        assertThat(state.getGrantedStaticEffects()).doesNotContain(fromMonocolored);

        state.addStaticEffect(fromMonocolored);
        assertThat(state.getGrantedStaticEffects()).contains(fromMonocolored);
    }

    @Test
    @DisplayName("A permanent that can't have hexproof can't gain hexproof from a quality")
    void restrictionOnHexproofCoversItsVariants() {
        TargetingRestrictionEffect fromRed = TargetingRestrictionEffect.hexproofFromColors(Set.of(CardColor.RED));
        CharacteristicState state = state();
        state.addStaticEffect(fromRed);
        state.addStaticEffect(new CantHaveOrGainKeywordEffect(Keyword.HEXPROOF));
        state.addStaticEffect(fromRed);

        assertThat(state.getGrantedStaticEffects()).doesNotContain(fromRed);
    }

    private static CharacteristicState state() {
        Card card = new Card();
        card.setName("Probe");
        card.setType(CardType.CREATURE);
        card.setPower(2);
        card.setToughness(2);
        return new CharacteristicState(card, new Permanent(card));
    }
}
