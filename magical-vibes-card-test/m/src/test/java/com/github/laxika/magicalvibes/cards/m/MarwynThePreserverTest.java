package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({MarwynThePreserver.class, Forest.class, GrizzlyBears.class, Shock.class})
class MarwynThePreserverTest extends BaseCardTest {

    @Test
    @DisplayName("Lands you control have hexproof, but not your creatures or opponents' lands")
    void grantsHexproofToYourLandsOnly() {
        harness.addToBattlefield(player1, new MarwynThePreserver());
        Permanent ownLand = harness.addToBattlefieldAndReturn(player1, new Forest());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponentLand = harness.addToBattlefieldAndReturn(player2, new Forest());

        assertThat(gqs.hasKeyword(gd, ownLand, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, bears, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentLand, Keyword.HEXPROOF)).isFalse();
    }

    @Test
    @DisplayName("Returns target land card from your graveyard to your hand")
    void returnsLandToHand() {
        harness.addToBattlefield(player1, new MarwynThePreserver());
        Card forest = new Forest();
        harness.setGraveyard(player1, List.of(forest));
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(forest.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(forest);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(forest);
    }

    @Test
    @DisplayName("Cannot target a nonland card in your graveyard")
    void rejectsNonlandTarget() {
        harness.addToBattlefield(player1, new MarwynThePreserver());
        Card shock = new Shock();
        harness.setGraveyard(player1, List.of(shock));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(shock.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a land card in an opponent's graveyard")
    void rejectsOpponentGraveyardTarget() {
        harness.addToBattlefield(player1, new MarwynThePreserver());
        Card forest = new Forest();
        harness.setGraveyard(player2, List.of(forest));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.activateAbilityWithGraveyardTargets(player1, 0, 0, List.of(forest.getId())))
                .isInstanceOf(IllegalStateException.class);
    }
}
