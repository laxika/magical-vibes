package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.d.DesertedBeach;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ApexWitchstalker.class, DesertedBeach.class, Forest.class, GrizzlyBears.class, Unsummon.class})
class ApexWitchstalkerTest extends BaseCardTest {

    @Test
    @DisplayName("Gains 2 life when it enters")
    void gainsLifeOnEnter() {
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new ApexWitchstalker()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Apex Witchstalker");
        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
    }

    @Test
    @DisplayName("Gains 2 life when it dies")
    void gainsLifeOnDeath() {
        harness.setLife(player1, 20);
        Permanent witchstalker = harness.addToBattlefieldAndReturn(player1, new ApexWitchstalker());
        witchstalker.setMarkedDamage(4);

        harness.forceActivePlayer(player1);
        harness.runStateBasedActions();
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Apex Witchstalker");
        assertThat(gd.getLife(player1.getId())).isEqualTo(22);
    }

    @Test
    @DisplayName("Basic landcycling discards it and searches for a basic land card")
    void basicLandcycling() {
        harness.setHand(player1, List.of(new ApexWitchstalker()));
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Apex Witchstalker");
        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Forest");

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Returning it to hand does not gain life")
    void returningToHandGainsNoLife() {
        harness.setLife(player1, 20);
        Permanent witchstalker = harness.addToBattlefieldAndReturn(player1, new ApexWitchstalker());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, witchstalker.getId());
        harness.passBothPriorities();

        harness.assertInHand(player1, "Apex Witchstalker");
        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Basic landcycling does not offer a nonbasic land and gains no life")
    void basicLandcyclingIgnoresNonbasicLand() {
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new ApexWitchstalker()));
        harness.setLibrary(player1, List.of(new DesertedBeach(), new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.assertInGraveyard(player1, "Apex Witchstalker");
        assertThat(gd.stack).hasSize(1);
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Forest");

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        harness.assertInHand(player1, "Forest");
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).containsExactly("Deserted Beach");
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Basic landcycling may fail to find even when a basic land is available")
    void basicLandcyclingMayFailToFind() {
        harness.setHand(player1, List.of(new ApexWitchstalker()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(-1));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Basic landcycling cannot be activated with only one mana")
    void basicLandcyclingNeedsTwoMana() {
        harness.setHand(player1, List.of(new ApexWitchstalker()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                .isInstanceOf(IllegalStateException.class);

        harness.assertInHand(player1, "Apex Witchstalker");
        harness.assertNotInGraveyard(player1, "Apex Witchstalker");
        assertThat(gd.stack).isEmpty();
    }
}
