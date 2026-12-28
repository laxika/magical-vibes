package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CityOnFire.class, GrizzlyBears.class, SerraAngel.class, Shock.class})
class CityOnFireTest extends BaseCardTest {

    @Test
    @DisplayName("Triples damage from a controlled spell to a player")
    void triplesControlledSpellDamageToPlayer() {
        harness.addToBattlefield(player1, new CityOnFire());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player2, 20);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Triples damage from a controlled spell to a permanent")
    void triplesControlledSpellDamageToPermanent() {
        harness.addToBattlefield(player1, new CityOnFire());
        harness.addToBattlefield(player2, new SerraAngel());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        UUID serraId = harness.getPermanentId(player2, "Serra Angel");
        harness.castAndResolveInstant(player1, 0, serraId);

        harness.assertInGraveyard(player2, "Serra Angel");
    }

    @Test
    @DisplayName("Triples controlled combat damage")
    void triplesControlledCombatDamage() {
        harness.addToBattlefield(player1, new CityOnFire());
        Permanent bear = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        bear.setSummoningSick(false);
        harness.setLife(player2, 20);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.beginAttackerDeclarationInput();
        gs.declareAttackers(gd, player1, List.of(1), null, null);

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(14);
    }

    @Test
    @DisplayName("Does not amplify an opponent's damage")
    void doesNotAmplifyOpponentsDamage() {
        harness.addToBattlefield(player1, new CityOnFire());
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.setLife(player1, 20);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.clearPriorityPassed();
        harness.castAndResolveInstant(player2, 0, player1.getId());

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Convoke pays the generic cost with summoning-sick creatures")
    void castsWithConvoke() {
        List<Permanent> creatures = java.util.stream.IntStream.range(0, 5)
                .mapToObj(i -> harness.addToBattlefieldAndReturn(player1, new GrizzlyBears()))
                .toList();
        harness.setHand(player1, List.of(new CityOnFire()));
        harness.addMana(player1, ManaColor.RED, 3);

        gs.playCard(gd, player1, CastRequest.forCard(0)
                .convokeCreatureIds(creatures.stream().map(Permanent::getId).toList()).build());

        assertThat(creatures).allMatch(Permanent::isTapped);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "City on Fire");
    }

    @Test
    @DisplayName("Two copies multiply damage by nine")
    void multipleCopiesMultiplyDamage() {
        harness.addToBattlefield(player1, new CityOnFire());
        harness.addToBattlefield(player1, new CityOnFire());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player2, 20);

        harness.castAndResolveInstant(player1, 0, player2.getId());

        harness.assertLife(player2, 2);
    }

    @Test
    @DisplayName("Also triples damage to the source controller")
    void triplesDamageToController() {
        harness.addToBattlefield(player1, new CityOnFire());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.setLife(player1, 20);

        harness.castAndResolveInstant(player1, 0, player1.getId());

        harness.assertLife(player1, 14);
    }
}
