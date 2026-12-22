package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.b.BogRats;
import com.github.laxika.magicalvibes.cards.e.ElvishWarrior;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RuinRat;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AshcoatOfTheShadowSwarm.class, BogRats.class, Forest.class, GrizzlyBears.class,
        RuinRat.class, Shock.class})
class AshcoatOfTheShadowSwarmTest extends BaseCardTest {

    @Test
    @DisplayName("Attacking boosts other Rats by the number of Rats controlled")
    void attackingBoostsOtherRats() {
        Permanent ashcoat = addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        Permanent ownRat = addCreatureReady(player1, new BogRats());
        Permanent ownBear = addCreatureReady(player1, new GrizzlyBears());
        Permanent opposingRat = addCreatureReady(player2, new BogRats());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, ownRat)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ownRat)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, ashcoat)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ashcoat)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, ownBear)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, ownBear)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opposingRat)).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, opposingRat)).isEqualTo(1);
    }

    @Test
    @DisplayName("Blocking boosts other Rats by the number of Rats controlled")
    void blockingBoostsOtherRats() {
        Permanent ashcoat = addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        Permanent ownRat = addCreatureReady(player1, new BogRats());
        addCreatureReady(player2, new GrizzlyBears()).setAttacking(true);

        prepareDeclareBlockers(player2);
        gs.declareBlockers(gd, player1, List.of(new BlockerAssignment(0, 0)));
        resolveCombat(player2);

        assertThat(gqs.getEffectivePower(gd, ownRat)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ownRat)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, ashcoat)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, ashcoat)).isEqualTo(4);
    }

    @Test
    @DisplayName("Accepting the end-step ability mills four and returns up to two Rat creatures")
    void acceptsEndStepAbilityAndReturnsRats() {
        addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        Card firstRat = new BogRats();
        Card secondRat = new RuinRat();
        Card nonRat = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(firstRat, secondRat, nonRat));
        harness.setLibrary(player1, List.of(new Forest(), new Shock(), new Forest(), new Shock()));

        advanceToEndStep();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.GraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(choice.validIndices().stream()
                .map(index -> gd.playerGraveyards.get(player1.getId()).get(index).getId())
                .toList()).containsExactlyInAnyOrder(firstRat.getId(), secondRat.getId());

        harness.handleGraveyardCardChosen(player1,
                gd.playerGraveyards.get(player1.getId()).indexOf(firstRat));
        harness.handleGraveyardCardChosen(player1,
                gd.playerGraveyards.get(player1.getId()).indexOf(secondRat));

        assertThat(gd.playerHands.get(player1.getId())).contains(firstRat, secondRat);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(nonRat);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Declining the end-step ability does not mill or return cards")
    void declinesEndStepAbility() {
        addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        Card rat = new BogRats();
        harness.setGraveyard(player1, List.of(rat));
        harness.setLibrary(player1, List.of(new Forest(), new Shock(), new Forest(), new Shock()));

        advanceToEndStep();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(rat);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(rat);
    }

    @Test
    @DisplayName("Rats milled by the ability can be returned immediately")
    void returnsNewlyMilledRats() {
        harness.setHand(player1, List.of());
        addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        Card firstRat = new BogRats();
        Card secondRat = new BogRats();
        Card thirdRat = new BogRats();
        Card land = new Forest();
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(firstRat, secondRat, thirdRat, land));

        advanceToEndStep();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleGraveyardCardChosen(player1,
                gd.playerGraveyards.get(player1.getId()).indexOf(firstRat));
        harness.handleGraveyardCardChosen(player1,
                gd.playerGraveyards.get(player1.getId()).indexOf(secondRat));

        assertThat(gd.playerHands.get(player1.getId())).contains(firstRat, secondRat).doesNotContain(thirdRat);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(thirdRat, land);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Accepting the mill still permits returning zero Rats")
    void mayReturnZeroRats() {
        addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        Card firstRat = new BogRats();
        Card secondRat = new BogRats();
        harness.setGraveyard(player1, List.of(firstRat, secondRat));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        advanceToEndStep();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleGraveyardCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(firstRat, secondRat);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(firstRat, secondRat).hasSize(6);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The controller may stop after returning one Rat")
    void mayReturnOnlyOneRat() {
        harness.setHand(player1, List.of());
        addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        Card firstRat = new BogRats();
        Card secondRat = new BogRats();
        harness.setGraveyard(player1, List.of(firstRat, secondRat));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        advanceToEndStep();
        harness.handleMayAbilityChosen(player1, true);
        harness.handleGraveyardCardChosen(player1, 0);
        harness.handleGraveyardCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).contains(firstRat).doesNotContain(secondRat);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(secondRat).doesNotContain(firstRat);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("The Rat count is locked when the combat ability resolves")
    void boostDoesNotChangeWhenAnotherRatEnters() {
        addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        Permanent rat = addCreatureReady(player1, new BogRats());
        addCreatureReady(player2, new GrizzlyBears());

        declareAttackers(player1, List.of(0));
        resolveAllTriggers();
        Permanent laterRat = addCreatureReady(player1, new BogRats());

        assertThat(PermanentGrants.powerBoostOf(gd, rat)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, rat)).isEqualTo(2);
        assertThat(PermanentGrants.powerBoostOf(gd, laterRat)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, laterRat)).isZero();
    }

    @Test
    @DisplayName("If Ashcoat leaves before the combat ability resolves, X counts only the remaining Rats")
    void boostCountsRemainingRatsWhenAshcoatDies() {
        Permanent ashcoat = addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        Permanent rat = addCreatureReady(player1, new BogRats());
        harness.setHand(player1, List.of(new Shock(), new Shock()));

        declareAttackers(player1, List.of(0));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castInstant(player1, 0, ashcoat.getId());
        harness.passBothPriorities();
        harness.castInstant(player1, 0, ashcoat.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Ashcoat of the Shadow Swarm");
        resolveAllTriggers();

        assertThat(gqs.getEffectivePower(gd, rat)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, rat)).isEqualTo(2);
    }

    @Test
    @DisplayName("The mill ability does not trigger at the beginning of an opponent's end step")
    void doesNotTriggerAtOpponentsEndStep() {
        addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.END_STEP);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(4);
    }

    @Test
    @DisplayName("With fewer than four cards in the library, milling can't be chosen and no Rat is returned (CR 701.17b)")
    void cannotChooseToMillWithFewerThanFourCards() {
        addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        Card rat = new BogRats();
        harness.setGraveyard(player1, List.of(rat));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));

        advanceToEndStep();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(rat);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(rat);
    }

    @Test
    @CardUsed({ArtificialEvolution.class, ElvishWarrior.class})
    @DisplayName("Changing Rat to Elf in Ashcoat's text makes the end-step ability return Elf creature cards instead of Rats")
    void changedCreatureTypeAppliesToReturnedCards() {
        Permanent ashcoat = addCreatureReady(player1, new AshcoatOfTheShadowSwarm());
        harness.setHand(player1, List.of(new ArtificialEvolution()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castInstant(player1, 0, ashcoat.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player1, "RAT");
        harness.handleListChoice(player1, "ELF");
        Card elf = new ElvishWarrior();
        Card rat = new BogRats();
        harness.setGraveyard(player1, List.of(elf, rat));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        advanceToEndStep();
        harness.handleMayAbilityChosen(player1, true);

        PendingInteraction.GraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        assertThat(choice.validIndices().stream()
                .map(index -> gd.playerGraveyards.get(player1.getId()).get(index).getId())
                .toList()).containsExactly(elf.getId());
    }

    private void advanceToEndStep() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player1, TurnStep.END_STEP);
        resolveAllTriggers();
    }
}
