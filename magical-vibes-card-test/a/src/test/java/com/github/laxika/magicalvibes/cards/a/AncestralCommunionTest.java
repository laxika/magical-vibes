package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EdgarMarkov;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HolyDay;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AncestralCommunion.class, EdgarMarkov.class, GrizzlyBears.class, HolyDay.class})
class AncestralCommunionTest extends BaseCardTest {

    @Test
    @DisplayName("Returns target permanent card from your graveyard to your hand")
    void returnsTargetPermanentFromGraveyardToHand() {
        Card permanent = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(permanent));
        harness.setHand(player1, List.of(new AncestralCommunion()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, permanent.getId());

        harness.assertInHand(player1, "Grizzly Bears");
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Can't target an instant card in your graveyard")
    void cannotTargetNonPermanentCard() {
        Card spell = new HolyDay();
        harness.setGraveyard(player1, List.of(spell));
        harness.setHand(player1, List.of(new AncestralCommunion()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, spell.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Casting it while you control your commander copies it, and the copy can get a new target")
    void commanderAllowsCopyWithNewGraveyardTarget() {
        Card firstPermanent = new GrizzlyBears();
        Card secondPermanent = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(firstPermanent, secondPermanent));
        harness.setHand(player1, List.of(new AncestralCommunion()));
        Card commander = new EdgarMarkov();
        gd.playerCommanders.get(player1.getId()).add(commander);
        addCreatureReady(player1, commander);
        addMana();

        harness.castSorcery(player1, 0, firstPermanent.getId());
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, secondPermanent.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .contains(firstPermanent, secondPermanent);
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Can't target a permanent card in an opponent's graveyard")
    void cannotTargetOpponentsPermanentCard() {
        Card permanent = new GrizzlyBears();
        harness.setGraveyard(player2, List.of(permanent));
        harness.setHand(player1, List.of(new AncestralCommunion()));
        addMana();

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, permanent.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Does nothing if its target left the graveyard before it resolves")
    void doesNotReturnTargetThatLeftGraveyardBeforeResolution() {
        Card permanent = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(permanent));
        harness.setHand(player1, List.of(new AncestralCommunion()));
        addMana();
        harness.castSorcery(player1, 0, permanent.getId());
        harness.setGraveyard(player1, List.of());
        harness.setHand(player1, List.of(permanent));

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(permanent);
        harness.assertNotInGraveyard(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Declining a new target still makes the copy, with the original target")
    void decliningNewTargetStillCreatesMandatoryCopy() {
        Card permanent = new GrizzlyBears();
        Card commander = new EdgarMarkov();
        gd.playerCommanders.get(player1.getId()).add(commander);
        addCreatureReady(player1, commander);
        harness.setGraveyard(player1, List.of(permanent));
        harness.setHand(player1, List.of(new AncestralCommunion()));
        addMana();

        harness.castAndResolveSorcery(player1, 0, permanent.getId());

        assertThat(gd.stagedCopies).hasSize(1);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(permanent);
        harness.assertInGraveyard(player1, "Ancestral Communion");
    }

    @Test
    @DisplayName("Controlling another permanent with your commander's name doesn't copy the spell")
    void sameNamedPermanentIsNotTheCommander() {
        Card commander = new EdgarMarkov();
        gd.playerCommanders.get(player1.getId()).add(commander);
        gd.playerCommandZones.get(player1.getId()).add(commander);
        Card otherEdgar = new EdgarMarkov();
        otherEdgar.setOwnerId(player2.getId());
        addCreatureReady(player1, otherEdgar);
        Card permanent = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(permanent));
        harness.setHand(player1, List.of(new AncestralCommunion()));
        addMana();

        harness.castSorcery(player1, 0, permanent.getId());

        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Controlling only an opponent's commander doesn't copy the spell")
    void controllingOpponentsCommanderDoesNotCopy() {
        Card opponentsCommander = new EdgarMarkov();
        opponentsCommander.setOwnerId(player2.getId());
        gd.playerCommanders.get(player2.getId()).add(opponentsCommander);
        addCreatureReady(player1, opponentsCommander);
        Card permanent = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(permanent));
        harness.setHand(player1, List.of(new AncestralCommunion()));
        addMana();

        harness.castSorcery(player1, 0, permanent.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("The spell is still copied if your commander leaves the battlefield after it was cast")
    void copiesEvenIfCommanderLeavesBeforeTriggerResolves() {
        Card firstPermanent = new GrizzlyBears();
        Card secondPermanent = new GrizzlyBears();
        Card commander = new EdgarMarkov();
        gd.playerCommanders.get(player1.getId()).add(commander);
        addCreatureReady(player1, commander);
        harness.setGraveyard(player1, List.of(firstPermanent, secondPermanent));
        harness.setHand(player1, List.of(new AncestralCommunion()));
        addMana();

        harness.castSorcery(player1, 0, firstPermanent.getId());
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, secondPermanent.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId()))
                .containsExactlyInAnyOrder(firstPermanent, secondPermanent);
    }

    private void addMana() {
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
    }
}
