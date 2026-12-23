package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.layer.CharacteristicState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/** What a {@link CharacteristicState} answers about grants made outside the layered pass, by timestamp (CR 613.7). */
class CharacteristicStateTimestampTest {

    @Test
    @DisplayName("Losing all abilities removes the grants made before it and keeps the later ones")
    void allAbilitiesLostSplitsGrantsByTimestamp() {
        CharacteristicState state = state();
        state.loseAllAbilities(10);

        assertThat(state.keepsKeywordGrantedAt(Keyword.HASTE, 9)).isFalse();
        assertThat(state.keepsKeywordGrantedAt(Keyword.HASTE, 11)).isTrue();
        assertThat(state.keepsAbilityGrantedAt(9L, true)).isFalse();
        assertThat(state.keepsAbilityGrantedAt(null, false)).isFalse();
        assertThat(state.keepsProtectionGrantedAt(CardColor.RED, 9)).isFalse();
        assertThat(state.keepsProtectionGrantedAt(CardColor.RED, 11)).isTrue();
    }

    @Test
    @DisplayName("Losing all abilities except mana abilities keeps an earlier mana ability only")
    void nonManaAbilitiesLostKeepsManaAbilities() {
        CharacteristicState state = state();
        state.loseAllNonManaAbilities(10);

        assertThat(state.keepsAbilityGrantedAt(9L, true)).isTrue();
        assertThat(state.keepsAbilityGrantedAt(9L, false)).isFalse();
        assertThat(state.keepsAbilityGrantedAt(11L, false)).isTrue();
    }

    @Test
    @DisplayName("Losing one keyword removes the earlier grants of that keyword alone")
    void keywordRemovalSplitsGrantsOfThatKeyword() {
        CharacteristicState state = state();
        state.removeKeyword(Keyword.FLYING, 10);

        assertThat(state.keepsKeywordGrantedAt(Keyword.FLYING, 9)).isFalse();
        assertThat(state.keepsKeywordGrantedAt(Keyword.FLYING, 11)).isTrue();
        assertThat(state.keepsKeywordGrantedAt(Keyword.HASTE, 9)).isTrue();
    }

    @Test
    @DisplayName("A keyword granted after its removal is gained later, but the printed one stays lost")
    void laterGrantDoesNotRestoreThePrintedKeyword() {
        CharacteristicState state = state();
        state.removeKeyword(Keyword.FLYING, 10);
        state.addKeywords(Set.of(Keyword.FLYING), 12);

        assertThat(state.hasKeyword(Keyword.FLYING)).isTrue();
        assertThat(state.gainedKeywordAfter(Keyword.FLYING, 11)).isTrue();
        assertThat(state.gainedKeywordAfter(Keyword.FLYING, 12)).isFalse();
        assertThat(state.isPrintedKeywordRemoved(Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Losing all landwalk abilities removes the landwalk keywords and the earlier grants")
    void landwalkRemovalSplitsGrantsByTimestamp() {
        CharacteristicState state = state();
        state.addKeywords(Set.of(Keyword.SWAMPWALK), 5);
        state.removeLandwalk(10);

        assertThat(state.hasKeyword(Keyword.SWAMPWALK)).isFalse();
        assertThat(state.keepsLandwalkGrantedAt(9L)).isFalse();
        assertThat(state.keepsLandwalkGrantedAt(11L)).isTrue();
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
