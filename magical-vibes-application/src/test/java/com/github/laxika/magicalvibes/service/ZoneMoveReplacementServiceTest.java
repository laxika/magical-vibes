package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Humility;
import com.github.laxika.magicalvibes.cards.k.KalitasTraitorOfGhet;
import com.github.laxika.magicalvibes.cards.r.RestInPeace;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MarkTargetCreatureExileInsteadOfDieThisTurnEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.replacement.MoveRider;
import com.github.laxika.magicalvibes.model.replacement.ZoneMoveEvent;
import com.github.laxika.magicalvibes.service.replacement.ZoneMoveReplacementService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GrizzlyBears.class, Humility.class, KalitasTraitorOfGhet.class, RestInPeace.class})
class ZoneMoveReplacementServiceTest extends BaseCardTest {

    private static final List<Destination> ANYWHERE_ELSE = List.of(Destination.graveyard(), Destination.hand(),
            Destination.libraryTop(), Destination.commandZone(), Destination.stack(), Destination.outsideGame());

    private Permanent bears;

    @BeforeEach
    void setUpBears() {
        bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
    }

    private List<MoveOutcome> outcomes(Permanent permanent, Destination destination) {
        return GameTestEngineContext.get().getBean(ZoneMoveReplacementService.class).outcomes(gd,
                ZoneMoveEvent.ofPermanent(permanent, player1.getId(), player1.getId(), destination));
    }

    private List<Destination> destinations(Permanent permanent, Destination destination) {
        return outcomes(permanent, destination).stream().map(MoveOutcome::destination).toList();
    }

    @Test
    @DisplayName("A move nothing replaces has one outcome, the move itself")
    void unreplacedMove() {
        for (Destination destination : ANYWHERE_ELSE) {
            assertThat(destinations(bears, destination)).containsExactly(destination);
        }
    }

    @Test
    @DisplayName("An exile-if-it-leaves replacement applies to every move but one to exile, even after the abilities are lost")
    void exileIfItLeaves() {
        harness.addToBattlefield(player2, new Humility());
        bears.setExileIfLeavesBattlefield(true);

        for (Destination destination : ANYWHERE_ELSE) {
            assertThat(destinations(bears, destination)).containsExactly(Destination.exile());
        }
        Destination exiledElsewhere = Destination.exiledWith(player1.getId());
        assertThat(destinations(bears, exiledElsewhere)).containsExactly(exiledElsewhere);
    }

    @Test
    @DisplayName("Exile instead of dying this turn doesn't replace a return to hand")
    void exileInsteadOfDying() {
        harness.inMutationScope(() -> gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test", null,
                player1.getId(), new MarkTargetCreatureExileInsteadOfDieThisTurnEffect(), bears.getId(),
                Duration.UNTIL_END_OF_TURN)));

        assertThat(destinations(bears, Destination.graveyard())).containsExactly(Destination.exile());
        assertThat(destinations(bears, Destination.hand())).containsExactly(Destination.hand());
    }

    @Test
    @DisplayName("Replacements that do the same thing are one outcome, so nobody is asked")
    void equalReplacementsAreOneOutcome() {
        harness.addToBattlefield(player1, new RestInPeace());
        harness.addToBattlefield(player2, new RestInPeace());
        harness.inMutationScope(() -> bears.setCounterCount(CounterType.FINALITY, 1));

        assertThat(destinations(bears, Destination.graveyard())).containsExactly(Destination.exile());
    }

    @Test
    @DisplayName("A plain exile is offered before the one that makes a token for the opponent")
    void plainExileComesFirst() {
        harness.addToBattlefield(player1, new RestInPeace());
        harness.addToBattlefield(player2, new KalitasTraitorOfGhet());

        List<MoveOutcome> outcomes = outcomes(bears, Destination.graveyard());

        assertThat(outcomes).extracting(MoveOutcome::key).containsExactly("0", "1");
        assertThat(outcomes).extracting(MoveOutcome::destination)
                .containsExactly(Destination.exile(), Destination.exile());
        assertThat(outcomes.getFirst().riders()).isEmpty();
        assertThat(outcomes.getLast().riders(MoveRider.OpponentReplacement.class)).hasSize(1);
    }
}
