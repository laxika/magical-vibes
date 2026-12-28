package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CastRequest;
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

@CardUsed({StarnheimUnleashed.class})
class StarnheimUnleashedTest extends BaseCardTest {

    @Test
    @DisplayName("Normal casting creates one 4/4 Angel Warrior with flying and vigilance")
    void normalCastingCreatesOneAngelWarrior() {
        harness.setHand(player1, List.of(new StarnheimUnleashed()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertAngelWarriors(1);
    }

    @Test
    @DisplayName("Casting a foretold spell creates X Angel Warriors")
    void foretoldCastingCreatesXAngelWarriors() {
        StarnheimUnleashed card = new StarnheimUnleashed();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);

        gd.turnNumber++;
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.ensurePriority(player1);
        gs.playCardFromExile(gd, player1, CastRequest.forCard(card.getId()).xValue(2).build());
        harness.passBothPriorities();

        assertAngelWarriors(2);
    }

    @Test
    @DisplayName("A foretold spell cast with X equal to zero creates no tokens")
    void foretoldCastingWithZeroCreatesNoTokens() {
        StarnheimUnleashed card = new StarnheimUnleashed();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);

        gd.turnNumber++;
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castFromExile(player1, card.getId());
        harness.passBothPriorities();

        assertAngelWarriors(0);
    }

    @Test
    @DisplayName("A foretold card cannot be cast on the turn it was foretold")
    void cannotCastOnForetellTurn() {
        StarnheimUnleashed card = new StarnheimUnleashed();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.castFromExile(player1, card.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertAngelWarriors(0);
    }

    @Test
    @DisplayName("Both X symbols in the foretell cost must be paid")
    void foretellCostRequiresTwiceXGenericMana() {
        StarnheimUnleashed card = new StarnheimUnleashed();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);
        gd.turnNumber++;
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.ensurePriority(player1);

        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, CastRequest.forCard(card.getId()).xValue(2).build()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        assertAngelWarriors(0);
    }

    @Test
    @DisplayName("Casting with foretell for X equal to one creates exactly one token")
    void foretoldCastingWithOneCreatesOneToken() {
        StarnheimUnleashed card = new StarnheimUnleashed();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.foretell(player1, 0);
        gd.turnNumber++;
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.ensurePriority(player1);
        gs.playCardFromExile(gd, player1, CastRequest.forCard(card.getId()).xValue(1).build());
        harness.passBothPriorities();

        assertAngelWarriors(1);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
    }

    private void assertAngelWarriors(int expectedCount) {
        List<Permanent> tokens = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().isToken()
                        && permanent.getCard().getName().equals("Angel Warrior"))
                .toList();

        assertThat(tokens).hasSize(expectedCount);
        for (Permanent token : tokens) {
            assertThat(token.getCard().getColor()).isEqualTo(CardColor.WHITE);
            assertThat(token.getCard().getSubtypes())
                    .containsExactlyInAnyOrder(CardSubtype.ANGEL, CardSubtype.WARRIOR);
            assertThat(gqs.getEffectivePower(gd, token)).isEqualTo(4);
            assertThat(gqs.getEffectiveToughness(gd, token)).isEqualTo(4);
            assertThat(gqs.hasKeyword(gd, token, Keyword.FLYING)).isTrue();
            assertThat(gqs.hasKeyword(gd, token, Keyword.VIGILANCE)).isTrue();
        }
    }
}
