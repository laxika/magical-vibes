package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.w.WindingConstrictor;
import com.github.laxika.magicalvibes.cards.d.DoublingSeason;
import com.github.laxika.magicalvibes.cards.c.ContainmentPriest;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.cards.h.HardenedScales;
import com.github.laxika.magicalvibes.cards.c.CorpsejackMenace;
import com.github.laxika.magicalvibes.cards.r.RenataCalledToTheHunt;
import com.github.laxika.magicalvibes.cards.a.Aetherjacket;
import com.github.laxika.magicalvibes.cards.a.AttunedHunter;
import com.github.laxika.magicalvibes.cards.b.BrightfieldMustang;
import com.github.laxika.magicalvibes.cards.c.ClamorousIronclad;
import com.github.laxika.magicalvibes.cards.t.ThunderousVelocipede;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({PushTheLimit.class, BrightfieldMustang.class, ClamorousIronclad.class, Aetherjacket.class,
        ThunderousVelocipede.class, RenataCalledToTheHunt.class, CorpsejackMenace.class, HardenedScales.class,
        AttunedHunter.class, ContainmentPriest.class, DoublingSeason.class, WindingConstrictor.class})
class PushTheLimitTest extends BaseCardTest {

    @Test
    @DisplayName("Returns Mounts and Vehicles and sacrifices them at the next end step")
    void returnsMountsAndVehiclesAndSacrificesThemAtNextEndStep() {
        harness.setGraveyard(player1, List.of(new BrightfieldMustang(), new ClamorousIronclad(), new Aetherjacket()));
        harness.setHand(player1, List.of(new PushTheLimit()));
        harness.addMana(player1, ManaColor.RED, 7);

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.assertOnBattlefield(player1, "Brightfield Mustang");
        harness.assertOnBattlefield(player1, "Clamorous Ironclad");
        harness.assertInGraveyard(player1, "Aetherjacket");

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.CLEANUP);

        harness.assertInGraveyard(player1, "Brightfield Mustang");
        harness.assertInGraveyard(player1, "Clamorous Ironclad");
        harness.assertNotOnBattlefield(player1, "Brightfield Mustang");
        harness.assertNotOnBattlefield(player1, "Clamorous Ironclad");
    }

    @Test
    @DisplayName("Makes own Vehicles creatures and gives own creatures haste until end of turn")
    void animatesOwnVehiclesAndGivesOwnCreaturesHasteUntilEndOfTurn() {
        Permanent ownVehicle = harness.addToBattlefieldAndReturn(player1, new ClamorousIronclad());
        Permanent ownCreature = harness.addToBattlefieldAndReturn(player1, new Aetherjacket());
        Permanent opponentVehicle = harness.addToBattlefieldAndReturn(player2, new ClamorousIronclad());
        Permanent opponentCreature = harness.addToBattlefieldAndReturn(player2, new Aetherjacket());
        harness.setHand(player1, List.of(new PushTheLimit()));
        harness.addMana(player1, ManaColor.RED, 7);

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gqs.isCreature(gd, ownVehicle)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownVehicle, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.HASTE)).isTrue();
        assertThat(gqs.isCreature(gd, opponentVehicle)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentVehicle, Keyword.HASTE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentCreature, Keyword.HASTE)).isFalse();

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.CLEANUP);

        assertThat(gqs.isCreature(gd, ownVehicle)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownVehicle, Keyword.HASTE)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownCreature, Keyword.HASTE)).isFalse();
    }

    @Test
    @DisplayName("Returned Mounts and Vehicles are immediately animated and have haste")
    void returnedPermanentsAreAnimatedAndHaveHaste() {
        harness.setGraveyard(player1, List.of(new BrightfieldMustang(), new ClamorousIronclad()));
        harness.setGraveyard(player2, List.of(new BrightfieldMustang(), new ClamorousIronclad()));
        harness.setHand(player1, List.of(new PushTheLimit()));
        harness.addMana(player1, ManaColor.RED, 7);

        harness.castAndResolveSorcery(player1, 0, 0);

        Permanent mount = gqs.findPermanentById(gd, harness.getPermanentId(player1, "Brightfield Mustang"));
        Permanent vehicle = gqs.findPermanentById(gd, harness.getPermanentId(player1, "Clamorous Ironclad"));
        assertThat(gqs.isCreature(gd, vehicle)).isTrue();
        assertThat(gqs.hasKeyword(gd, mount, Keyword.HASTE)).isTrue();
        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.HASTE)).isTrue();
        harness.assertNotInGraveyard(player1, "Brightfield Mustang");
        harness.assertNotInGraveyard(player1, "Clamorous Ironclad");
        harness.assertInGraveyard(player2, "Brightfield Mustang");
        harness.assertInGraveyard(player2, "Clamorous Ironclad");
        harness.assertNotOnBattlefield(player2, "Brightfield Mustang");
        harness.assertNotOnBattlefield(player2, "Clamorous Ironclad");
    }

    @Test
    @DisplayName("Permanents entering later do not receive the spell's animation or haste")
    void laterPermanentsAreNotAffected() {
        harness.setHand(player1, List.of(new PushTheLimit()));
        harness.addMana(player1, ManaColor.RED, 7);
        harness.castAndResolveSorcery(player1, 0, 0);

        Permanent vehicle = harness.enterBattlefieldAndReturn(player1, new ClamorousIronclad());
        Permanent creature = harness.enterBattlefieldAndReturn(player1, new Aetherjacket());

        assertThat(gqs.isCreature(gd, vehicle)).isFalse();
        assertThat(gqs.hasKeyword(gd, vehicle, Keyword.HASTE)).isFalse();
        assertThat(gqs.hasKeyword(gd, creature, Keyword.HASTE)).isFalse();
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.CLEANUP);
        harness.assertOnBattlefield(player1, "Clamorous Ironclad");
        harness.assertOnBattlefield(player1, "Aetherjacket");
    }

    @Test
    @DisplayName("One delayed ability sacrifices the entire returned group")
    void sacrificesReturnedGroupWithOneDelayedAbility() {
        harness.setGraveyard(player1, List.of(new BrightfieldMustang(), new ClamorousIronclad()));
        harness.setHand(player1, List.of(new PushTheLimit()));
        harness.addMana(player1, ManaColor.RED, 7);
        harness.castAndResolveSorcery(player1, 0, 0);

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.END_STEP);

        harness.assertOnBattlefield(player1, "Brightfield Mustang");
        harness.assertOnBattlefield(player1, "Clamorous Ironclad");
        assertThat(gd.stack).hasSize(1);
        harness.withAutoStop(TurnStep.END_STEP, harness::passBothPriorities);
        harness.assertNotOnBattlefield(player1, "Brightfield Mustang");
        harness.assertNotOnBattlefield(player1, "Clamorous Ironclad");
        harness.assertInGraveyard(player1, "Brightfield Mustang");
        harness.assertInGraveyard(player1, "Clamorous Ironclad");
    }

    @Test
    @DisplayName("A returned Velocipede does not add counters to cards entering alongside it")
    void returnedPermanentsEnterSimultaneously() {
        harness.setGraveyard(player1, List.of(new ThunderousVelocipede(), new BrightfieldMustang(),
                new ClamorousIronclad()));
        harness.setHand(player1, List.of(new PushTheLimit()));
        harness.addMana(player1, ManaColor.RED, 7);

        harness.castAndResolveSorcery(player1, 0, 0);

        Permanent mount = gqs.findPermanentById(gd, harness.getPermanentId(player1, "Brightfield Mustang"));
        Permanent vehicle = gqs.findPermanentById(gd, harness.getPermanentId(player1, "Clamorous Ironclad"));
        assertThat(mount.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(vehicle.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        harness.assertOnBattlefield(player1, "Thunderous Velocipede");
    }

    @Test
    @DisplayName("Every returned Mount is sacrificed when their counter replacements are ordered before they enter")
    void sacrificesMountsReturnedAfterACounterOrderChoice() {
        harness.addToBattlefield(player1, new RenataCalledToTheHunt());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new CorpsejackMenace());
        harness.setGraveyard(player1, List.of(new BrightfieldMustang(), new BrightfieldMustang()));
        harness.setHand(player1, List.of(new PushTheLimit()));
        harness.addMana(player1, ManaColor.RED, 7);

        harness.castAndResolveSorcery(player1, 0, 0);
        chooseFirstCounterReplacements(2);

        assertThat(findPermanents(player1, "Brightfield Mustang")).hasSize(2)
                .allMatch(mount -> mount.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE) >= 3)
                .allMatch(mount -> gqs.hasKeyword(gd, mount, Keyword.HASTE));

        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.passUntil(TurnStep.CLEANUP);

        harness.assertNotOnBattlefield(player1, "Brightfield Mustang");
        harness.assertInGraveyard(player1, "Brightfield Mustang");
    }

    @Test
    @DisplayName("Mounts returned around a counter order choice leave the graveyard together, so Attuned Hunter triggers once")
    void counterOrderChoiceDoesNotSplitTheCardsLeavingTheGraveyard() {
        harness.addToBattlefield(player1, new AttunedHunter());
        harness.addToBattlefield(player1, new RenataCalledToTheHunt());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new CorpsejackMenace());
        returnTwoMustangs();

        chooseFirstCounterReplacements(2);

        assertThat(findPermanents(player1, "Brightfield Mustang")).hasSize(2);
        assertThat(gd.stack).filteredOn(entry -> entry.getCard() instanceof AttunedHunter).hasSize(1);
    }

    @Test
    @DisplayName("Attuned Hunter triggers once when each returned Mount's counters need two order choices in a row")
    void twoCounterOrderChoicesDoNotSplitTheCardsLeavingTheGraveyard() {
        harness.addToBattlefield(player1, new AttunedHunter());
        harness.addToBattlefield(player1, new RenataCalledToTheHunt());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new CorpsejackMenace());
        returnTwoMustangs();

        harness.handleListChoice(player1, counterOrder().options().getFirst());

        assertThat(counterOrder().options()).hasSize(2);
        assertThat(findPermanents(player1, "Brightfield Mustang")).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> card instanceof BrightfieldMustang).hasSize(2);
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() instanceof AttunedHunter);
        assertThat(gd.rulesEvents.isBatchOpen()).isFalse();
        assertThat(gd.graveyardLeaveNotificationDepth).isZero();

        chooseFirstCounterReplacements(3);

        assertThat(findPermanents(player1, "Brightfield Mustang")).hasSize(2);
        assertThat(gd.stack).filteredOn(entry -> entry.getCard() instanceof AttunedHunter).hasSize(1);
        assertThat(gd.rulesEvents.isBatchOpen()).isFalse();
        assertThat(gd.graveyardLeaveNotificationDepth).isZero();
    }

    private void returnTwoMustangs() {
        harness.setGraveyard(player1, List.of(new BrightfieldMustang(), new BrightfieldMustang()));
        harness.setHand(player1, List.of(new PushTheLimit()));
        harness.addMana(player1, ManaColor.RED, 7);
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    private void chooseFirstCounterReplacements(int choices) {
        for (int answered = 0; answered < choices; answered++) {
            harness.handleListChoice(player1, counterOrder().options().getFirst());
        }
    }

    private PendingInteraction.ColorChoice counterOrder() {
        PendingInteraction.ColorChoice order = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(order.context()).isInstanceOf(ChoiceContext.EntryCounterReplacementOrder.class);
        return order;
    }

    @Test
    @DisplayName("Each returned Mount is asked for the order of its counter replacements, before any of them enters")
    void everyReturnedMountIsAskedForItsCounterOrder() {
        harness.addToBattlefield(player1, new RenataCalledToTheHunt());
        harness.addToBattlefield(player1, new HardenedScales());
        harness.addToBattlefield(player1, new CorpsejackMenace());
        returnTwoMustangs();

        harness.handleListChoiceContaining(player1, "Corpsejack Menace");

        assertThat(findPermanents(player1, "Brightfield Mustang")).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .filteredOn(card -> card instanceof BrightfieldMustang).hasSize(2);

        harness.handleListChoiceContaining(player1, "Hardened Scales");

        assertThat(findPermanents(player1, "Brightfield Mustang"))
                .extracting(mount -> mount.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).containsExactly(3, 4);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("A Mount exiled instead of entering leaves the graveyard with the Vehicle that is asked about its counters")
    void cardExiledInsteadOfEnteringLeavesWithTheRest() {
        harness.addToBattlefield(player1, new AttunedHunter());
        harness.addToBattlefield(player1, new ContainmentPriest());
        harness.addToBattlefield(player1, new ThunderousVelocipede());
        harness.addToBattlefield(player1, new WindingConstrictor());
        harness.addToBattlefield(player1, new DoublingSeason());
        harness.setGraveyard(player1, List.of(new BrightfieldMustang(), new ClamorousIronclad()));
        harness.setHand(player1, List.of(new PushTheLimit()));
        harness.addMana(player1, ManaColor.RED, 7);
        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.exiledCards).isEmpty();
        harness.handleListChoice(player1, counterOrder().options().getFirst());

        assertThat(gd.exiledCards).singleElement()
                .satisfies(exiled -> assertThat(exiled.card()).isInstanceOf(BrightfieldMustang.class));
        harness.assertOnBattlefield(player1, "Clamorous Ironclad");
        assertThat(gd.stack).filteredOn(entry -> entry.getCard() instanceof AttunedHunter).hasSize(1);
    }
}
