package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.c.Counterspell;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({LastMarchOfTheEnts.class, Counterspell.class, Forest.class, GrizzlyBears.class, SerraAngel.class, Clone.class})
class LastMarchOfTheEntsTest extends BaseCardTest {

    @Test
    @DisplayName("Draws based on the greatest toughness and puts any number of creatures from hand onto the battlefield")
    void drawsAndPutsCreaturesFromHandOntoBattlefield() {
        SerraAngel battlefieldAngel = new SerraAngel();
        harness.addToBattlefield(player1, battlefieldAngel);

        LastMarchOfTheEnts spell = new LastMarchOfTheEnts();
        GrizzlyBears bears = new GrizzlyBears();
        SerraAngel handAngel = new SerraAngel();
        Forest forest = new Forest();
        harness.setHand(player1, List.of(spell, bears, handAngel, forest));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.castAndResolveSorcery(player1, 0, List.of());

        assertThat(harness.offeredHandCardIds()).containsExactlyInAnyOrder(bears.getId(), handAngel.getId())
                .doesNotContain(forest.getId());

        harness.handleHandCardsChosen(player1, bears, handAngel);

        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName)
                .containsOnly("Forest").hasSize(5);
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard)
                .contains(battlefieldAngel, bears, handAngel);
    }

    @Test
    @DisplayName("Cannot be countered")
    void cannotBeCountered() {
        harness.addToBattlefield(player1, new SerraAngel());

        LastMarchOfTheEnts spell = new LastMarchOfTheEnts();
        Forest forest = new Forest();
        harness.setHand(player1, List.of(spell));
        harness.setLibrary(player1, List.of(forest, new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 8);

        Counterspell counterspell = new Counterspell();
        harness.setHand(player2, List.of(counterspell));
        harness.addMana(player2, ManaColor.BLUE, 2);

        harness.castSorcery(player1, 0);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, spell.getId());
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(forest);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(spell);
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(counterspell);
    }

    @Test
    void putsCreaturesFromHandEvenWithoutControlledCreatures() {
        GrizzlyBears bears = new GrizzlyBears();
        Forest libraryCard = new Forest();
        harness.addToBattlefield(player2, new SerraAngel());
        harness.setHand(player1, List.of(new LastMarchOfTheEnts(), bears));
        harness.setLibrary(player1, List.of(libraryCard));
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleHandCardsChosen(player1, bears);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard)
                .containsExactly(bears);
    }

    @Test
    void canPutNewlyDrawnCreaturesOntoBattlefield() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        SerraAngel drawnAngel = new SerraAngel();
        Forest drawnForest = new Forest();
        harness.setHand(player1, List.of(new LastMarchOfTheEnts()));
        harness.setLibrary(player1, List.of(drawnAngel, drawnForest));
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleHandCardsChosen(player1, drawnAngel);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawnForest);
        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(Permanent::getCard)
                .contains(drawnAngel);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    void canDeclineToPutAnyCreaturesOntoBattlefield() {
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new LastMarchOfTheEnts(), bears));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleHandCardsChosen(player1);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    void usesGreatestToughnessAtResolutionRatherThanCasting() {
        harness.addToBattlefield(player1, new SerraAngel());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new LastMarchOfTheEnts()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.castSorcery(player1, 0);
        gd.playerBattlefields.get(player1.getId()).remove(0);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("The opponent is not told which creature cards in hand could be put onto the battlefield")
    void offeredCardsStayHidden() {
        harness.addToBattlefield(player1, new SerraAngel());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(new LastMarchOfTheEnts(), bears));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.castAndResolveSorcery(player1, 0, List.of());

        assertThat(harness.offeredHandCardIds())
                .containsExactly(bears.getId());
        assertHiddenFrom(player2, bears);
    }

    @Test
    @DisplayName("Clone put with another creature can only copy a creature already on the battlefield")
    void clonePutWithACreatureCannotCopyIt() {
        Permanent angel = harness.addToBattlefieldAndReturn(player2, new SerraAngel());
        Card bears = new GrizzlyBears();
        Card clone = new Clone();
        harness.setHand(player1, List.of(new LastMarchOfTheEnts(), bears, clone));
        harness.addMana(player1, ManaColor.GREEN, 8);

        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.handleHandCardsChosen(player1, bears, clone);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class).validIds())
                .containsExactly(angel.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.handlePermanentChosen(player1, angel.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).extracting(permanent -> permanent.getCard().getName())
                .containsExactlyInAnyOrder("Grizzly Bears", "Serra Angel");
    }
}
