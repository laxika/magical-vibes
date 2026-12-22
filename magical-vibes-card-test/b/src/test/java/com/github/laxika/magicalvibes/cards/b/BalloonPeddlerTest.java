package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.FreshVolunteers;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.v.Vendetta;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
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

@CardUsed({BalloonPeddler.class, FreshVolunteers.class, Island.class, Vendetta.class})
class BalloonPeddlerTest extends BaseCardTest {

    @Test
    @DisplayName("Activating the ability asks its controller to choose a card to discard")
    void activationRequiresDiscardingACard() {
        addCreatureReady(player1, new BalloonPeddler());
        Permanent target = addCreatureReady(player2, new FreshVolunteers());
        harness.setHand(player1, List.of(new FreshVolunteers()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, target.getId());

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardCostChoice.class);
        assertThat(((PendingInteraction.HandChoice) gd.interaction.activeInteraction()).validIndices())
                .containsExactly(0);
    }

    @Test
    @DisplayName("The ability taps Balloon Peddler, discards a card and grants flying until end of turn")
    void resolvingAbilityDiscardsCardAndGrantsFlyingUntilEndOfTurn() {
        Permanent peddler = addCreatureReady(player1, new BalloonPeddler());
        Permanent target = addCreatureReady(player2, new FreshVolunteers());
        harness.setHand(player1, List.of(new FreshVolunteers()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleCardChosen(player1, 0);
        assertThat(peddler.isTapped()).isTrue();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
        harness.assertInGraveyard(player1, "Fresh Volunteers");

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Cannot activate the ability with an empty hand")
    void cannotActivateWithoutCardToDiscard() {
        addCreatureReady(player1, new BalloonPeddler());
        harness.setHand(player1, List.of());
        harness.addMana(player1, ManaColor.BLUE, 1);
        Permanent target = addCreatureReady(player2, new FreshVolunteers());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must discard a card");
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent")
    void cannotTargetNonCreaturePermanent() {
        addCreatureReady(player1, new BalloonPeddler());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new Island());
        harness.setHand(player1, List.of(new FreshVolunteers()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, target.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be a creature");
    }

    @Test
    @DisplayName("Can target itself, with a land card discarded as the ability is activated")
    void canTargetItselfAndDiscardALandAsAnActivationCost() {
        Permanent peddler = addCreatureReady(player1, new BalloonPeddler());
        harness.setHand(player1, List.of(new Island()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, peddler.getId());
        harness.handleCardChosen(player1, 0);

        harness.assertInGraveyard(player1, "Island");
        assertThat(peddler.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, peddler, Keyword.FLYING)).isFalse();

        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, peddler, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("Cannot activate the ability without blue mana")
    void cannotActivateWithoutBlueMana() {
        Permanent peddler = addCreatureReady(player1, new BalloonPeddler());
        harness.setHand(player1, List.of(new Island()));
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, peddler.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");

        harness.assertInHand(player1, "Island");
        assertThat(peddler.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Cannot activate the ability while Balloon Peddler is tapped")
    void cannotActivateWhileTapped() {
        Permanent peddler = addCreatureReady(player1, new BalloonPeddler());
        peddler.tap();
        harness.setHand(player1, List.of(new Island()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, peddler.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
    }

    @Test
    @DisplayName("Cannot activate the ability while Balloon Peddler has summoning sickness")
    void cannotActivateWithSummoningSickness() {
        Permanent peddler = addCreatureReady(player1, new BalloonPeddler());
        peddler.setSummoningSick(true);
        harness.setHand(player1, List.of(new Island()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, peddler.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sickness");
    }

    @Test
    @DisplayName("The ability still grants flying if Balloon Peddler is destroyed in response")
    void abilityResolvesAfterSourceIsDestroyed() {
        Permanent peddler = addCreatureReady(player1, new BalloonPeddler());
        Permanent target = addCreatureReady(player2, new FreshVolunteers());
        harness.setHand(player1, List.of(new Island(), new Vendetta()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleCardChosen(player1, 0);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0, peddler.getId());

        harness.assertInGraveyard(player1, "Balloon Peddler");
        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isFalse();

        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, target, Keyword.FLYING)).isTrue();
    }

    @Test
    @DisplayName("The ability does nothing and its costs stay paid if its target is destroyed in response")
    void costsStayPaidWhenTargetIsDestroyed() {
        Permanent peddler = addCreatureReady(player1, new BalloonPeddler());
        Permanent target = addCreatureReady(player2, new FreshVolunteers());
        harness.setHand(player1, List.of(new Island(), new Vendetta()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.handleCardChosen(player1, 0);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player2, "Fresh Volunteers");
        harness.assertInGraveyard(player1, "Island");
        assertThat(peddler.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, peddler, Keyword.FLYING)).isFalse();
    }
}
