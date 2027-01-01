package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.cards.c.Concentrate;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.CastExiledCardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A spell cast while something resolves: which card is asked first, and the steps after the cast wait for all of it. */
@CardUsed({Concentrate.class, HillGiant.class, KazanduMammoth.class, Shock.class})
class CastWhileResolvingStepsTest extends BaseCardTest {

    private static final CardEffect MAY_CAST_FROM_GRAVEYARD = new CastCardEffect(
            new CardNotPredicate(new CardTypePredicate(CardType.LAND)), GraveyardSearchScope.CONTROLLERS_GRAVEYARD,
            new CardAnyOfPredicate(List.of()), false, true);
    private static final CardEffect GAIN_ONE_LIFE = new GainLifeEffect(1);

    @BeforeEach
    void turn() {
        harness.forceActivePlayer(player1);
        harness.setHand(player1, List.of());
    }

    private StackEntry resolve(CardEffect... effects) {
        StackEntry entry = TestStackDoor.triggered(new HillGiant(), player1.getId(), "Test ability",
                new ArrayList<>(List.of(effects)));
        gd.stack.add(entry);
        harness.passBothPriorities();
        return entry;
    }

    @Test
    @DisplayName("The step after the cast comes once the chosen spell has its target, with the spell still on the stack")
    void restWaitsForTheCastSpellsQuestions() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock, new Concentrate()));
        StackEntry entry = resolve(MAY_CAST_FROM_GRAVEYARD, GAIN_ONE_LIFE);

        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.assertLife(player1, 20);
        harness.handleMayAbilityChosen(player1, true);
        harness.assertLife(player1, 20);
        harness.handlePermanentChosen(player1, player2.getId());

        harness.assertLife(player1, 21);
        assertThat(gd.stack).singleElement()
                .satisfies(spell -> assertThat(spell.getCard().getId()).isEqualTo(shock.getId()));
        harness.assertLife(player2, 20);
        assertThat(entry.getTargetId()).as("the chosen card is no target").isNull();
    }

    @Test
    @DisplayName("The step after the cast comes also when the chosen card isn't cast")
    void restFollowsADeclinedCast() {
        Shock shock = new Shock();
        harness.setGraveyard(player1, List.of(shock, new Concentrate()));
        resolve(MAY_CAST_FROM_GRAVEYARD, GAIN_ONE_LIFE);

        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.handleMayAbilityChosen(player1, false);

        harness.assertLife(player1, 21);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("With no card to cast, nothing is asked and the next step follows")
    void restFollowsWithoutACardToCast() {
        harness.setGraveyard(player1, List.of());
        resolve(MAY_CAST_FROM_GRAVEYARD, GAIN_ONE_LIFE);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("The face a suspended card is played as is asked once, and a copy of the game keeps its own answer")
    void suspendedCardsFaceIsAskedOnce() {
        Card mammoth = new KazanduMammoth();
        mammoth.setOwnerId(player1.getId());
        gd.addToExile(player1.getId(), mammoth);
        resolve(new CastExiledCardWithoutPayingManaCostEffect(mammoth.getId(), false, true), GAIN_ONE_LIFE);

        GameData copy = gd.simulationCopy();
        harness.assertLife(player1, 20);
        harness.handleListChoice(player1, "Play Kazandu Valley");

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertOnBattlefield(player1, "Kazandu Valley");
        harness.assertLife(player1, 21);
        assertThat(copy.interaction.activeInteraction()).isInstanceOf(PendingInteraction.ColorChoice.class);
        assertThat(copy.findExiledCard(mammoth.getId())).isNotNull();
        assertThat(copy.pendingEffectResolutionEntry.getEffectsToResolve()).hasSize(2);
    }
}
