package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Polterheist.class, Forest.class, GrizzlyBears.class, Shock.class})
class PolterheistTest extends BaseCardTest {

    @Test
    @DisplayName("Ward counters an opponent's spell when they do not pay 3 life")
    void wardCountersUnpaidSpell() {
        Permanent polterheist = addCreatureReady(player1, new Polterheist());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, polterheist.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, false);

        harness.assertInGraveyard(player2, "Shock");
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("Attacking heists three random nonland cards and lets the controller choose one")
    void attackingHeistsAndExilesChosenCard() {
        Permanent polterheist = addCreatureReady(player1, new Polterheist());
        Card land = new Forest();
        Card first = new GrizzlyBears();
        Card second = new GrizzlyBears();
        Card third = new GrizzlyBears();
        harness.setLibrary(player2, List.of(land, first, second, third));

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(polterheist)));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.cards()).hasSize(3).allMatch(card -> !card.hasType(CardType.LAND));
        assertHiddenFrom(player2, first);
        assertThat(connectionOf(player1).getSentMessages()).anyMatch(message -> message.contains(first.getName()));

        UUID chosenId = choice.cards().getFirst().getId();
        harness.handleMultipleCardsChosen(player1, List.of(chosenId));

        assertThat(gd.findExiledCard(chosenId)).isNotNull();
        assertThat(gd.findExiledCard(chosenId).faceDown()).isTrue();
        assertThat(ExilePlayPermissions.holder(gd, chosenId)).isEqualTo(player1.getId());
        assertThat(ExilePlayPermissions.anyManaTypeCardIds(gd)).contains(chosenId);
        assertThat(gd.playerDecks.get(player2.getId()))
                .hasSize(3)
                .contains(land)
                .allMatch(card -> !card.getId().equals(chosenId));
        assertHiddenFrom(player2, first);
    }

    @Test
    void wardAllowsSpellWhenOpponentPaysThreeLife() {
        Permanent polterheist = addCreatureReady(player1, new Polterheist());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, polterheist.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        harness.assertOnBattlefield(player1, "Polterheist");
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    void wardDoesNotTriggerForControllersSpell() {
        Permanent polterheist = addCreatureReady(player1, new Polterheist());
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, polterheist.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertOnBattlefield(player1, "Polterheist");
        harness.assertInGraveyard(player1, "Shock");
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    void wardCountersSpellWhenOpponentHasTooLittleLife() {
        Permanent polterheist = addCreatureReady(player1, new Polterheist());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setLife(player2, 2);
        harness.setHand(player2, List.of(new Shock()));
        harness.addMana(player2, ManaColor.RED, 1);

        harness.castInstant(player2, 0, polterheist.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 2);
        harness.assertInGraveyard(player2, "Shock");
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    void heistOffersOnlyAvailableNonlandsAndAllowsCastingWithOtherMana() {
        Permanent polterheist = addCreatureReady(player1, new Polterheist());
        Card land = new Forest();
        Card stolen = new Shock();
        harness.setLibrary(player2, List.of(land, stolen));

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(polterheist)));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.cards()).containsExactly(stolen);
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS,
                () -> harness.handleMultipleCardsChosen(player1, List.of(stolen.getId())));

        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castFromExile(player1, stolen.getId(), player2.getId());
        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, harness::passBothPriorities);

        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player2, "Shock");
        assertThat(gd.findExiledCard(stolen.getId())).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(land);
    }

    @Test
    void heistDoesNothingWhenLibraryContainsOnlyLands() {
        Permanent polterheist = addCreatureReady(player1, new Polterheist());
        Card land = new Forest();
        harness.setLibrary(player2, List.of(land));

        declareAttackers(List.of(gd.playerBattlefields.get(player1.getId()).indexOf(polterheist)));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class)).isNull();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(land);
        assertThat(gd.stack).isEmpty();
    }
}
