package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.cards.b.BlackSunsZenith;
import com.github.laxika.magicalvibes.cards.l.LeechBonder;
import com.github.laxika.magicalvibes.cards.r.RayOfCommand;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.cards.v.VorinclexMonstrousRaider;
import com.github.laxika.magicalvibes.cards.s.SphinxOfTheFinalWord;
import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Skinrender;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuntieOolCursewretch.class, AirElemental.class, Skinrender.class, Shock.class, SphinxOfTheFinalWord.class, VorinclexMonstrousRaider.class,
        BlackSunsZenith.class, LeechBonder.class, RayOfCommand.class, Unsummon.class})
class AuntieOolCursewretchTest extends BaseCardTest {

    @Test
    @DisplayName("Three -1/-1 counters put at once on a creature you control draw one card")
    void drawsOnceWhenCountersArePutOnCreatureYouControl() {
        harness.addToBattlefield(player1, new AuntieOolCursewretch());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new AirElemental());
        harness.setLibrary(player1, List.of(new AirElemental()));
        harness.setHand(player1, List.of(new Skinrender()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(3);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Three -1/-1 counters put at once on an opponent's creature make that opponent lose 1 life")
    void makesOpponentLoseLifeOnceWhenCountersArePutOnTheirCreature() {
        harness.addToBattlefield(player1, new AuntieOolCursewretch());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setHand(player1, List.of(new Skinrender()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Ward counters the spell of an opponent who controls no creature to blight")
    void wardCountersSpellWhenControllerHasNoCreatureToBlight() {
        Permanent auntie = harness.addToBattlefieldAndReturn(player1, new AuntieOolCursewretch());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, auntie.getId());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Shock");
        assertThat(gd.stack).isEmpty();
        assertThat(auntie.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("An opponent can pay the ward by putting two -1/-1 counters on a creature they control")
    void wardCanBePaidByBlightingAControlledCreature() {
        Permanent auntie = harness.addToBattlefieldAndReturn(player1, new AuntieOolCursewretch());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, auntie.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Shock");
        assertThat(creature.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("An opponent with two creatures chooses which of them to blight for the ward")
    void payerChoosesWhichCreatureToBlight() {
        Permanent auntie = harness.addToBattlefieldAndReturn(player1, new AuntieOolCursewretch());
        Permanent spared = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        Permanent blighted = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, auntie.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        PendingInteraction.PermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validIds()).containsExactlyInAnyOrder(spared.getId(), blighted.getId());
        harness.handlePermanentChosen(player2, blighted.getId());
        resolveAllTriggers();

        assertThat(blighted.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(2);
        assertThat(spared.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
        assertThat(auntie.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("You draw a card when the -1/-1 counters kill the creature you control")
    void drawsWhenCountersKillCreatureYouControl() {
        harness.addToBattlefield(player1, new AuntieOolCursewretch());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new Skinrender());
        harness.setLibrary(player1, List.of(new Skinrender()));
        harness.setHand(player1, List.of(new Skinrender()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Skinrender");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("An opponent loses 1 life when the -1/-1 counters kill their creature")
    void opponentLosesLifeWhenCountersKillTheirCreature() {
        harness.addToBattlefield(player1, new AuntieOolCursewretch());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Skinrender());
        harness.setHand(player1, List.of(new Skinrender()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castCreature(player1, 0, target.getId());
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Skinrender");
        harness.assertLife(player2, 19);
        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Ward counters the spell of an opponent who declines to blight")
    void wardCountersSpellWhenOpponentDeclinesToBlight() {
        Permanent auntie = harness.addToBattlefieldAndReturn(player1, new AuntieOolCursewretch());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new Skinrender());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, auntie.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);
        resolveAllTriggers();

        harness.assertInGraveyard(player2, "Shock");
        assertThat(creature.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
        assertThat(auntie.getMarkedDamage()).isZero();
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Ward counters an opponent's triggered ability that targets Auntie Ool when they decline to blight")
    void wardCountersOpponentsAbility() {
        Permanent auntie = harness.addToBattlefieldAndReturn(player1, new AuntieOolCursewretch());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Skinrender()));
        harness.addMana(player2, ManaColor.BLACK, 4);

        harness.castCreature(player2, 0, auntie.getId());
        resolveAllTriggers();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player2, false);
        resolveAllTriggers();

        assertThat(auntie.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertOnBattlefield(player2, "Skinrender");
    }

    @Test
    @DisplayName("Your own ability targeting Auntie Ool doesn't trigger ward, and counters put on her draw a card")
    void countersOnAuntieOolHerselfDraw() {
        Permanent auntie = harness.addToBattlefieldAndReturn(player1, new AuntieOolCursewretch());
        harness.setLibrary(player1, List.of(new AirElemental(), new AirElemental()));
        harness.setHand(player1, List.of(new Skinrender()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castCreature(player1, 0, auntie.getId());
        resolveAllTriggers();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(auntie.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(3);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Counters put on every creature at once trigger once per creature, even when Auntie Ool dies from them")
    void triggersForEachCreatureWhenAllDieTogether() {
        harness.addToBattlefield(player1, new AuntieOolCursewretch());
        harness.addToBattlefield(player1, new AirElemental());
        harness.addToBattlefield(player2, new AirElemental());
        harness.setLibrary(player1, List.of(new AirElemental(), new AirElemental(), new AirElemental(),
                new AirElemental()));
        harness.setHand(player1, List.of(new BlackSunsZenith()));
        harness.addMana(player1, ManaColor.BLACK, 6);

        harness.castSorcery(player1, 0, 4);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Auntie Ool, Cursewretch");
        harness.assertInGraveyard(player1, "Air Elemental");
        harness.assertInGraveyard(player2, "Air Elemental");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("A creature you control entering with two -1/-1 counters draws one card (CR 122.6)")
    void drawsWhenYourCreatureEntersWithCounters() {
        harness.addToBattlefield(player1, new AuntieOolCursewretch());
        harness.setLibrary(player1, List.of(new AirElemental(), new AirElemental(), new AirElemental()));
        harness.setHand(player1, List.of(new LeechBonder()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Leech Bonder");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("An opponent's creature entering with two -1/-1 counters makes that opponent lose 1 life (CR 122.6)")
    void opponentLosesLifeWhenTheirCreatureEntersWithCounters() {
        harness.addToBattlefield(player1, new AuntieOolCursewretch());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new LeechBonder()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castCreature(player2, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Leech Bonder");
        harness.assertLife(player2, 19);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Gaining control of the creature in response draws a card instead of making the opponent lose life")
    void controlIsCheckedAsTheAbilityResolves() {
        Permanent target = putCountersOnOpponentsCreatureLeavingTheTriggerOnTheStack();
        harness.setHand(player1, List.of(new RayOfCommand()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castInstant(player1, 0, target.getId());
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("The last controller of a creature returned to hand in response still loses 1 life (CR 608.2h)")
    void lastControllerLosesLifeWhenCreatureIsReturnedInResponse() {
        Permanent target = putCountersOnOpponentsCreatureLeavingTheTriggerOnTheStack();
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, target.getId());
        resolveAllTriggers();

        harness.assertInHand(player2, "Air Elemental");
        harness.assertLife(player2, 19);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("You draw when you gained control of the creature before it was returned to hand in response (CR 608.2h)")
    void lastControllerIsTheOneItHadAsItLeft() {
        Permanent target = putCountersOnOpponentsCreatureLeavingTheTriggerOnTheStack();
        harness.setHand(player1, List.of(new RayOfCommand(), new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 5);

        harness.castInstant(player1, 0, target.getId());
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId())).contains(target);
        harness.castInstant(player1, 0, target.getId());
        resolveAllTriggers();

        harness.assertInHand(player2, "Air Elemental");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertLife(player2, 20);
    }

    /** Resolves Skinrender's ability on player2's Air Elemental and stops with Auntie Ool's ability on the stack. */
    private Permanent putCountersOnOpponentsCreatureLeavingTheTriggerOnTheStack() {
        harness.addToBattlefield(player1, new AuntieOolCursewretch());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.setLibrary(player1, List.of(new AirElemental(), new AirElemental(), new AirElemental()));
        harness.setHand(player2, List.of());
        harness.setHand(player1, List.of(new Skinrender()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castCreature(player1, 0, target.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(3);
        assertThat(gd.stack).hasSize(1);
        harness.assertLife(player2, 20);
        return target;
    }

    @Test
    @DisplayName("The counters blighted to pay the ward trigger Auntie Ool: the payer controls the creature, so loses 1 life")
    void blightedCountersTriggerAuntieOol() {
        Permanent auntie = harness.addToBattlefieldAndReturn(player1, new AuntieOolCursewretch());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, auntie.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        assertThat(creature.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(19);
        assertThat(auntie.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Ward asks for the blight even when the spell can't be countered, and paying it puts the counters (owner's decision, CR 118.12a)")
    void wardAsksWhenTheSpellCantBeCountered() {
        Permanent auntie = harness.addToBattlefieldAndReturn(player1, new AuntieOolCursewretch());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.addToBattlefield(player2, new SphinxOfTheFinalWord());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, auntie.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player2, true);
        harness.handlePermanentChosen(player2, creature.getId());
        resolveAllTriggers();

        assertThat(creature.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(2);
        assertThat(auntie.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("A paid blight keeps the spell from being countered even when fewer counters were put (Vorinclex halves them, CR 118.12)")
    void paidBlightIsPaidThoughFewerCountersArePut() {
        Permanent auntie = harness.addToBattlefieldAndReturn(player1, new AuntieOolCursewretch());
        harness.addToBattlefield(player1, new VorinclexMonstrousRaider());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new AirElemental());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, auntie.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        assertThat(creature.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(auntie.getMarkedDamage()).isEqualTo(2);
    }
}
