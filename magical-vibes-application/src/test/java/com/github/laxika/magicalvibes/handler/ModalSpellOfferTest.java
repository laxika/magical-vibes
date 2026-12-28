package com.github.laxika.magicalvibes.handler;

import com.github.laxika.magicalvibes.cards.g.GloriousAnthem;
import com.github.laxika.magicalvibes.cards.h.HullBreach;
import com.github.laxika.magicalvibes.cards.m.MagusOfTheFuture;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A mode without a legal target can't be chosen (CR 700.2a), so neither can a spell with no other mode be cast. */
@CardUsed({GloriousAnthem.class, HullBreach.class, MagusOfTheFuture.class, Ornithopter.class, WearTear.class})
@DisplayName("Which modal spells are offered as playable")
class ModalSpellOfferTest extends BeginCastMessageTestBase {

    @BeforeEach
    void manaForHullBreach() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.GREEN, 1);
    }

    private GameStateMessage published() {
        return harness.publishedGameState(player1);
    }

    @Test
    @DisplayName("One whose every mode needs a target isn't offered from the hand while none has one")
    void noModeWithATarget() {
        harness.setHand(player1, List.of(new HullBreach()));

        assertThat(published().playableCardIndices()).isEmpty();
        assertThat(published().potentialPlayableCardIndices()).isEmpty();
    }

    @Test
    @DisplayName("One with a target for a single mode is offered from the hand, and begins")
    void oneModeWithATarget() throws Exception {
        harness.addToBattlefield(player2, new Ornithopter());
        harness.setHand(player1, List.of(new HullBreach()));

        assertThat(published().playableCardIndices()).containsExactly(0);
        click(player1, 0);

        assertNoError();
        assertThat(gd.interaction.isAwaitingInput() || !gd.stack.isEmpty()).isTrue();
    }

    @Test
    @DisplayName("One that needs two modes is offered only while two together have their targets")
    void twoModesWithTargets() {
        ChooseOneEffect chooseOne = (ChooseOneEffect) new HullBreach().getSpellEffects().getFirst();
        Card chooseTwo = new Card();
        chooseTwo.setName("Twofold Breach");
        chooseTwo.setType(CardType.SORCERY);
        chooseTwo.setManaCost("{R}{G}");
        chooseTwo.addSpellEffect(chooseOne.withChoiceCount(2, 2));
        harness.setHand(player1, List.of(chooseTwo));
        harness.addToBattlefield(player2, new Ornithopter());

        assertThat(published().playableCardIndices()).isEmpty();

        harness.addToBattlefield(player2, new GloriousAnthem());
        assertThat(published().playableCardIndices()).containsExactly(0);
    }

    @Test
    @DisplayName("A half of a split card is offered from the graveyard only for a target of its own")
    void halfOfASplitCardFromTheGraveyard() {
        gd.addFloatingEffect(FloatingContinuousEffect.onCard("Test", null, player1.getId(),
                new GameData.GraveyardCardPlayGrant(player1.getId(), false), putWearTearInGraveyard().getId(),
                Zone.GRAVEYARD, Duration.UNTIL_END_OF_TURN));

        // Its red and green mana pays for Wear, which destroys an artifact, and not for Tear.
        harness.addToBattlefield(player2, new GloriousAnthem());
        assertThat(published().playableFlashbackIndices()).isEmpty();

        harness.addToBattlefield(player2, new Ornithopter());
        assertThat(published().playableFlashbackIndices()).isNotEmpty();
    }

    private Card putWearTearInGraveyard() {
        Card card = new WearTear();
        harness.setGraveyard(player1, List.of(card));
        return card;
    }

    @Test
    @DisplayName("One on top of the library is offered from there only while a mode has a target")
    void fromTheLibraryTop() {
        harness.addToBattlefield(player1, new MagusOfTheFuture());
        harness.setLibrary(player1, List.of(new HullBreach()));

        assertThat(published().playableLibraryTopCards()).isEmpty();

        harness.addToBattlefield(player2, new Ornithopter());
        assertThat(published().playableLibraryTopCards()).hasSize(1);
    }
}
