package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LilianaVess;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({KioraOfSaltAndSand.class, LilianaVess.class, GrizzlyBears.class})
class KioraOfSaltAndSandTest extends BaseCardTest {

    @Test
    @DisplayName("After a loyalty activation, attacking untaps the target attacker and makes it unblockable")
    void attackAfterLoyaltyActivationUntapsAndMakesUnblockable() {
        harness.addToBattlefield(player1, new KioraOfSaltAndSand());
        harness.addToBattlefield(player1, new LilianaVess());
        harness.setHand(player2, List.of());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 1, 0, null, player2.getId());
        harness.passBothPriorities();

        declareAttackers(player1, List.of(2));
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.validIds()).containsExactly(bears.getId());
        harness.handlePermanentChosen(player1, bears.getId());
        resolveAllTriggers();

        assertThat(bears.isTapped()).isFalse();
        assertThat(gqs.hasCantBeBlocked(gd, bears)).isTrue();
    }

    @Test
    @DisplayName("Without a loyalty activation this turn, attacking doesn't trigger")
    void noTriggerWithoutLoyaltyActivation() {
        harness.addToBattlefield(player1, new KioraOfSaltAndSand());
        harness.addToBattlefield(player1, new LilianaVess());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(player1, List.of(2));

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(bears.isTapped()).isTrue();
        assertThat(gqs.hasCantBeBlocked(gd, bears)).isFalse();
    }

    @Test
    @DisplayName("Planeswalkers you control gain −8: create an 8/8 Leviathan token with hexproof")
    void grantedMinusEightCreatesLeviathan() {
        harness.addToBattlefield(player1, new KioraOfSaltAndSand());
        harness.addToBattlefield(player1, new LilianaVess());
        Permanent liliana = gd.playerBattlefields.get(player1.getId()).get(1);
        liliana.setCounterCount(CounterType.LOYALTY, 9);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.activateAbility(player1, 1, 3, null, null);
        harness.passBothPriorities();

        assertThat(liliana.getCounterCount(CounterType.LOYALTY)).isEqualTo(1);
        List<Permanent> leviathans = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().isToken() && "Leviathan".equals(p.getCard().getName()))
                .toList();
        assertThat(leviathans).singleElement().satisfies(t -> {
            assertThat(gqs.getEffectivePower(gd, t)).isEqualTo(8);
            assertThat(gqs.getEffectiveToughness(gd, t)).isEqualTo(8);
            assertThat(gqs.hasKeyword(gd, t, Keyword.HEXPROOF)).isTrue();
        });
    }

    @Test
    @DisplayName("An opponent's planeswalker doesn't gain the −8 ability")
    void opponentPlaneswalkerLacksGrant() {
        harness.addToBattlefield(player1, new KioraOfSaltAndSand());
        harness.addToBattlefield(player2, new LilianaVess());
        liliana(player2).setCounterCount(CounterType.LOYALTY, 9);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        assertThatThrownBy(() -> harness.activateAbility(player2, 0, 3, null, null));
        assertThat(liliana(player2).getCounterCount(CounterType.LOYALTY)).isEqualTo(9);
    }

    private Permanent liliana(com.github.laxika.magicalvibes.model.Player player) {
        return gd.playerBattlefields.get(player.getId()).stream()
                .filter(p -> "Liliana Vess".equals(p.getCard().getName()))
                .findFirst().orElseThrow();
    }
}
