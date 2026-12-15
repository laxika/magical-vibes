package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.b.BristlepackSentry;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.rules.CrewHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TheGitrogRavenousRide.class, GrizzlyBears.class, Forest.class, BristlepackSentry.class})
class TheGitrogRavenousRideTest extends BaseCardTest {

    @Test
    @DisplayName("sacrifices a saddler, draws its power, and puts that many lands from hand tapped")
    void sacrificesSaddlerDrawsAndPutsLands() {
        Permanent gitrog = addCreatureReady(player1, new TheGitrogRavenousRide());
        Permanent saddler = addCreatureReady(player1, new GrizzlyBears());
        Forest forestOne = new Forest();
        Forest forestTwo = new Forest();
        harness.setHand(player1, List.of(forestOne, forestTwo));
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears()));

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        assertThat(CrewHistory.creaturesThatSaddled(gd.turnHistory(), gitrog.getId()))
                .containsExactly(saddler.getId());

        declareAttackers(player1, List.of(0));
        resolveCombat();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        harness.handleMultipleCardsChosen(player1, List.of(forestOne.getId(), forestTwo.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(saddler);
        assertThat(gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Forest")))
                .hasSize(2)
                .allMatch(Permanent::isTapped);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2)
                .allMatch(card -> card.getName().equals("Grizzly Bears"));
    }

    @Test
    @DisplayName("Declining the sacrifice keeps the saddler and draws nothing")
    void canDeclineSacrificingSaddler() {
        addCreatureReady(player1, new TheGitrogRavenousRide());
        Permanent saddler = addCreatureReady(player1, new BristlepackSentry());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        declareAttackers(player1, List.of(0));
        resolveCombat();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerBattlefields.get(player1.getId())).contains(saddler);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(3);
    }

    @Test
    @DisplayName("Lands drawn by the ability can be put onto the battlefield in the same resolution")
    void drawsAndChoosesNewlyDrawnLandsWithinOriginalAbility() {
        addCreatureReady(player1, new TheGitrogRavenousRide());
        addCreatureReady(player1, new BristlepackSentry());
        Forest first = new Forest();
        Forest second = new Forest();
        Forest third = new Forest();
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(first, second, third));
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        declareAttackers(player1, List.of(0));
        resolveCombat();
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(first, second, third);
        harness.handleMultipleCardsChosen(player1, List.of(first.getId()));
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(second, third);
        assertThat(findPermanent(player1, "Forest").isTapped()).isTrue();
        harness.assertInGraveyard(player1, "Bristlepack Sentry");
    }
}
