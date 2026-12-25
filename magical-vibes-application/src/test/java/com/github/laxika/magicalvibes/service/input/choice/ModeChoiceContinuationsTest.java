package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetLegality;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseModeOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.trigger.StackedModalTriggerService;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceService;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetCollector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Mode choice continuations")
class ModeChoiceContinuationsTest {

    private static final ChooseOneEffect.ChooseOneOption GAIN_ONE =
            new ChooseOneEffect.ChooseOneOption("Gain 1 life", new GainLifeEffect(1));
    private static final ChooseOneEffect.ChooseOneOption GAIN_TWO =
            new ChooseOneEffect.ChooseOneOption("Gain 2 life", new GainLifeEffect(2));
    private static final ChooseOneEffect.ChooseOneOption GAIN_THREE =
            new ChooseOneEffect.ChooseOneOption("Gain 3 life", new GainLifeEffect(3));

    private GameData gameData;
    private Player alice;
    private Card source;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        source = new Card();
        source.setName("Modal Source");
    }

    private ListAnswer answer(ChoiceContext context, String key) {
        return ListAnswer.of(new PendingInteraction.ColorChoice(alice.getId(), null, null, context,
                List.of(key), "Choose"), key);
    }

    @Nested
    @DisplayName("Triggered modal choice")
    class TriggeredModal {

        private TriggerChoiceService triggerChoiceService;
        private TriggerTargetLegality triggerTargetLegality;
        private TriggeredModalChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            triggerChoiceService = mock(TriggerChoiceService.class);
            triggerTargetLegality = mock(TriggerTargetLegality.class);
            when(triggerTargetLegality.hasLegalMode(any(), any(), any())).thenReturn(true);
            continuation = new TriggeredModalChoiceContinuation(triggerChoiceService, triggerTargetLegality);
        }

        private ChoiceContext.TriggeredModalChoice choice(ChooseOneEffect effect,
                List<ChooseOneEffect.ChooseOneOption> chosen) {
            StackEntry trigger = TestStackDoor.triggered(source, alice.getId(), "Modal", List.of());
            trigger.setProgress(new TriggerChoices(effect, chosen, null, List.of()));
            return new ChoiceContext.TriggeredModalChoice(trigger);
        }

        @Test
        @DisplayName("Choosing no mode is refused for an ability that must choose one")
        void noModeRefusedWhenMandatory() {
            var ctx = choice(new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO)), List.of());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, ctx,
                    answer(ctx, ChooseOneEffect.NO_MODE_LABEL)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid mode");
        }

        @Test
        @DisplayName("Done is refused before the required number of modes is chosen")
        void doneRefusedBeforeRequiredCount() {
            var ctx = choice(new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO, GAIN_THREE), false, 2, 3), List.of());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, ctx,
                    answer(ctx, ChooseOneEffect.FINISH_MODE_SELECTION)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid mode");
        }

        @Test
        @DisplayName("A mode with no legal target now is refused")
        void modeWithoutLegalTargetRefused() {
            var ctx = choice(new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO)), List.of());
            when(triggerTargetLegality.hasLegalMode(gameData, ctx.triggerRecord(), GAIN_TWO)).thenReturn(false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, ctx, answer(ctx, "Gain 2 life")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Mode has no legal target");
        }

        @Test
        @DisplayName("A mode already chosen for the ability is refused")
        void repeatedModeRefused() {
            var ctx = choice(new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO, GAIN_THREE), false, 1, 3),
                    List.of(GAIN_ONE));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, ctx, answer(ctx, "Gain 1 life")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Mode already chosen");
        }

        @Test
        @DisplayName("A legal mode not yet chosen is accepted and recorded, and the answer ends")
        void legalModeIsRecorded() {
            var ctx = choice(new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO)), List.of());
            when(triggerChoiceService.legalModes(gameData, ctx.triggerRecord())).thenReturn(List.of(GAIN_ONE, GAIN_TWO));

            continuation.validate(gameData, alice, ctx, answer(ctx, "Gain 2 life"));
            Epilogue ending = continuation.apply(gameData, alice, ctx, answer(ctx, "Gain 2 life"));

            assertThat(ending).isEqualTo(Epilogue.FINISH);
            verify(triggerChoiceService).chooseMode(gameData, alice, ctx.triggerRecord(), GAIN_TWO);
        }

        @Test
        @DisplayName("Choosing no mode ends the ability without putting it on the stack")
        void noModeEndsAsTheDefault() {
            var ctx = choice(new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO), true), List.of());

            Epilogue ending = continuation.apply(gameData, alice, ctx, answer(ctx, ChooseOneEffect.NO_MODE_LABEL));

            assertThat(ending).isEqualTo(Epilogue.FINISH);
            verifyNoInteractions(triggerChoiceService);
        }

        @Test
        @DisplayName("Done ends the choice of the ability's modes")
        void doneEndsTheModes() {
            var ctx = choice(new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO, GAIN_THREE), false, 1, 3),
                    List.of(GAIN_THREE, GAIN_ONE));

            Epilogue ending = continuation.apply(gameData, alice, ctx,
                    answer(ctx, ChooseOneEffect.FINISH_MODE_SELECTION));

            assertThat(ending).isEqualTo(Epilogue.FINISH);
            verify(triggerChoiceService).finishModes(gameData, alice, ctx.triggerRecord());
        }
    }

    @Nested
    @DisplayName("Choose mode choice")
    class ChooseMode {

        private GameQueryService gameQueryService;
        private PlayerInputService playerInputService;
        private BattlefieldEntryService battlefieldEntryService;
        private ChooseModeChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            gameQueryService = mock(GameQueryService.class);
            playerInputService = mock(PlayerInputService.class);
            battlefieldEntryService = mock(BattlefieldEntryService.class);
            continuation = new ChooseModeChoiceContinuation(gameQueryService, mock(GameLogService.class),
                    playerInputService, mock(TriggerTargetCollector.class),
                    battlefieldEntryService);
        }

        private ChoiceContext.ChooseModeChoice choice(ChooseOneEffect effect, List<String> chosen,
                boolean asEnters, UUID sourcePermanentId) {
            return new ChoiceContext.ChooseModeChoice(source, alice.getId(), effect, sourcePermanentId, false,
                    chosen, asEnters);
        }

        @Test
        @DisplayName("A mode already chosen for a \"choose two\" is refused")
        void repeatedModeRefused() {
            var ctx = choice(new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO, GAIN_THREE), 2), List.of("Gain 1 life"),
                    false, null);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, ctx, answer(ctx, "Gain 1 life")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Mode already chosen");
        }

        @Test
        @DisplayName("Done is refused before the required number of modes is chosen")
        void doneRefusedBeforeRequiredCount() {
            var ctx = choice(new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO, GAIN_THREE), false, 2, 3), List.of(),
                    false, null);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, ctx,
                    answer(ctx, ChooseOneEffect.FINISH_MODE_SELECTION)))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid mode");
        }

        @Test
        @DisplayName("One mode chosen as the spell resolves is spliced into its paused resolution")
        void singleModeIsSplicedIn() {
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, source, alice.getId(), "Modal Source",
                    new ArrayList<CardEffect>(List.of(new GainLifeEffect(9))));
            gameData.pendingEffectResolutionEntry = entry;
            gameData.pendingEffectResolutionIndex = 0;
            var ctx = choice(new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO)), List.of(), false, null);

            Epilogue ending = continuation.apply(gameData, alice, ctx, answer(ctx, "Gain 2 life"));

            assertThat(ending).isEqualTo(Epilogue.FINISH);
            assertThat(entry.getEffectsToResolve()).containsExactly(new GainLifeEffect(2), new GainLifeEffect(9));
        }

        @Test
        @DisplayName("The first pick of a \"choose two\" asks for the second one")
        void firstOfTwoAsksForTheNext() {
            ChooseOneEffect effect = new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO, GAIN_THREE), 2);
            var ctx = choice(effect, List.of(), false, null);

            Epilogue ending = continuation.apply(gameData, alice, ctx, answer(ctx, "Gain 3 life"));

            assertThat(ending).isEqualTo(Epilogue.NONE);
            verify(playerInputService).beginChooseModeChoice(gameData, alice.getId(), source, effect, null,
                    List.of("Gain 3 life"));
        }

        @Test
        @DisplayName("A mode chosen as a permanent enters is recorded on it before its enter abilities run")
        void asEntersModeIsRecorded() {
            source.addStaticEffect(new ChooseModeOnEnterEffect(List.of("Red", "Blue")));
            Permanent permanent = new Permanent(source);
            when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(permanent);
            ChooseOneEffect effect = new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("Red", List.of()),
                    new ChooseOneEffect.ChooseOneOption("Blue", List.of())));
            var ctx = choice(effect, List.of(), true, permanent.getId());

            Epilogue ending = continuation.apply(gameData, alice, ctx, answer(ctx, "Blue"));

            assertThat(ending).isEqualTo(Epilogue.FINISH);
            assertThat(permanent.getAsEntersModes()).containsExactly("Blue");
            verify(battlefieldEntryService).processCreatureETBEffects(gameData, alice.getId(), source, null, false);
        }
    }

    @Nested
    @DisplayName("Stacked modal trigger mode choice")
    class StackedModalTriggerMode {

        private StackedModalTriggerService stackedModalTriggerService;
        private StackedModalTriggerModeContinuation continuation;
        private ChoiceContext.StackedModalTriggerModeChoice ctx;

        @BeforeEach
        void setUp() {
            stackedModalTriggerService = mock(StackedModalTriggerService.class);
            continuation = new StackedModalTriggerModeContinuation(stackedModalTriggerService);
            ctx = new ChoiceContext.StackedModalTriggerModeChoice(UUID.randomUUID(), alice.getId(), source,
                    new ChooseOneEffect(List.of(GAIN_ONE, GAIN_TWO)));
        }

        @Test
        @DisplayName("A mode whose target is asked ends with nothing")
        void targetAskedEndsWithNothing() {
            when(stackedModalTriggerService.applyModeChosen(eq(gameData), eq(alice), eq("Gain 1 life"), eq(ctx)))
                    .thenReturn(true);

            assertThat(continuation.apply(gameData, alice, ctx, answer(ctx, "Gain 1 life")))
                    .isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A mode with nothing more to ask ends as the default does")
        void nothingAskedEndsAsTheDefault() {
            when(stackedModalTriggerService.applyModeChosen(eq(gameData), eq(alice), eq("Gain 1 life"), eq(ctx)))
                    .thenReturn(false);

            assertThat(continuation.apply(gameData, alice, ctx, answer(ctx, "Gain 1 life")))
                    .isEqualTo(Epilogue.FINISH);
        }
    }
}
