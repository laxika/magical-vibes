package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Opt;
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

@CardUsed({PrimalWitchstalker.class, Forest.class, GrizzlyBears.class, Opt.class})
class PrimalWitchstalkerTest extends BaseCardTest {

    @Test
    @DisplayName("Mills four cards, then returns a target land card from your graveyard to the battlefield tapped")
    void millsThenReturnsLandTapped() {
        Forest milledLand = new Forest();
        Forest opposingLand = new Forest();
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(opposingLand));
        harness.setLibrary(player1, List.of(milledLand, new Opt(), new Opt(), new Opt()));

        castWitchstalker();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)
                .validCardIds()).containsExactly(milledLand.getId());
        harness.handleMultipleCardsChosen(player1, List.of(milledLand.getId()));
        harness.passBothPriorities();

        Permanent land = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard() == milledLand).findFirst().orElseThrow();
        assertThat(land.isTapped()).isTrue();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(opposingLand);
    }

    @Test
    @DisplayName("Nothing is returned when your graveyard has no land card")
    void noLandNoReturn() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new Opt(), new Opt(), new Opt(), new Opt()));

        castWitchstalker();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(5);
    }

    @Test
    @DisplayName("Milling fewer than four cards doesn't trigger the reflexive return")
    void shortLibraryDoesNotTrigger() {
        harness.setGraveyard(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Opt()));

        castWitchstalker();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    private void castWitchstalker() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new PrimalWitchstalker()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
