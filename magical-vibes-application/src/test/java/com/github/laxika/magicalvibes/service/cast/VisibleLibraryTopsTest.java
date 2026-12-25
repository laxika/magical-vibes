package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.cards.f.FieldOfDreams;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GoblinSpy;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.p.PearlLakeWarden;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Whose library's top card a player can see ({@link CastingPermissionService#libraryTopsVisibleTo}, CR 401.5). */
@DisplayName("Which libraries' top cards a player can see")
class VisibleLibraryTopsTest extends BaseCardTest {

    @BeforeEach
    void libraries() {
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new Forest()));
        harness.setLibrary(player2, List.of(new GrizzlyBears(), new Forest()));
    }

    private Set<UUID> visibleTo(Player viewer) {
        return GameTestEngineContext.get().getBean(CastingPermissionService.class)
                .libraryTopsVisibleTo(gd, viewer.getId());
    }

    @Test
    @DisplayName("No player sees a library's top card without an effect that shows it")
    void hiddenWithoutAnEffect() {
        assertThat(visibleTo(player1)).isEmpty();
        assertThat(visibleTo(player2)).isEmpty();
    }

    @Test
    @DisplayName("A player playing with the top card of their library revealed shows it to everyone")
    void revealedToEveryone() {
        harness.addToBattlefield(player2, new GoblinSpy());

        assertThat(visibleTo(player1)).containsExactly(player2.getId());
        assertThat(visibleTo(player2)).containsExactly(player2.getId());
    }

    @Test
    @DisplayName("Players all playing with the top cards of their libraries revealed see each other's")
    void allRevealed() {
        harness.addToBattlefield(player2, new FieldOfDreams());

        assertThat(visibleTo(player1)).containsExactlyInAnyOrder(player1.getId(), player2.getId());
    }

    @Test
    @DisplayName("A player who may look at the top card of their library sees it alone")
    void lookedAtByItsOwnerOnly() {
        harness.addToBattlefield(player1, new PearlLakeWarden());

        assertThat(visibleTo(player1)).containsExactly(player1.getId());
        assertThat(visibleTo(player2)).isEmpty();
    }

    @Test
    @DisplayName("A top card is hidden again once the permanent that showed it is gone")
    void hiddenAgainWhenTheEffectEnds() {
        harness.addToBattlefield(player1, new FutureSight());
        assertThat(visibleTo(player2)).containsExactly(player1.getId());

        gd.playerBattlefields.get(player1.getId()).clear();

        assertThat(visibleTo(player2)).isEmpty();
    }
}
