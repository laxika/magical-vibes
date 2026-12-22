package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BurstOfStrength;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RenataCalledToTheHunt;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AntManColonyCommander.class, BurstOfStrength.class, GrizzlyBears.class, RenataCalledToTheHunt.class})
class AntManColonyCommanderTest extends BaseCardTest {

    @Test
    @DisplayName("Paying for the attack trigger puts a counter on an opponent's creature and creates an Insect")
    void payingAttackTriggerCountersAnOpponentCreatureAndCreatesAnInsect() {
        addCreatureReady(player1, new AntManColonyCommander());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        resolveAttackTrigger(target, true);

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(countPermanents(player1, "Insect")).isEqualTo(1);
    }

    @Test
    @DisplayName("Paying for the attack trigger can put the counter on Ant-Man and creates an Insect")
    void payingAttackTriggerCanCounterAntManAndCreateAnInsect() {
        Permanent antMan = addCreatureReady(player1, new AntManColonyCommander());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        resolveAttackTrigger(antMan, true);

        assertThat(antMan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(countPermanents(player1, "Insect")).isEqualTo(1);
    }

    @Test
    @DisplayName("Without mana to pay {1}, the attack trigger puts no counter and creates no Insect")
    void decliningAttackTriggerDoesNotCounterOrCreateAnInsect() {
        addCreatureReady(player1, new AntManColonyCommander());
        Permanent target = addCreatureReady(player2, new GrizzlyBears());

        resolveAttackTrigger(target, false);

        assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(countPermanents(player1, "Insect")).isZero();
    }

    @Test
    @DisplayName("Putting counters on creatures several times in one turn creates only one Insect")
    void createsOnlyOneInsectFromMultipleCounterPlacementsInOneTurn() {
        addCreatureReady(player1, new AntManColonyCommander());
        Permanent firstTarget = addCreatureReady(player1, new GrizzlyBears());
        Permanent secondTarget = addCreatureReady(player1, new GrizzlyBears());

        putCounterOn(firstTarget);
        putCounterOn(secondTarget);

        assertThat(firstTarget.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(secondTarget.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(countPermanents(player1, "Insect")).isEqualTo(1);
    }

    @Test
    @DisplayName("A counter an opponent puts on Ant-Man creates no Insect and doesn't use up the turn's trigger")
    void opponentsCounterOnAntManDoesNotCreateAnInsectOrUseHisTrigger() {
        Permanent antMan = addCreatureReady(player1, new AntManColonyCommander());
        harness.setHand(player2, List.of(new BurstOfStrength()));
        harness.addMana(player2, ManaColor.GREEN, 1);

        harness.castAndResolveInstant(player2, 0, antMan.getId());
        resolveAllTriggers();

        assertThat(antMan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(countPermanents(player1, "Insect")).isZero();

        putCounterOn(antMan);

        assertThat(antMan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(countPermanents(player1, "Insect")).isEqualTo(1);
    }

    @Test
    @DisplayName("Counters on Ant-Man and then on another creature share the once-each-turn limit")
    void counterOnSelfAndThenAnotherCreatureSharesTheOncePerTurnLimit() {
        Permanent antMan = addCreatureReady(player1, new AntManColonyCommander());
        Permanent other = addCreatureReady(player2, new GrizzlyBears());

        putCounterOn(antMan);
        putCounterOn(other);

        assertThat(antMan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(countPermanents(player1, "Insect")).isEqualTo(1);
    }

    @Test
    @DisplayName("A counter you put on an opponent's creature creates an Insect")
    void yourCounterOnOpponentsCreatureCreatesAnInsect() {
        addCreatureReady(player1, new AntManColonyCommander());
        Permanent other = addCreatureReady(player2, new GrizzlyBears());

        putCounterOn(other);

        assertThat(other.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(countPermanents(player1, "Insect")).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining to pay {1} with mana available puts no counter and creates no Insect")
    void decliningAffordablePaymentDoesNothing() {
        Permanent antMan = addCreatureReady(player1, new AntManColonyCommander());
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(antMan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(countPermanents(player1, "Insect")).isZero();
    }

    @Test
    @DisplayName("The Insect ability can trigger again on the next turn")
    void insectAbilityTriggersAgainNextTurn() {
        Permanent antMan = addCreatureReady(player1, new AntManColonyCommander());
        putCounterOn(antMan);
        assertThat(countPermanents(player1, "Insect")).isEqualTo(1);

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);
        putCounterOn(antMan);

        assertThat(antMan.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(countPermanents(player1, "Insect")).isEqualTo(2);
    }

    @Test
    @DisplayName("Another creature entering with a +1/+1 counter creates one Insect, whose own entry counter creates no more")
    void anotherCreatureEnteringWithCounterCreatesOneInsect() {
        addCreatureReady(player1, new AntManColonyCommander());
        addCreatureReady(player1, new RenataCalledToTheHunt());

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Grizzly Bears").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE))
                .isEqualTo(1);
        assertThat(countPermanents(player1, "Insect")).isEqualTo(1);
        assertThat(findPermanent(player1, "Insect").getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Ant-Man entering with a +1/+1 counter triggers his own Insect ability")
    void antManEnteringWithCounterCreatesAnInsect() {
        addCreatureReady(player1, new RenataCalledToTheHunt());

        harness.castFromHand(player1, new AntManColonyCommander(), "{1}{G}{U}");
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Ant-Man, Colony Commander")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(countPermanents(player1, "Insect")).isEqualTo(1);
    }

    private void resolveAttackTrigger(Permanent target, boolean pay) {
        declareAttackers(player1, List.of(0));
        resolveAllTriggers();
        if (pay) {
            assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        } else {
            // Without {1}, there is no way to pay and nothing is asked (CR 118.3, 608.2d).
            assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        }
        if (pay) {
            harness.handleMayAbilityChosen(player1, true);
        }
        if (pay) {
            harness.handlePermanentChosen(player1, target.getId());
            assertThat(target.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        }
        resolveAllTriggers();
    }

    private void putCounterOn(Permanent target) {
        harness.setHand(player1, List.of(new BurstOfStrength()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
        resolveAllTriggers();
    }
}
