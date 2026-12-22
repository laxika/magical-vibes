package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.f.FountainOfYouth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.c.ConcertedCare;
import com.github.laxika.magicalvibes.cards.c.Conspiracy;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BalinLoremaster.class, BofurReliableGuardian.class, ConcertedCare.class,
        FountainOfYouth.class, GrizzlyBears.class})
class BalinLoremasterTest extends BaseCardTest {

    @Test
    @DisplayName("Balin's own entry lets you discard your hand and draw that many cards, without damage if you have no enduring story")
    void mayDiscardHandAndDrawThatManyOnOwnEntryWithoutEnduringStoryDamage() {
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        harness.enterBattlefieldAndReturn(player1, new BalinLoremaster());
        chooseBalinAbility(true);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
        assertThat(gd.getLife(player2.getId())).isEqualTo(20);
    }

    @Test
    @DisplayName("Declining to discard with an enduring story draws no cards and deals no damage")
    void decliningWithEnduringStoryDrawsNothingAndDealsNoDamage() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new FountainOfYouth()));
        harness.enterBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.enterBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.enterBattlefieldAndReturn(player1, new BalinLoremaster());
        assertThat(gd.playersWithEnduringStory).contains(player1.getId());

        chooseBalinAbility(false);

        harness.assertInHand(player1, "Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed(FirdochCore.class)
    @DisplayName("A noncreature Dwarf entering under your control triggers the ability")
    void noncreatureDwarfTriggers() {
        harness.addToBattlefield(player1, new BalinLoremaster());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new FountainOfYouth()));

        var core = harness.enterBattlefieldAndReturn(player1, new FirdochCore());
        assertThat(gqs.isCreature(gd, core)).isFalse();
        assertThat(gd.stack).hasSize(1);
        chooseBalinAbility(true);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Fountain of Youth");
    }

    @Test
    @DisplayName("Declining the discard leaves the hand untouched")
    void decliningTheAbilityLeavesTheHandUntouched() {
        harness.addToBattlefield(player1, new BalinLoremaster());
        harness.setHand(player1, List.of(new GrizzlyBears()));

        harness.enterBattlefieldAndReturn(player1, new BofurReliableGuardian());
        chooseBalinAbility(false);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("An enduring story gained before resolution makes Balin deal damage equal to the number of cards discarded")
    void enduringStoryMakesTheAbilityDealDamageEqualToDiscardedCards() {
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));
        harness.setHand(player1, List.of(
                new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears()));

        harness.enterBattlefieldAndReturn(player1, new BalinLoremaster());
        harness.enterBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.enterBattlefieldAndReturn(player1, new FountainOfYouth());

        assertThat(gd.playersWithEnduringStory).contains(player1.getId());
        chooseBalinAbility(true);

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3);
        assertThat(gd.getLife(player2.getId())).isEqualTo(17);
    }

    private void chooseBalinAbility(boolean accepted) {
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, accepted);
    }

    @Test
    @DisplayName("Another Dwarf entering under your control triggers the discard and draw")
    void anotherDwarfTriggersDiscardAndDraw() {
        harness.addToBattlefield(player1, new BalinLoremaster());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new FountainOfYouth()));

        harness.enterBattlefieldAndReturn(player1, new BofurReliableGuardian());
        chooseBalinAbility(true);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Fountain of Youth");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("A non-Dwarf you control or an opponent's Dwarf entering doesn't trigger the ability")
    void nonDwarfAndOpponentsDwarfDoNotTrigger() {
        harness.addToBattlefield(player1, new BalinLoremaster());

        harness.enterBattlefieldAndReturn(player1, new GrizzlyBears());
        assertThat(gd.stack).isEmpty();
        harness.enterBattlefieldAndReturn(player2, new BofurReliableGuardian());
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Discarding an empty hand draws no cards and deals no damage")
    void emptyHandDrawsNoCardsAndDealsNoDamage() {
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.enterBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.enterBattlefieldAndReturn(player1, new FountainOfYouth());
        harness.enterBattlefieldAndReturn(player1, new BalinLoremaster());

        chooseBalinAbility(true);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Balin still deals the damage after it and the artifacts that gave the enduring story have left")
    void damageStillOccursAfterSourceAndQualifyingArtifactsLeave() {
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        var firstArtifact = harness.enterBattlefieldAndReturn(player1, new FountainOfYouth());
        var secondArtifact = harness.enterBattlefieldAndReturn(player1, new FountainOfYouth());
        var balin = harness.enterBattlefieldAndReturn(player1, new BalinLoremaster());
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, firstArtifact);
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, secondArtifact);
        harness.getPermanentRemovalService().removePermanentToGraveyard(gd, balin);

        chooseBalinAbility(true);

        harness.assertLife(player2, 19);
        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    @CardUsed(Conspiracy.class)
    @DisplayName("Balin's own entry triggers the ability even when Balin isn't a Dwarf")
    void ownEntryTriggersEvenWhenBalinIsNoLongerADwarf() {
        harness.castFromHand(player1, new Conspiracy(), "{3}{B}{B}");
        harness.passBothPriorities();
        harness.handleListChoice(player1, CardSubtype.GOBLIN.name());
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new FountainOfYouth()));

        harness.enterBattlefieldAndReturn(player1, new BalinLoremaster());
        chooseBalinAbility(true);

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Fountain of Youth");
    }
}
