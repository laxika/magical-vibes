package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.j.JaceBeleren;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EllieBrickMaster.class, GrizzlyBears.class, GiantGrowth.class, JaceBeleren.class})
class EllieBrickMasterTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking an opponent creates a tapped and attacking Cordyceps Infected token")
    void attackingAnOpponentCreatesTokenForAttackingPlayer() {
        addCreatureReady(player1, new EllieBrickMaster());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        declareAttackers(List.of(0));
        resolveAllTriggers();

        List<Permanent> tokens = findPermanents(player1, "Cordyceps Infected").stream()
                .filter(permanent -> permanent.getCard().isToken())
                .toList();
        assertThat(tokens).singleElement().satisfies(token -> {
            assertThat(token.getCard().getPower()).isEqualTo(1);
            assertThat(token.getCard().getToughness()).isEqualTo(1);
            assertThat(token.getCard().getColor()).isEqualTo(CardColor.BLACK);
            assertThat(token.getCard().getSubtypes())
                    .containsExactlyInAnyOrder(CardSubtype.FUNGUS, CardSubtype.ZOMBIE);
            assertThat(token.isTapped()).isTrue();
            assertThat(token.isAttacking()).isTrue();
            assertThat(token.getAttackTarget()).isEqualTo(player2.getId());
        });
    }

    @Test
    @DisplayName("Attacking Ellie does not create a token")
    void attackingEllieDoesNotCreateToken() {
        addCreatureReady(player1, new EllieBrickMaster());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player2, List.of(0));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Cordyceps Infected")).isEmpty();
        assertThat(findPermanents(player2, "Cordyceps Infected")).isEmpty();
    }

    @Test
    @DisplayName("Ellie need not attack for another creature's attack to create a token")
    void anotherCreatureAttackingCreatesToken() {
        harness.addToBattlefield(player1, new EllieBrickMaster());
        addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Cordyceps Infected")).singleElement().satisfies(token -> {
            assertThat(token.isTapped()).isTrue();
            assertThat(token.isAttacking()).isTrue();
            assertThat(token.getAttackTarget()).isEqualTo(player2.getId());
        });
        assertThat(findPermanents(player2, "Cordyceps Infected")).isEmpty();
    }

    @Test
    @DisplayName("Multiple creatures attacking the same opponent create only one token")
    void multipleAttackersCreateOneToken() {
        addCreatureReady(player1, new EllieBrickMaster());
        addCreatureReady(player1, new GrizzlyBears());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(0, 1));
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Cordyceps Infected")).hasSize(1);
    }

    @Test
    @DisplayName("Declaring no attackers creates no token")
    void noAttackersCreateNoToken() {
        addCreatureReady(player1, new EllieBrickMaster());

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of());
            resolveAllTriggers();
        });

        assertThat(findPermanents(player1, "Cordyceps Infected")).isEmpty();
        assertThat(findPermanents(player2, "Cordyceps Infected")).isEmpty();
    }

    @Test
    @DisplayName("The token attacks that opponent, not a planeswalker they control, with no choice (CR 508.4)")
    void tokenAttacksThatOpponentNotTheirPlaneswalker() {
        harness.addToBattlefield(player1, new EllieBrickMaster());
        addCreatureReady(player1, new GrizzlyBears());
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, 3);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            declareAttackers(List.of(1));
            resolveAllTriggers();
        });

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(findPermanents(player1, "Cordyceps Infected")).singleElement().satisfies(token -> {
            assertThat(token.isAttacking()).isTrue();
            assertThat(token.getAttackTarget()).isEqualTo(player2.getId());
        });
    }
}
