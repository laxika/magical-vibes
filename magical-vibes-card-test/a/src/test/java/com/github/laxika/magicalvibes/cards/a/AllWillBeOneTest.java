package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BlightMamba;
import com.github.laxika.magicalvibes.cards.b.BlightbellyRat;
import com.github.laxika.magicalvibes.cards.e.EvolvingAdaptive;
import com.github.laxika.magicalvibes.cards.e.ExperimentalAugury;
import com.github.laxika.magicalvibes.cards.j.JaceThePerfectedMind;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HistoryOfBenalia;
import com.github.laxika.magicalvibes.cards.p.PrologueToPhyresis;
import com.github.laxika.magicalvibes.cards.s.ScarscaleRitual;
import com.github.laxika.magicalvibes.cards.w.WhirlerVirtuoso;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AllWillBeOne.class, PrologueToPhyresis.class, EvolvingAdaptive.class,
        ArchfiendOfTheDross.class, JaceThePerfectedMind.class, ExperimentalAugury.class,
        WhirlerVirtuoso.class, GrizzlyBears.class, ScarscaleRitual.class, BlightbellyRat.class,
        BlightMamba.class, HistoryOfBenalia.class})
class AllWillBeOneTest extends BaseCardTest {

    @Test
    @DisplayName("Two creatures with toxic dealing combat damage together trigger it once for all the poison counters")
    void simultaneousToxicDamageTriggersOnce() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        addCreatureReady(player1, new BlightbellyRat());
        addCreatureReady(player1, new BlightbellyRat());

        declareAttackers(player1, List.of(1, 2));
        resolveCombat();

        assertThat(gd.playerPoisonCounters.get(player2.getId())).isEqualTo(2);
        harness.assertLife(player2, 16);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction()).isNull();
        resolveAllTriggers();

        harness.assertLife(player2, 14);
    }

    @Test
    @DisplayName("Triggers when your creature with infect puts -1/-1 counters on a creature with combat damage")
    void triggersForInfectCombatDamageToCreature() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        addCreatureReady(player1, new BlightMamba());
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(List.of(1));
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
        resolveCombat();

        assertThat(blocker.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Two creatures with infect damaging one creature together trigger it once for all the -1/-1 counters")
    void simultaneousInfectDamageToOneCreatureTriggersOnce() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        Permanent firstMamba = addCreatureReady(player1, new BlightMamba());
        Permanent secondMamba = addCreatureReady(player1, new BlightMamba());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackersAndPrepareBlockers(player2, List.of(0));
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(1, 0), new BlockerAssignment(2, 0)));
        resolveCombat(player2);
        harness.handleCombatDamageAssigned(player2, 0, Map.of(firstMamba.getId(), 1, secondMamba.getId(), 1));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction()).isNull();
        resolveAllTriggers();

        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Triggers for the lore counter a Saga you control enters with")
    void triggersForSagaEnteringWithLoreCounter() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        harness.setHand(player1, List.of(new HistoryOfBenalia()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castEnchantment(player1, 0);
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "History of Benalia").getCounterCount(CounterType.LORE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Triggers for the lore counter you put on your Saga as your precombat main phase begins")
    void triggersForSagaTurnBasedLoreCounter() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new HistoryOfBenalia());
        saga.setCounterCount(CounterType.LORE, 1);

        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DRAW);
        harness.passUntil(TurnStep.PRECOMBAT_MAIN);

        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(2);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        resolveAllTriggers();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Triggers once when you put a counter on a creature to pay a spell's additional cost")
    void triggersOnceForCounterPutAsSpellCost() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new ScarscaleRitual()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castSorceryWithSacrifice(player1, 0, bears.getId());

        assertThat(bears.getCounterCount(CounterType.MINUS_ONE_MINUS_ONE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).filteredOn(entry -> entry.getCard().getName().equals("All Will Be One")).hasSize(1);
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
    }

    @Test
    void dealsDamageWhenAnOpponentGetsPoisonCounter() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        harness.setHand(player1, List.of(new PrologueToPhyresis()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerPoisonCounters.getOrDefault(player2.getId(), 0)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);

        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
    }

    @Test
    void dealsDamageEqualToCountersPlacedOnEntry() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        harness.setHand(player1, List.of(new ArchfiendOfTheDross()));
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 16);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void canDamageAnOpponentsCreature() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        Permanent creature = harness.addToBattlefieldAndReturn(player2, new ArchfiendOfTheDross());
        harness.setHand(player1, List.of(new PrologueToPhyresis()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0);
        harness.handlePermanentChosen(player1, creature.getId());
        harness.passBothPriorities();

        assertThat(creature.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player2, 20);
    }

    @Test
    void canDamageAnOpponentsPlaneswalker() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        Permanent jace = harness.addToBattlefieldAndReturn(player2, new JaceThePerfectedMind());
        jace.setCounterCount(CounterType.LOYALTY, 5);
        harness.setHand(player1, List.of(new PrologueToPhyresis()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0);
        harness.handlePermanentChosen(player1, jace.getId());
        harness.passBothPriorities();

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(4);
        harness.assertLife(player2, 20);
    }

    @Test
    void cannotTargetItsControllerOrItsControllersCreature() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        Permanent creature = harness.addToBattlefieldAndReturn(player1, new ArchfiendOfTheDross());
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceThePerfectedMind());
        jace.setCounterCount(CounterType.LOYALTY, 5);
        harness.setHand(player1, List.of(new PrologueToPhyresis()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0);

        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handlePermanentChosen(player1, jace.getId()))
                .isInstanceOf(IllegalStateException.class);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 19);
    }

    @Test
    void doesNotTriggerWhenOpponentPutsCounters() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        harness.setHand(player2, List.of(new PrologueToPhyresis()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player2, 0);

        assertThat(gd.playerPoisonCounters.get(player1.getId())).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    void triggersWhenAddingLoyaltyToPayAnActivationCost() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        Permanent jace = harness.addToBattlefieldAndReturn(player1, new JaceThePerfectedMind());
        jace.setCounterCount(CounterType.LOYALTY, 5);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.activateAbilityWithMultiTargets(player1, 1, 0, List.of());

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(6);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.assertLife(player2, 19);
        harness.passBothPriorities();
    }

    @Test
    void dealsDamageForStartingLoyaltyCounters() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        harness.setHand(player1, List.of(new JaceThePerfectedMind()));
        harness.addMana(player1, ManaColor.BLUE, 4);

        harness.castPlaneswalker(player1, 0);
        harness.passBothPriorities();
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 15);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void proliferatingTwoPermanentsCreatesSeparateTriggers() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        Permanent adaptive = harness.addToBattlefieldAndReturn(player1, new EvolvingAdaptive());
        adaptive.setCounterCount(CounterType.OIL, 1);
        Permanent archfiend = harness.addToBattlefieldAndReturn(player2, new ArchfiendOfTheDross());
        archfiend.setCounterCount(CounterType.OIL, 4);
        PrologueToPhyresis topCard = new PrologueToPhyresis();
        harness.setLibrary(player1, List.of(topCard, new PrologueToPhyresis()));
        harness.setHand(player1, List.of(new ExperimentalAugury()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(topCard.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(adaptive.getId(), archfiend.getId()));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handlePermanentChosen(player1, archfiend.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        assertThat(archfiend.getMarkedDamage()).isEqualTo(1);
        assertThat(adaptive.getCounterCount(CounterType.OIL)).isEqualTo(2);
        assertThat(archfiend.getCounterCount(CounterType.OIL)).isEqualTo(5);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void proliferatingTwoCounterKindsOnOnePermanentCreatesOneTwoDamageTrigger() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        Permanent adaptive = harness.addToBattlefieldAndReturn(player1, new EvolvingAdaptive());
        adaptive.setCounterCount(CounterType.OIL, 1);
        adaptive.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        PrologueToPhyresis topCard = new PrologueToPhyresis();
        harness.setLibrary(player1, List.of(topCard, new PrologueToPhyresis()));
        harness.setHand(player1, List.of(new ExperimentalAugury()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.castAndResolveInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(topCard.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(adaptive.getId()));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(adaptive.getCounterCount(CounterType.OIL)).isEqualTo(2);
        assertThat(adaptive.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        harness.assertLife(player2, 18);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Proliferating two kinds of counters on one player triggers it once with their total")
    void proliferatingTwoKindsOnAPlayerTriggersOnce() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        gd.playerPoisonCounters.put(player2.getId(), 1);
        gd.playerRadCounters.put(player2.getId(), 1);
        castExperimentalAuguryProliferating(player2.getId());

        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        resolveAllTriggers();

        assertThat(gd.playerPoisonCounters.get(player2.getId())).isEqualTo(2);
        assertThat(gd.playerRadCounters.get(player2.getId())).isEqualTo(2);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Proliferating a Saga triggers the chapter ability it reaches")
    void proliferatingASagaTriggersItsChapter() {
        Permanent saga = harness.addToBattlefieldAndReturn(player1, new HistoryOfBenalia());
        saga.setCounterCount(CounterType.LORE, 1);
        castExperimentalAuguryProliferating(saga.getId());
        resolveAllTriggers();

        assertThat(saga.getCounterCount(CounterType.LORE)).isEqualTo(2);
        assertThat(findPermanents(player1, "Knight")).hasSize(1);
    }

    private void castExperimentalAuguryProliferating(UUID chosenId) {
        PrologueToPhyresis topCard = new PrologueToPhyresis();
        harness.setLibrary(player1, List.of(topCard, new PrologueToPhyresis()));
        harness.setHand(player1, List.of(new ExperimentalAugury()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0);
        harness.handleMultipleCardsChosen(player1, List.of(topCard.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(chosenId));
    }

    @Test
    @DisplayName("Getting energy is putting counters on yourself, so it deals that much damage")
    void dealsDamageWhenYouGetEnergy() {
        harness.addToBattlefield(player1, new AllWillBeOne());
        harness.setHand(player1, List.of(new WhirlerVirtuoso()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerEnergyCounters.getOrDefault(player1.getId(), 0)).isEqualTo(3);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
    }
}
