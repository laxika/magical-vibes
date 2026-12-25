package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.cards.a.AinokSurvivalist;
import com.github.laxika.magicalvibes.cards.e.ExaltedAngel;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeSacrificedEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ControlPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.CreateEmblemEffect;
import com.github.laxika.magicalvibes.model.effect.DraftCardFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.DraftFromSpellbookEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.networking.model.GrantedAbilityView;
import com.github.laxika.magicalvibes.networking.model.ModifierLineView;
import com.github.laxika.magicalvibes.networking.model.PermanentView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Player 1 controls two face-down permanents of different cards, Exalted Angel and Ainok Survivalist. Text every
 * player reads on the board, which names where an effect came from, names each of them to player 1, so they can tell
 * their effects apart (CR 708.5, 708.6), and to the player controlling player 1 (CR 724.4), while player 2's board,
 * everything player 2 is sent and the log as every player reads it name neither.
 */
@CardUsed({AinokSurvivalist.class, ExaltedAngel.class, GrizzlyBears.class})
@DisplayName("Board text naming face-down sources")
class FaceDownBoardTextTest extends BaseCardTest {

    private static final String ANGEL = "Exalted Angel";
    private static final String SURVIVALIST = "Ainok Survivalist";

    private Permanent angel;
    private Permanent survivalist;
    private Permanent bears;

    @BeforeEach
    void twoFaceDownPermanents() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        angel = faceDown(player1, new ExaltedAngel());
        survivalist = faceDown(player1, new AinokSurvivalist());
        bears = addCreatureReady(player1, new GrizzlyBears());
        harness.clearMessages();
    }

    @Nested
    @DisplayName("Modifier lines of floating effects")
    class FloatingEffectLines {

        @Test
        @DisplayName("A boost from each face-down permanent's ability names it to its controller only")
        void boostNamesEachSourceToItsController() {
            for (Permanent source : List.of(angel, survivalist)) {
                grantActivated(source, BoostEffect.target(1, 1));
                harness.activateAbilityOfPermanent(player1, source, 0, null, bears.getId());
                harness.passBothPriorities();
            }

            assertThat(modifierSources(player1)).contains(ANGEL, SURVIVALIST);
            assertThat(modifierSources(player2)).doesNotContain(ANGEL, SURVIVALIST).isNotEmpty();
            assertThat(viewOf(player2).modifierLines()).anyMatch(line -> line.power() == 1);
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("The player controlling the source's controller reads its name too")
        void mindControllerReadsTheName() {
            grantActivated(angel, BoostEffect.target(1, 1));
            harness.activateAbilityOfPermanent(player1, angel, 0, null, bears.getId());
            harness.passBothPriorities();
            controlPlayer(player2, player1);

            assertThat(modifierSources(player2)).contains(ANGEL);
        }
    }

    @Nested
    @DisplayName("Granted abilities")
    class GrantedAbilities {

        @Test
        @DisplayName("An ability each face-down permanent granted names it to its controller only")
        void grantNamesEachSourceToItsController() {
            for (Permanent source : List.of(angel, survivalist)) {
                harness.inMutationScope(() -> gd.addFloatingEffect(FloatingContinuousEffect.onPermanent(
                        Permanent.FACE_DOWN_PERMANENT, source.getId(), player1.getId(),
                        new GrantEffectEffect(new CantBeSacrificedEffect(), Subjects.target()), bears.getId(),
                        Duration.UNTIL_END_OF_TURN)));
            }

            assertThat(viewOf(player1).grantedAbilities()).containsExactlyInAnyOrder(
                    new GrantedAbilityView("Can't be sacrificed", ANGEL),
                    new GrantedAbilityView("Can't be sacrificed", SURVIVALIST));
            assertThat(viewOf(player2).grantedAbilities()).containsExactly(
                    new GrantedAbilityView("Can't be sacrificed", Permanent.FACE_DOWN_PERMANENT));
            assertHiddenFrom(player2, angel.getCard(), survivalist.getCard());
        }

        @Test
        @DisplayName("A rule a face-down permanent's ability made names it to its controller only")
        void ruleNamesItsSourceToItsController() {
            harness.inMutationScope(() -> gd.addFloatingEffect(FloatingContinuousEffect.onPermanent(
                    Permanent.FACE_DOWN_PERMANENT, angel.getId(), player1.getId(), new CantBeSacrificedEffect(),
                    bears.getId(), Duration.UNTIL_END_OF_TURN)));

            assertThat(viewOf(player1).grantedAbilities()).containsExactly(
                    new GrantedAbilityView("Can't be sacrificed", ANGEL));
            assertThat(viewOf(player2).grantedAbilities()).containsExactly(
                    new GrantedAbilityView("Can't be sacrificed", Permanent.FACE_DOWN_PERMANENT));
            assertHiddenFrom(player2, angel.getCard());
        }
    }

    @Nested
    @DisplayName("Emblems")
    class Emblems {

        @Test
        @DisplayName("An emblem's boost names the face-down permanent that made it to that permanent's controller only")
        void emblemNamesItsSourceToItsController() {
            grantActivated(angel, new CreateEmblemEffect(
                    List.of(new StaticBoostEffect(1, 1, Set.of(), Subjects.creaturesYouControl())),
                    "Creatures you control get +1/+1."));
            harness.activateAbilityOfPermanent(player1, angel, 0, null, null);
            harness.passBothPriorities();

            assertThat(gd.emblems).hasSize(1);
            assertThat(modifierSources(player1)).contains(ANGEL);
            assertThat(modifierSources(player2)).doesNotContain(ANGEL).isNotEmpty();
            assertHiddenFrom(player2, angel.getCard());
        }
    }

    @Nested
    @DisplayName("Prompts naming a resolving ability's face-down source")
    class SourcePrompts {

        @Test
        @DisplayName("A spellbook draft names its face-down source to its controller")
        void spellbookDraftNamesItsSource() {
            grantActivated(angel, new DraftCardFromSpellbookEffect(
                    List.of(new DraftFromSpellbookEffect.SpellbookCard("2ED", "200"))));
            harness.activateAbilityOfPermanent(player1, angel, 0, null, null);
            harness.passBothPriorities();

            assertThat(harness.promptText(player1)).isEqualTo("Choose a card from " + ANGEL + "'s spellbook.");
            assertThat(gd.gameLog.getLast().renderFor(player1.getId())).contains(ANGEL + "'s spellbook");
            assertHiddenFrom(player2, angel.getCard());
        }

        @Test
        @DisplayName("An exile choice names the face-down source to its controller and not to another chooser")
        void exileChoiceNamesItsSourceToItsControllerOnly() {
            addCreatureReady(player2, new GrizzlyBears());
            addCreatureReady(player2, new GrizzlyBears());
            grantActivated(angel, ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 1,
                    Subjects.allPermanents(), "a permanent you control or a card from your hand").andCardsInTheirHand());
            harness.activateAbilityOfPermanent(player1, angel, 0, null, null);
            harness.passBothPriorities();

            assertThat(harness.promptText(player1)).startsWith(ANGEL + " — choose a permanent you control");
            harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

            assertThat(harness.promptText(player2)).startsWith("a face-down card — choose a permanent you control");
            assertHiddenFrom(player2, angel.getCard());
        }
    }

    /** Grants {@code permanent} "{T}: {@code effect}" until end of turn, as a resolved spell would. */
    private void grantActivated(Permanent permanent, CardEffect effect) {
        harness.inMutationScope(() -> gd.addFloatingEffect(FloatingContinuousEffect.onPermanent("Test grant", null,
                player1.getId(), new GrantActivatedAbilityEffect(
                        new ActivatedAbility(true, null, List.of(effect), "{T}: Do it."), Subjects.target()),
                permanent.getId(), Duration.UNTIL_END_OF_TURN)));
    }

    /** {@code controller} controls {@code controlled} (CR 724.1). */
    private void controlPlayer(Player controller, Player controlled) {
        harness.inMutationScope(() -> gd.putFloatingEffect(FloatingContinuousEffect.onPlayer("Mindslaver", null,
                controller.getId(), new ControlPlayerEffect(controller.getId(), false), controlled.getId(),
                Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN)));
        assertThat(gd.mindControllerPlayerId()).isEqualTo(controller.getId());
    }

    /** The sources of the face-up Grizzly Bears' modifier lines in the game state {@code viewer} is sent. */
    private List<String> modifierSources(Player viewer) {
        return viewOf(viewer).modifierLines().stream().map(ModifierLineView::source).toList();
    }

    /** The face-up Grizzly Bears as the game state {@code viewer} is sent shows it, also on reconnecting. */
    private PermanentView viewOf(Player viewer) {
        GameViewProjectionFactory projection = GameTestEngineContext.get().getBean(GameViewProjectionFactory.class);
        GameStateMessage state = projection.createGameStateMessages(gd, List.of(), List.of(viewer.getId()))
                .get(viewer.getId());
        PermanentView view = find(state.battlefields(), bears.getId());
        assertThat(find(projection.getJoinGame(gd, viewer.getId()).battlefields(), bears.getId())).isEqualTo(view);
        return view;
    }

    private static PermanentView find(List<List<PermanentView>> battlefields, UUID permanentId) {
        return battlefields.stream().flatMap(List::stream).filter(view -> view.id().equals(permanentId))
                .findFirst().orElseThrow();
    }
}
