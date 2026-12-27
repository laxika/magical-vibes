package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.c.CrazedGoblin;
import com.github.laxika.magicalvibes.cards.d.DarksteelCitadel;
import com.github.laxika.magicalvibes.cards.d.DarksteelIngot;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Scrounge.class, DarksteelIngot.class, DarksteelCitadel.class, CrazedGoblin.class})
class ScroungeTest extends BaseCardTest {

    private void cast(UUID targetPlayerId) {
        harness.setHand(player1, List.of(new Scrounge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castAndResolveSorcery(player1, 0, targetPlayerId);
    }

    @Test
    @DisplayName("The targeted opponent chooses an artifact card to put onto the caster's battlefield")
    void targetedOpponentChoosesArtifact() {
        var firstArtifact = new DarksteelIngot();
        var secondArtifact = new DarksteelCitadel();
        var nonArtifact = new CrazedGoblin();
        harness.setGraveyard(player2, List.of(nonArtifact, firstArtifact, secondArtifact));

        cast(player2.getId());

        PendingInteraction.MultiGraveyardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.cards()).containsExactly(firstArtifact, secondArtifact);

        harness.handleMultipleCardsChosen(player2, List.of(choice.cards().get(1).getId()));

        harness.assertOnBattlefield(player1, "Darksteel Citadel");
        harness.assertNotInGraveyard(player2, "Darksteel Citadel");
        harness.assertInGraveyard(player2, "Crazed Goblin");
        harness.assertInGraveyard(player2, "Darksteel Ingot");
    }

    @Test
    @DisplayName("A single artifact is put onto the battlefield without a choice")
    void singleArtifactIsChosenAutomatically() {
        harness.setGraveyard(player2, List.of(new DarksteelIngot()));

        cast(player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.assertOnBattlefield(player1, "Darksteel Ingot");
        harness.assertNotInGraveyard(player2, "Darksteel Ingot");
    }

    @Test
    @DisplayName("The spell does nothing when the targeted opponent has no artifact cards")
    void noArtifactDoesNothing() {
        harness.setGraveyard(player2, List.of(new CrazedGoblin()));

        cast(player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.assertInGraveyard(player2, "Crazed Goblin");
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Only the targeted opponent may choose, and the choice cannot be declined")
    void opponentMustChooseAnArtifact() {
        Card ingot = new DarksteelIngot();
        harness.setGraveyard(player2, List.of(ingot, new DarksteelCitadel()));

        cast(player2.getId());

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(ingot.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2, List.of()))
                .isInstanceOf(IllegalStateException.class);

        harness.handleMultipleCardsChosen(player2, List.of(ingot.getId()));

        harness.assertOnBattlefield(player1, "Darksteel Ingot");
        harness.assertNotOnBattlefield(player2, "Darksteel Ingot");
        harness.assertNotInGraveyard(player2, "Darksteel Ingot");
        harness.assertInGraveyard(player2, "Darksteel Citadel");
        harness.assertInGraveyard(player1, "Scrounge");
    }

    @Test
    @DisplayName("Artifacts in the caster's graveyard are not eligible")
    void ignoresCastersGraveyard() {
        harness.setGraveyard(player1, List.of(new DarksteelIngot()));
        harness.setGraveyard(player2, List.of(new CrazedGoblin()));

        cast(player2.getId());

        harness.assertInGraveyard(player1, "Darksteel Ingot");
        harness.assertNotOnBattlefield(player1, "Darksteel Ingot");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
    }

    @Test
    @DisplayName("An artifact that enters the graveyard before resolution can be chosen")
    void usesGraveyardAtResolution() {
        harness.setGraveyard(player2, List.of());
        harness.setHand(player1, List.of(new Scrounge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castSorcery(player1, 0, player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        harness.setGraveyard(player2, List.of(new DarksteelIngot()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Darksteel Ingot");
        harness.assertNotOnBattlefield(player2, "Darksteel Ingot");
        harness.assertNotInGraveyard(player2, "Darksteel Ingot");
        harness.assertInGraveyard(player1, "Scrounge");
    }

    @Test
    @DisplayName("An empty opponent graveyard is a legal target and the spell does nothing")
    void emptyGraveyardDoesNothing() {
        harness.setGraveyard(player2, List.of());

        cast(player2.getId());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class)).isNull();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Scrounge");
    }

    @Test
    @DisplayName("The spell cannot target its controller")
    void cannotTargetSelf() {
        harness.setHand(player1, List.of(new Scrounge()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
