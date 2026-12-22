package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BloodbraidElf;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.m.ManaDrain;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AnnoyedAltisaur.class, BloodbraidElf.class, Forest.class, GrizzlyBears.class, ManaDrain.class})
class AnnoyedAltisaurTest extends BaseCardTest {

    @Test
    @DisplayName("Cascade offers a lower-mana-value card and casts it for free")
    void cascadeCastsLowerManaValueCardForFree() {
        harness.setHand(player1, List.of(new AnnoyedAltisaur()));
        GrizzlyBears hit = new GrizzlyBears();
        harness.setLibrary(player1, List.of(hit));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).extracting(Card::getName).containsExactly("Grizzly Bears");

        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        assertThat(findPermanent(player1, "Grizzly Bears")).isNotNull();
    }

    @Test
    @DisplayName("Cascade exiles past a card with equal mana value and stops at the first lesser one")
    void cascadeSkipsEqualManaValueAndStopsAtFirstHit() {
        AnnoyedAltisaur skipped = new AnnoyedAltisaur();
        GrizzlyBears hit = new GrizzlyBears();
        GrizzlyBears untouched = new GrizzlyBears();
        harness.setHand(player1, List.of(new AnnoyedAltisaur()));
        harness.setLibrary(player1, List.of(skipped, hit, untouched));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards()).containsExactly(hit);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched);

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouched, skipped);
        resolveAllTriggers();
        assertThat(findPermanent(player1, "Grizzly Bears")).isNotNull();
        assertThat(findPermanent(player1, "Annoyed Altisaur")).isNotNull();
    }

    @Test
    @DisplayName("Declining to cast puts every exiled card on the bottom of the library")
    void decliningCascadeBottomsAllExiledCardsAfterUntouchedCards() {
        AnnoyedAltisaur skipped = new AnnoyedAltisaur();
        GrizzlyBears hit = new GrizzlyBears();
        GrizzlyBears untouched = new GrizzlyBears();
        harness.setHand(player1, List.of(new AnnoyedAltisaur()));
        harness.setLibrary(player1, List.of(skipped, hit, untouched));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(untouched);
        assertThat(gd.playerDecks.get(player1.getId()).subList(1, 3))
                .containsExactlyInAnyOrder(skipped, hit);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        resolveAllTriggers();
        harness.assertNotOnBattlefield(player1, "Grizzly Bears");
        assertThat(findPermanent(player1, "Annoyed Altisaur")).isNotNull();
    }

    @Test
    @DisplayName("The cards cascade exiled are in exile while its controller chooses whether to cast")
    void cascadeCardsAreInExileWhileChoosingWhetherToCast() {
        AnnoyedAltisaur skipped = new AnnoyedAltisaur();
        GrizzlyBears hit = new GrizzlyBears();
        harness.setHand(player1, List.of(new AnnoyedAltisaur()));
        harness.setLibrary(player1, List.of(skipped, hit));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .containsExactlyInAnyOrder(skipped, hit);
    }

    @Test
    @DisplayName("Cascade puts the whole library back when it exiles no card with lesser mana value")
    void cascadeWithoutQualifyingCardReturnsEntireLibrary() {
        AnnoyedAltisaur first = new AnnoyedAltisaur();
        AnnoyedAltisaur second = new AnnoyedAltisaur();
        harness.setHand(player1, List.of(new AnnoyedAltisaur()));
        harness.setLibrary(player1, List.of(first, second));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(first, second);
        resolveAllTriggers();
        assertThat(findPermanent(player1, "Annoyed Altisaur")).isNotNull();
    }

    @Test
    @CardUsed({AnnoyedAltisaur.class, Forest.class, GrizzlyBears.class})
    @DisplayName("Cascade exiles past a land although its mana value is lesser")
    void cascadeSkipsLands() {
        Forest land = new Forest();
        GrizzlyBears hit = new GrizzlyBears();
        harness.setHand(player1, List.of(new AnnoyedAltisaur()));
        harness.setLibrary(player1, List.of(land, hit));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards()).containsExactly(hit);

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(land);
    }

    @Test
    @CardUsed({AnnoyedAltisaur.class, GrizzlyBears.class, ManaDrain.class})
    @DisplayName("Cascade still resolves after Annoyed Altisaur is countered in response")
    void cascadeResolvesAfterSpellIsCountered() {
        AnnoyedAltisaur altisaur = new AnnoyedAltisaur();
        AnnoyedAltisaur skipped = new AnnoyedAltisaur();
        GrizzlyBears hit = new GrizzlyBears();
        harness.setHand(player1, List.of(altisaur));
        harness.setLibrary(player1, List.of(skipped, hit));
        harness.addMana(player1, ManaColor.GREEN, 7);
        harness.setHand(player2, List.of(new ManaDrain()));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castCreature(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, altisaur.getId());

        harness.assertInGraveyard(player1, "Annoyed Altisaur");

        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards()).containsExactly(hit);

        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertNotOnBattlefield(player1, "Annoyed Altisaur");
    }

    @Test
    @CardUsed({AnnoyedAltisaur.class, BloodbraidElf.class, GrizzlyBears.class})
    @DisplayName("A spell cast with cascade cascades itself, compared with its own mana value, before Annoyed Altisaur resolves")
    void cascadeIntoAnotherCascadeSpell() {
        BloodbraidElf firstHit = new BloodbraidElf();
        BloodbraidElf skipped = new BloodbraidElf();
        GrizzlyBears secondHit = new GrizzlyBears();
        harness.setHand(player1, List.of(new AnnoyedAltisaur()));
        harness.setLibrary(player1, List.of(firstHit, skipped, secondHit));
        harness.addMana(player1, ManaColor.GREEN, 7);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards()).containsExactly(secondHit);
        harness.assertNotOnBattlefield(player1, "Annoyed Altisaur");

        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Grizzly Bears");
        harness.assertOnBattlefield(player1, "Bloodbraid Elf");
        harness.assertOnBattlefield(player1, "Annoyed Altisaur");
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(skipped);
    }
}
