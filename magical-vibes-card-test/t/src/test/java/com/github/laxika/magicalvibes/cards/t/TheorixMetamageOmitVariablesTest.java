package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.v.OmitVariables;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TheorixMetamageOmitVariables.class, OmitVariables.class, GrizzlyBears.class})
class TheorixMetamageOmitVariablesTest extends BaseCardTest {

    @Test
    @DisplayName("Enters prepared with a castable Omit Variables copy in exile")
    void entersPrepared() {
        Permanent metamage = castMetamage();

        assertThat(metamage.isPrepared()).isTrue();
        UUID copyId = metamage.getPreparedSpellCardId();
        assertThat(copyId).isNotNull();
        assertThat(gd.findExiledCard(copyId)).isNotNull();
    }

    @Test
    @DisplayName("Casting the prepared Omit Variables copy mills three cards and unprepares the creature")
    void preparedCopyMillsThree() {
        Permanent metamage = castMetamage();
        harness.setLibrary(player1, cards(5));
        harness.setGraveyard(player1, List.of());
        UUID copyId = metamage.getPreparedSpellCardId();

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castFromExile(player1, copyId);
        harness.passBothPriorities();

        assertThat(metamage.isPrepared()).isFalse();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(3);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Gets +1/+0 and flying with seven or more cards in its controller's graveyard")
    void thresholdBoost() {
        Permanent metamage = castMetamage();
        harness.setGraveyard(player1, cards(7));

        assertThat(gqs.getEffectivePower(gd, metamage)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, metamage)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, metamage, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Has no bonus with six cards in graveyard or with seven in the opponent's graveyard")
    void noBoostBelowThreshold() {
        Permanent metamage = castMetamage();
        harness.setGraveyard(player1, cards(6));
        harness.setGraveyard(player2, cards(7));

        assertThat(gqs.getEffectivePower(gd, metamage)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, metamage)).isEqualTo(3);
        assertThat(gqs.hasKeyword(gd, metamage, Keyword.FLYING)).isFalse();
    }

    private List<Card> cards(int n) {
        List<Card> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(new GrizzlyBears());
        }
        return list;
    }

    private Permanent castMetamage() {
        harness.forceActivePlayer(player1);
        harness.withAutoStop(TurnStep.PRECOMBAT_MAIN, () -> {
            harness.castFromHand(player1, new TheorixMetamageOmitVariables(), "{2}{U}");
            harness.passBothPriorities();
            resolveAllTriggers();
        });
        return findPermanent(player1, "Theorix Metamage");
    }
}
