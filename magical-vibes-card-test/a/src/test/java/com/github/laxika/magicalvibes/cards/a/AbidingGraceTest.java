package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EliteVanguard;
import com.github.laxika.magicalvibes.cards.b.BoneShards;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.g.GroundSeal;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.ProteanHydra;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AbidingGrace.class, EliteVanguard.class, GrizzlyBears.class, BoneShards.class, Ornithopter.class,
        GroundSeal.class, ProteanHydra.class})
class AbidingGraceTest extends BaseCardTest {

    private static final String GAIN_LIFE = "You gain 1 life";
    private static final String RETURN_CREATURE =
            "Return target creature card with mana value 1 from your graveyard to the battlefield";

    @Test
    @DisplayName("Gain-life mode gains 1 life at your end step")
    void gainsLifeAtEndStep() {
        harness.addToBattlefield(player1, new AbidingGrace());
        harness.setLife(player1, 20);

        advanceToEndStep(player1);
        harness.handleListChoice(player1, GAIN_LIFE);
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(21);
    }

    @Test
    @DisplayName("Reanimation mode returns a mana-value-one creature from the graveyard")
    void returnsOneManaCreature() {
        EliteVanguard creature = new EliteVanguard();
        harness.addToBattlefield(player1, new AbidingGrace());
        harness.setGraveyard(player1, List.of(creature));

        advanceToEndStep(player1);
        harness.handleListChoice(player1, RETURN_CREATURE);
        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        assertThat(findPermanent(player1, "Elite Vanguard")).isNotNull();
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Reanimation mode cannot target a creature with mana value greater than one")
    void rejectsCreatureWithHigherManaValue() {
        harness.addToBattlefield(player1, new AbidingGrace());
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));

        advanceToEndStep(player1);
        assertThatThrownBy(() -> harness.handleListChoice(player1, RETURN_CREATURE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Only your mana-value-one creature cards are offered as targets")
    void filtersGraveyardTargets() {
        EliteVanguard creature = new EliteVanguard();
        harness.addToBattlefield(player1, new AbidingGrace());
        harness.setGraveyard(player1, List.of(creature, new Ornithopter(), new BoneShards(), new GrizzlyBears()));
        harness.setGraveyard(player2, List.of(new EliteVanguard()));

        advanceToEndStep(player1);
        harness.handleListChoice(player1, RETURN_CREATURE);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        PendingInteraction.MultiGraveyardChoice choice =
                (PendingInteraction.MultiGraveyardChoice) gd.interaction.activeInteraction();
        assertThat(choice.cards()).containsExactly(creature);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Elite Vanguard");
        harness.assertNotOnBattlefield(player2, "Elite Vanguard");
        harness.assertInGraveyard(player2, "Elite Vanguard");
    }

    @Test
    @DisplayName("A target that leaves the graveyard is not returned and does not grant life")
    void targetLeavesGraveyardBeforeResolution() {
        EliteVanguard creature = new EliteVanguard();
        harness.addToBattlefield(player1, new AbidingGrace());
        harness.setLife(player1, 20);
        harness.setGraveyard(player1, List.of(creature));

        advanceToEndStep(player1);
        harness.handleListChoice(player1, RETURN_CREATURE);
        harness.handleMultipleCardsChosen(player1, List.of(creature.getId()));
        harness.setGraveyard(player1, List.of());
        harness.setExile(player1, List.of(creature));
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player1, "Elite Vanguard");
        harness.assertLife(player1, 20);
        assertThat(gd.findExiledCard(creature.getId())).isNotNull();
    }

    @Test
    @DisplayName("Does not trigger during an opponent's end step")
    void doesNotTriggerDuringOpponentsEndStep() {
        harness.addToBattlefield(player1, new AbidingGrace());

        advanceToEndStep(player2);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("Gain-life mode can be chosen while a creature card could be returned, which stays in the graveyard")
    void gainsLifeInsteadOfReturningAvailableCreature() {
        harness.addToBattlefield(player1, new AbidingGrace());
        harness.setLife(player1, 20);
        harness.setGraveyard(player1, List.of(new EliteVanguard()));

        advanceToEndStep(player1);
        harness.handleListChoice(player1, GAIN_LIFE);
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
        harness.assertInGraveyard(player1, "Elite Vanguard");
        harness.assertNotOnBattlefield(player1, "Elite Vanguard");
    }

    @Test
    @CardUsed({AbidingGrace.class, ProteanHydra.class})
    @DisplayName("X is 0 in the mana value of a creature card in the graveyard, so an {X}{G} creature can be targeted")
    void offersCreatureWithXInItsManaCost() {
        ProteanHydra creature = new ProteanHydra();
        harness.addToBattlefield(player1, new AbidingGrace());
        harness.setGraveyard(player1, List.of(creature));

        advanceToEndStep(player1);
        harness.handleListChoice(player1, RETURN_CREATURE);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        PendingInteraction.MultiGraveyardChoice choice =
                (PendingInteraction.MultiGraveyardChoice) gd.interaction.activeInteraction();
        assertThat(choice.cards()).containsExactly(creature);
    }

    @Test
    @CardUsed({AbidingGrace.class, EliteVanguard.class, GroundSeal.class})
    @DisplayName("Reanimation mode can't be chosen while cards in graveyards can't be targeted")
    void rejectsReanimationModeUnderGroundSeal() {
        harness.addToBattlefield(player1, new AbidingGrace());
        harness.addToBattlefield(player2, new GroundSeal());
        harness.setLife(player1, 20);
        harness.setGraveyard(player1, List.of(new EliteVanguard()));

        advanceToEndStep(player1);
        assertThatThrownBy(() -> harness.handleListChoice(player1, RETURN_CREATURE))
                .isInstanceOf(IllegalArgumentException.class);

        harness.handleListChoice(player1, GAIN_LIFE);
        harness.passBothPriorities();
        harness.assertLife(player1, 21);
        harness.assertInGraveyard(player1, "Elite Vanguard");
    }

    private void advanceToEndStep(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.END_STEP);
        harness.passBothPriorities();
    }
}
