package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.d.Disenchant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BankJob.class, Disenchant.class, Forest.class, GrizzlyBears.class, LeylineOfTheVoid.class})
class BankJobTest extends BaseCardTest {

    @Test
    @DisplayName("Exiles the bottom creature card and lets it be cast this turn")
    void exilesBottomCreatureCard() {
        Card top = new Forest();
        Card creature = new GrizzlyBears();
        Card bottomNonCreature = new Forest();
        harness.addToBattlefield(player1, new BankJob());
        harness.setLibrary(player1, List.of(top, creature, bottomNonCreature));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(top, bottomNonCreature);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(creature);
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(creature.getId(), player1.getId());
    }

    @Test
    @DisplayName("Exiles only the creature card nearest the bottom when the library has several")
    void exilesOnlyTheBottommostCreatureCard() {
        Card upperCreature = new GrizzlyBears();
        Card middle = new Forest();
        Card lowerCreature = new GrizzlyBears();
        harness.addToBattlefield(player1, new BankJob());
        harness.setLibrary(player1, List.of(upperCreature, middle, lowerCreature));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(upperCreature, middle);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(lowerCreature);
    }

    @Test
    @DisplayName("Does not trigger at the beginning of an opponent's upkeep")
    void doesNotTriggerDuringOpponentsUpkeep() {
        Card creature = new GrizzlyBears();
        harness.addToBattlefield(player1, new BankJob());
        harness.setLibrary(player1, List.of(new Forest(), creature));

        advanceToUpkeep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).contains(creature);
    }

    @Test
    @DisplayName("With no creature card in the library, exiles nothing and creates no Treasure")
    void noCreatureCardCreatesNoTreasure() {
        harness.addToBattlefield(player1, new BankJob());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();

        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        resolveAllTriggersInStep();

        assertThat(countPermanents(player1, "Treasure")).isZero();
    }

    @Test
    @DisplayName("Puts the uncast creature into its owner's graveyard and creates a Treasure")
    void uncastCreatureCreatesTreasureAtNextEndStep() {
        Card creature = new GrizzlyBears();
        harness.addToBattlefield(player1, new BankJob());
        harness.setLibrary(player1, List.of(new Forest(), creature));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        resolveAllTriggersInStep();

        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(creature);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
    }

    @Test
    @DisplayName("The delayed ability still creates a Treasure after Bank Job leaves the battlefield")
    void delayedAbilityWorksWithoutBankJob() {
        Card creature = new GrizzlyBears();
        Permanent bankJob = harness.addToBattlefieldAndReturn(player1, new BankJob());
        harness.setLibrary(player1, List.of(new Forest(), creature));
        harness.setHand(player1, List.of(new Disenchant()));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, bankJob.getId());
        harness.assertNotOnBattlefield(player1, "Bank Job");
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        resolveAllTriggersInStep();

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(creature);
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
    }

    @Test
    @DisplayName("Creates a Treasure even when a replacement effect keeps the card out of the graveyard")
    void replacedGraveyardMoveStillCreatesTreasure() {
        Card creature = new GrizzlyBears();
        harness.addToBattlefield(player1, new BankJob());
        harness.addToBattlefield(player2, new LeylineOfTheVoid());
        harness.setLibrary(player1, List.of(new Forest(), creature));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        resolveAllTriggersInStep();

        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(creature);
        assertThat(gd.findExiledCard(creature.getId())).isNotNull();
        assertThat(countPermanents(player1, "Treasure")).isEqualTo(1);
    }

    @Test
    @DisplayName("Does not create a Treasure when the exiled creature is cast")
    void castCreatureAvoidsDelayedTreasure() {
        Card creature = new GrizzlyBears();
        harness.addToBattlefield(player1, new BankJob());
        harness.setLibrary(player1, List.of(new Forest(), creature));

        advanceToUpkeep(player1);
        harness.passBothPriorities();
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, creature.getId());
        harness.passBothPriorities();
        harness.passUntilWithNoAttackers(player1, TurnStep.END_STEP);
        resolveAllTriggersInStep();

        assertThat(countPermanents(player1, "Grizzly Bears")).isEqualTo(1);
        assertThat(countPermanents(player1, "Treasure")).isZero();
    }
}
