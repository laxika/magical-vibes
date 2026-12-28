package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.e.ExpensiveTaste;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DecadentDragonExpensiveTaste.class, ExpensiveTaste.class, GrizzlyBears.class, Swamp.class})
class DecadentDragonExpensiveTasteTest extends BaseCardTest {

    @Test
    void attackingCreatesTreasure() {
        addCreatureReady(player1, new DecadentDragonExpensiveTaste());

        declareAttackers(List.of(0));
        resolveAllTriggers();

        assertThat(findPermanents(player1, "Treasure")).hasSize(1);
    }

    @Test
    void adventureExilesTopCardsAndLetsItsControllerCastThemLater() {
        GrizzlyBears first = new GrizzlyBears();
        GrizzlyBears second = new GrizzlyBears();
        DecadentDragonExpensiveTaste card = new DecadentDragonExpensiveTaste();
        harness.setLibrary(player2, List.of(first, second));
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.findExiledCard(first.getId()).faceDown()).isTrue();
        assertThat(gd.findExiledCard(second.getId()).faceDown()).isTrue();
        assertThat(ExilePlayPermissions.holders(gd))
                .containsEntry(first.getId(), player1.getId())
                .containsEntry(second.getId(), player1.getId());

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castFromExile(player1, first.getId());
        harness.passBothPriorities();

        assertThat(findPermanents(player1, "Grizzly Bears")).hasSize(1);
        assertThat(gd.findExiledCard(first.getId())).isNull();
        assertThat(gd.findExiledCard(second.getId())).isNotNull();
    }

    @Test
    void adventureCannotTargetItsController() {
        DecadentDragonExpensiveTaste card = new DecadentDragonExpensiveTaste();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castAdventure(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void adventureCanPlayAnExiledLandButCannotExceedTheLandPlayLimit() {
        Swamp first = new Swamp();
        Swamp second = new Swamp();
        harness.setLibrary(player2, List.of(first, second));
        harness.setHand(player1, List.of(new DecadentDragonExpensiveTaste()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.castFromExile(player1, first.getId());

        harness.assertOnBattlefield(player1, "Swamp");
        assertThat(gd.findExiledCard(first.getId())).isNull();
        assertThatThrownBy(() -> harness.castFromExile(player1, second.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.findExiledCard(second.getId())).isNotNull();
    }

    @Test
    void adventureWithOnlyOneLibraryCardStillAllowsPlayingItAfterCastingTheDragon() {
        Swamp stolen = new Swamp();
        DecadentDragonExpensiveTaste dragon = new DecadentDragonExpensiveTaste();
        harness.setLibrary(player2, List.of(stolen));
        harness.setHand(player1, List.of(dragon));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.findExiledCard(stolen.getId()).faceDown()).isTrue();
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castFromExile(player1, dragon.getId());
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Decadent Dragon");

        harness.castFromExile(player1, stolen.getId());

        harness.assertOnBattlefield(player1, "Swamp");
        assertThat(gd.findExiledCard(stolen.getId())).isNull();
    }

    @Test
    void adventureResolvesAgainstAnEmptyLibraryAndStillExilesTheDragon() {
        DecadentDragonExpensiveTaste dragon = new DecadentDragonExpensiveTaste();
        harness.setLibrary(player2, List.of());
        harness.setHand(player1, List.of(dragon));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAdventure(player1, 0, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.findExiledCard(dragon.getId())).isNotNull();
        assertThat(ExilePlayPermissions.holders(gd)).containsEntry(dragon.getId(), player1.getId());
        harness.assertNotInGraveyard(player1, "Decadent Dragon");
    }

    @Test
    void controllerCanStillLookAtTheFaceDownLandAfterUsingTheirLandPlay() {
        Swamp stolen = new Swamp();
        harness.setLibrary(player2, List.of(stolen));
        harness.setHand(player1, List.of(new DecadentDragonExpensiveTaste()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        gd.payLandDrop(player1.getId());

        harness.castAdventure(player1, 0, player2.getId());
        harness.passBothPriorities();
        harness.clearMessages();
        harness.publishState();

        assertThat(harness.getConn1().getMessagesContaining("\"name\":\"Swamp\""))
                .isNotEmpty();
        assertThat(harness.getConn2().getMessagesContaining("\"name\":\"Swamp\""))
                .isEmpty();
    }
}
