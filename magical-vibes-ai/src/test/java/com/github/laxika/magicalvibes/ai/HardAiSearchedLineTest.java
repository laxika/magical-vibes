package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.ai.simulation.MCTSEngine;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction;
import com.github.laxika.magicalvibes.ai.simulation.SimulationAction.AnswerCastStep;
import com.github.laxika.magicalvibes.cards.a.AlrundGodOfTheCosmos;
import com.github.laxika.magicalvibes.cards.b.BasrisAegis;
import com.github.laxika.magicalvibes.cards.c.ConsultTheNecrosages;
import com.github.laxika.magicalvibes.cards.f.FlameSlash;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HeartflameDuelist;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.PincerSpider;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.StandardBearer;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastStep;
import com.github.laxika.magicalvibes.model.DeckFormat;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;

@Tag("scryfall")
@DisplayName("The Hard AI casts from hand the way its search settled on")
class HardAiSearchedLineTest {

    private GameTestHarness harness;
    private Player player1;
    private Player player2;
    private GameData gd;

    @BeforeEach
    void playerOnesFirstMainPhase() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.setHand(player2, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    private void lands(int count, Supplier<Card> land) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, land.get());
        }
    }

    private static AnswerCastStep option(CastStep step, String key) {
        return new AnswerCastStep(step, new InteractionAnswer.ListOptionChosen(key));
    }

    private static AnswerCastStep target(UUID id) {
        return new AnswerCastStep(CastStep.TARGETS, new InteractionAnswer.PermanentChosen(id));
    }

    private StackEntry castAlong(Card card, AnswerCastStep... line) {
        harness.setHand(player1, List.of(card));
        return castAlong(true, new SimulationAction.BeginCast(0), line);
    }

    /**
     * Lets the AI act once with a search that chooses {@code chosen} and settles on {@code line}; with
     * {@code commanderFirst} it first casts a commander without a search, as it does in a game.
     */
    private StackEntry castAlong(boolean commanderFirst, SimulationAction.BeginCast chosen, AnswerCastStep... line) {
        actAlong(commanderFirst, chosen, line);
        assertThat(gd.stack).hasSize(1);
        return gd.stack.getFirst();
    }

    private void actAlong(boolean commanderFirst, SimulationAction.BeginCast chosen, AnswerCastStep... line) {
        MCTSEngine search = Mockito.mock(MCTSEngine.class);
        Mockito.when(search.search(any(), any(), anyInt(), any())).thenReturn(chosen);
        Mockito.when(search.lastBestLine()).thenReturn(List.of(line));
        HardAiDecisionEngine ai = new HardAiDecisionEngine(gd.id, player1, harness.getGameRegistry(),
                harness.getGameService(), harness.getGameQueryService(), harness.getBlockLegalityService(),
                harness.getCombatAttackService(), harness.getGameActionAvailabilityService(),
                harness.getCastingCostService(), harness.getCastingPermissionService(),
                harness.getTargetValidationService(), harness.getTargetLegalityService()) {
            @Override
            protected boolean tryCastCommander(GameData gameData) {
                return commanderFirst && super.tryCastCommander(gameData);
            }
        };
        ai.setMctsEngine(search);

        ai.handleEvent(AiDecisionKind.GAME_STATE);

        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Chooses the mode and the target of the searched line, not those it would plan")
    void replaysModeAndTarget() {
        lands(2, Island::new);
        lands(2, Swamp::new);

        StackEntry consult = castAlong(new ConsultTheNecrosages(),
                option(CastStep.MODES, "Target player discards two cards"), target(player2.getId()));

        assertThat(consult.getEffectsToResolve()).hasOnlyElementsOfType(DiscardEffect.class);
        assertThat(consult.getTargetId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Chooses fewer targets than it would plan when the searched line does")
    void replaysTheNumberOfTargets() {
        lands(4, Plains::new);
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player1, new HillGiant());

        StackEntry aegis = castAlong(new BasrisAegis(), new AnswerCastStep(CastStep.TARGETS,
                new InteractionAnswer.PermanentsChosen(List.of(bears.getId()))));

        assertThat(aegis.getTargetIds()).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("Doesn't pay a kicker the searched line declines")
    void declinesTheKicker() {
        lands(6, Forest::new);

        StackEntry spider = castAlong(new PincerSpider(), option(CastStep.KICKER, "Don't pay the kicker cost"));

        assertThat(spider.isKicked()).isFalse();
    }

    @Test
    @DisplayName("Pays the kicker it can when the searched line says nothing about it")
    void answersForItselfWhereTheLineEnds() {
        lands(6, Forest::new);

        assertThat(castAlong(new PincerSpider()).isKicked()).isTrue();
    }

    @Test
    @DisplayName("Casts the Adventure of a creature card when the searched line chose that face")
    void replaysTheFace() {
        lands(3, Mountain::new);
        lands(1, Plains::new);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        StackEntry slash = castAlong(new HeartflameDuelist(), option(CastStep.FACE, "Cast Heartflame Slash"),
                target(bears.getId()));

        assertThat(slash.isCastWithAdventure()).isTrue();
        assertThat(slash.getTargetId()).isEqualTo(bears.getId());
    }

    @Test
    @DisplayName("Chooses a target for the searched face itself when the line doesn't say which")
    void choosesTheTargetOfASearchedFace() {
        lands(3, Mountain::new);
        lands(1, Plains::new);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        StackEntry slash = castAlong(new HeartflameDuelist(), option(CastStep.FACE, "Cast Heartflame Slash"));

        assertThat(slash.isCastWithAdventure()).isTrue();
        assertThat(slash.getTargetId()).isEqualTo(bears.getId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Alrund, God of the Cosmos", "Hakka, Whispering Raven"})
    @DisplayName("Casts the face of a modal double-faced card the searched line chose, either one")
    void replaysTheFaceOfAModalDoubleFacedCard(String face) {
        lands(5, Island::new);

        StackEntry cast = castAlong(new AlrundGodOfTheCosmos(), option(CastStep.FACE, "Cast " + face));

        assertThat(cast.getCard().getName()).isEqualTo(face);
    }

    @Test
    @DisplayName("Plays the land side of a creature // land card when the searched line chose that face")
    void replaysTheLandFace() {
        lands(3, Forest::new);
        harness.setHand(player1, List.of(new KazanduMammoth()));

        actAlong(true, new SimulationAction.BeginCast(0), option(CastStep.FACE, "Play Kazandu Valley"));

        harness.assertOnBattlefield(player1, "Kazandu Valley");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().getName().equals("Forest"))
                .hasSize(3).noneMatch(Permanent::isTapped);
    }

    @Test
    @DisplayName("Targets the Flagbearer its spell must target when the searched line names another creature")
    void plansWhereTheEngineRefusesTheSearchedTarget() {
        lands(1, Mountain::new);
        Permanent giant = harness.addToBattlefieldAndReturn(player2, new HillGiant());
        Permanent bearer = harness.addToBattlefieldAndReturn(player2, new StandardBearer());

        StackEntry slash = castAlong(new FlameSlash(), target(giant.getId()));

        assertThat(slash.getTargetId()).isEqualTo(bearer.getId());
    }

    @Test
    @DisplayName("Makes its own choices when the searched line names a mode the spell doesn't offer")
    void plansWhereTheLineIsNotOffered() {
        lands(2, Island::new);
        lands(2, Swamp::new);

        StackEntry consult = castAlong(new ConsultTheNecrosages(), option(CastStep.MODES, "Destroy target land"));

        assertThat(consult.getTargetId()).isNotNull();
    }

    @Test
    @DisplayName("Casts the commander its search chose, not the first one it could cast")
    void castsTheSearchedCommander() {
        lands(6, Forest::new);
        PincerSpider first = new PincerSpider();
        PincerSpider second = new PincerSpider();
        gd.format = DeckFormat.COMMANDER;
        for (Card commander : List.of(first, second)) {
            commander.setOwnerId(player1.getId());
            gd.addCommander(player1.getId(), commander);
        }
        gd.playerCommandZones.put(player1.getId(), new ArrayList<>(List.of(first, second)));
        harness.setHand(player1, List.of(new GrizzlyBears()));

        StackEntry cast = castAlong(false, new SimulationAction.BeginCast(-1, second.getId(), null, null),
                option(CastStep.KICKER, "Don't pay the kicker cost"));

        assertThat(cast.getCard().getId()).isEqualTo(second.getId());
        assertThat(cast.isKicked()).isFalse();
    }
}
