package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.c.Clone;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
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

@CardUsed({RiveteersProvocateur.class, GrizzlyBears.class, Forest.class, Clone.class})
class RiveteersProvocateurTest extends BaseCardTest {

    @Test
    @DisplayName("A creature card perpetually given blitz and cast for it gains haste, is sacrificed at the next end step and draws a card")
    void etbGrantsBlitzToAChosenCreatureCardWithoutBlitz() {
        Card bears = blitzBearsInHand();

        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreatureWithAlternateCost(player1, 1, List.of());
        resolveAllTriggers();

        Permanent blitzed = findPermanent(player1, "Grizzly Bears");
        assertThat(blitzed.getCard()).isSameAs(bears);
        assertThat(gqs.hasKeyword(gd, blitzed, Keyword.HASTE)).isTrue();

        harness.setLibrary(player1, List.of(new Forest()));
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("A card that perpetually gained blitz is no longer a choice for another Provocateur")
    void perpetuallyBlitzedCardIsNotChosenAgain() {
        harness.setHand(player1, List.of(
                new RiveteersProvocateur(), new RiveteersProvocateur(), new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castCreature(player1, 1);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 1);

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PerpetualCreatureCardChoice.class)).isNull();
    }

    @Test
    @DisplayName("A Clone of a creature cast for its perpetual blitz cost has no haste and is not sacrificed")
    void cloneOfBlitzedCreatureIsNotBlitzed() {
        blitzBearsInHand();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castCreatureWithAlternateCost(player1, 1, List.of());
        resolveAllTriggers();
        Permanent blitzed = findPermanent(player1, "Grizzly Bears");

        harness.castFromHand(player1, new Clone(), "{3}{U}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.handlePermanentChosen(player1, blitzed.getId());

        Permanent clone = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getOriginalCard().getName().equals("Clone"))
                .findFirst().orElseThrow();
        assertThat(gqs.hasKeyword(gd, clone, Keyword.HASTE)).isFalse();

        harness.setLibrary(player1, List.of(new Forest()));
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(clone);
        harness.assertInGraveyard(player1, "Grizzly Bears");
    }

    /** Casts a Provocateur and gives the Grizzly Bears in hand blitz; the hand is then [Provocateur, Bears, Forest]. */
    private Card blitzBearsInHand() {
        harness.setHand(player1, List.of(
                new RiveteersProvocateur(), new RiveteersProvocateur(), new GrizzlyBears(), new Forest()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();

        PendingInteraction.PerpetualCreatureCardChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.PerpetualCreatureCardChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validIndices()).containsExactly(1);
        Card bears = gd.playerHands.get(player1.getId()).get(1);
        harness.handleCardChosen(player1, 1);
        assertThat(gd.playerHands.get(player1.getId()).get(1)).isSameAs(bears);
        return bears;
    }
}
