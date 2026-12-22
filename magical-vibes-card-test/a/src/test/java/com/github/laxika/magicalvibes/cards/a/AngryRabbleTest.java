package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.Blaze;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.s.Shock;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AngryRabble.class, AirElemental.class, Blaze.class, GrizzlyBears.class, HillGiant.class, Shock.class})
class AngryRabbleTest extends BaseCardTest {

    @Test
    @DisplayName("Casting a spell with mana value 5 deals 1 damage to the opponent")
    void highManaValueSpellDealsDamageToEachOpponent() {
        harness.addToBattlefield(player1, new AngryRabble());
        harness.setHand(player1, List.of(new AirElemental()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        int opponentLife = gd.getLife(player2.getId());

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLife - 1);
    }

    @Test
    @DisplayName("Casting a spell with mana value 2 deals no damage")
    void spellWithManaValueLessThanFourDoesNotDealDamage() {
        harness.addToBattlefield(player1, new AngryRabble());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        int opponentLife = gd.getLife(player2.getId());

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(opponentLife);
    }

    @Test
    @DisplayName("An X spell whose chosen X makes its mana value 4 triggers the damage")
    void spellWithChosenXReachingManaValueFourTriggers() {
        harness.addToBattlefield(player1, new AngryRabble());
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 4);
        int opponentLife = gd.getLife(player2.getId());

        harness.castSorcery(player1, 0, 3, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, opponentLife - 1);
        resolveAllTriggers();
        harness.assertLife(player2, opponentLife - 4);
    }

    @Test
    @DisplayName("An X spell whose chosen X makes its mana value 3 does not trigger the damage")
    void spellWithChosenXBelowManaValueFourDoesNotTrigger() {
        harness.addToBattlefield(player1, new AngryRabble());
        harness.setHand(player1, List.of(new Blaze()));
        harness.addMana(player1, ManaColor.RED, 3);
        int opponentLife = gd.getLife(player2.getId());

        harness.castSorcery(player1, 0, 2, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player2, opponentLife - 2);
    }

    @Test
    @DisplayName("The trigger still deals damage after Angry Rabble dies in response")
    void triggerDealsDamageAfterSourceDies() {
        Permanent rabble = harness.addToBattlefieldAndReturn(player1, new AngryRabble());
        harness.setHand(player1, List.of(new HillGiant(), new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        int opponentLife = gd.getLife(player2.getId());

        harness.castCreature(player1, 0);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, rabble.getId());

        harness.assertInGraveyard(player1, "Angry Rabble");
        harness.assertLife(player2, opponentLife);
        resolveAllTriggers();
        harness.assertLife(player2, opponentLife - 1);
    }

    @Test
    @DisplayName("The activated ability puts two +1/+1 counters on Angry Rabble")
    void activatedAbilityPutsTwoPlusOnePlusOneCountersOnAngryRabble() {
        Permanent rabble = addCreatureReady(player1, new AngryRabble());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(rabble.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A spell with mana value exactly 4 triggers, and the damage resolves before the spell")
    void spellWithManaValueExactlyFourTriggersBeforeSpellResolves() {
        harness.addToBattlefield(player1, new AngryRabble());
        harness.setHand(player1, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        int controllerLife = gd.getLife(player1.getId());
        int opponentLife = gd.getLife(player2.getId());

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player1, controllerLife);
        harness.assertLife(player2, opponentLife - 1);
        harness.assertNotOnBattlefield(player1, "Hill Giant");
        resolveAllTriggers();
        harness.assertOnBattlefield(player1, "Hill Giant");
    }

    @Test
    @DisplayName("An opponent casting a spell with mana value 4 does not trigger the damage")
    void opponentsHighManaValueSpellDoesNotTrigger() {
        harness.addToBattlefield(player1, new AngryRabble());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player2, List.of(new HillGiant()));
        harness.addMana(player2, ManaColor.RED, 1);
        harness.addMana(player2, ManaColor.COLORLESS, 3);
        int controllerLife = gd.getLife(player1.getId());
        int opponentLife = gd.getLife(player2.getId());

        harness.castCreature(player2, 0);
        resolveAllTriggers();

        harness.assertLife(player1, controllerLife);
        harness.assertLife(player2, opponentLife);
        harness.assertOnBattlefield(player2, "Hill Giant");
    }

    @Test
    @DisplayName("The activated ability can be used repeatedly while Angry Rabble is tapped and summoning sick")
    void activatedAbilityCanBeRepeatedWhileTappedAndSummoningSick() {
        Permanent rabble = harness.addToBattlefieldAndReturn(player1, new AngryRabble());
        rabble.tap();
        rabble.setSummoningSick(true);
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 10);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(rabble.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(rabble.isTapped()).isTrue();
    }

    @Test
    @DisplayName("The activated ability cannot be used during combat")
    void activatedAbilityCannotBeUsedDuringCombat() {
        harness.addToBattlefield(player1, new AngryRabble());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The activated ability cannot be used during an opponent's main phase")
    void activatedAbilityCannotBeUsedDuringOpponentsMainPhase() {
        harness.addToBattlefield(player1, new AngryRabble());
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 5);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.ensurePriority(player1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("The activated ability cannot be used while a spell is on the stack")
    void activatedAbilityCannotBeUsedWithNonemptyStack() {
        harness.addToBattlefield(player1, new AngryRabble());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 6);
        harness.castCreature(player1, 0);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);
        resolveAllTriggers();
    }
}
