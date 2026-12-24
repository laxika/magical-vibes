package com.github.laxika.magicalvibes.service.input.choice;

import java.util.Set;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaValueParity;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingSphinxAmbassadorChoice;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PowerToughnessForm;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.ExileAndReturnTransformedService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.BecomeColorsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LibraryRevealSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PlayerInteractionSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PhaseOutChosenTypeSupport;
import com.github.laxika.magicalvibes.service.effect.turnup.TurnFaceUpCopyService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Name, value, entry and grant choice continuations")
class ValueChoiceContinuationsTest {

    private GameData gameData;
    private Player alice;
    private GameQueryService gameQueryService;
    private GameLogService gameLogService;
    private PlayerInputService playerInputService;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIdToName.put(alice.getId(), "Alice");
        gameData.playerDecks.put(alice.getId(), new java.util.ArrayList<>());
        gameQueryService = mock(GameQueryService.class);
        gameLogService = mock(GameLogService.class);
        playerInputService = mock(PlayerInputService.class);
    }

    private static ListAnswer answer(ChoiceContext context, List<String> keys, String key) {
        return ListAnswer.of(new PendingInteraction.ColorChoice(UUID.randomUUID(), null, null, context, keys,
                "Choose"), key);
    }

    private static ListAnswer answer(ChoiceContext context, String key) {
        return answer(context, List.of(key), key);
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private String loggedLine() {
        ArgumentCaptor<GameLogEntry> entry = ArgumentCaptor.forClass(GameLogEntry.class);
        verify(gameLogService).append(eq(gameData), entry.capture());
        return entry.getValue().renderFor(null);
    }

    private BattlefieldEntryRequest entryRequest(String name) {
        return new BattlefieldEntryRequest(alice.getId(), new Permanent(card(name)), Set.of(), List.of(), 0, false,
                List.of());
    }

    @Nested
    @DisplayName("Card name")
    class CardName {

        private LibraryRevealSupport libraryRevealSupport;
        private PermanentControlSupport permanentControlSupport;
        private PreEntryChoiceSupport preEntryChoiceSupport;
        private CardNameContinuation continuation;

        @BeforeEach
        void setUp() {
            libraryRevealSupport = mock(LibraryRevealSupport.class);
            permanentControlSupport = mock(PermanentControlSupport.class);
            preEntryChoiceSupport = mock(PreEntryChoiceSupport.class);
            continuation = new CardNameContinuation(gameQueryService, playerInputService, libraryRevealSupport,
                    preEntryChoiceSupport, gameLogService, permanentControlSupport,
                    mock(GraveyardService.class), mock(DamageSupport.class));
        }

        @Test
        @DisplayName("A name chosen as a permanent enters goes onto it and its entry resumes")
        void nameResumesThePausedEntry() {
            BattlefieldEntryRequest request = entryRequest("Needle");
            var context = new ChoiceContext.CardNameChoice(request.permanent().getCard(), alice.getId(), List.of(),
                    false, null, false, request);

            assertThat(continuation.apply(gameData, alice, context, answer(context, "Shock")))
                    .isEqualTo(Epilogue.NONE);

            assertThat(request.permanent().getChosenName()).isEqualTo("Shock");
            verify(preEntryChoiceSupport).resumeEntry(gameData, request);
        }

        @Test
        @DisplayName("The second of two names resumes the paused entry with both names")
        void secondNameResumesThePausedEntry() {
            BattlefieldEntryRequest request = entryRequest("Chamber");
            var context = new ChoiceContext.DualCardNameChoice(request.permanent().getCard(), UUID.randomUUID(),
                    alice.getId(), "Shock", request);

            continuation.apply(gameData, alice, context, answer(context, "Lightning Bolt"));

            assertThat(request.permanent().getChosenName()).isEqualTo("Shock");
            assertThat(request.permanent().getSecondChosenName()).isEqualTo("Lightning Bolt");
            verify(preEntryChoiceSupport).resumeEntry(gameData, request);
        }

        @Test
        @DisplayName("Refuses a name a static ability says can't be chosen")
        void refusesUnchoosableName() {
            var context = new ChoiceContext.CardNameChoice(card("Needle"), alice.getId(), List.of());
            when(gameQueryService.isCardNameUnchoosable(gameData, "Lightning Bolt")).thenReturn(true);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context,
                    answer(context, List.of("Shock"), "Lightning Bolt")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("The name Lightning Bolt can't be chosen");
        }

        @Test
        @DisplayName("Refuses a typed name that names no card")
        void refusesNameOfNoCard() {
            var context = new ChoiceContext.CardNameChoice(card("Needle"), alice.getId(), List.of());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context,
                    answer(context, List.of("Shock"), "Not A Card")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Invalid card name: Not A Card");
        }

        @Test
        @DisplayName("Accepts a typed card name the prompt didn't offer")
        void acceptsUnofferedCatalogName() {
            var context = new ChoiceContext.CardNameChoice(card("Needle"), alice.getId(), List.of());
            when(libraryRevealSupport.isCatalogCardNameAllowed("Lightning Bolt", List.of())).thenReturn(true);

            continuation.validate(gameData, alice, context, answer(context, List.of("Shock"), "Lightning Bolt"));
        }

        @Test
        @DisplayName("Refuses a basic land card name for Null Chamber's names")
        void refusesBasicLandNameForTwoNames() {
            var context = new ChoiceContext.DualCardNameChoice(card("Chamber"), alice.getId(), alice.getId(), null, null);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context,
                    answer(context, List.of("Island"), "Island")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Cannot choose a basic land card name: Island");
        }

        @Test
        @DisplayName("Refuses Sphinx Ambassador's name when no selected card waits for it")
        void refusesSphinxNameWithoutPendingSelection() {
            var context = new ChoiceContext.SphinxAmbassadorNameChoice(alice.getId(), alice.getId());
            when(libraryRevealSupport.isCatalogCardNameAllowed("Shock", List.of())).thenReturn(true);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "Shock")))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("No pending Sphinx Ambassador choice");
        }

        @Test
        @DisplayName("Sphinx Ambassador's name with nothing selected shuffles the library and resumes")
        void sphinxWithNothingSelectedShuffles() {
            var context = new ChoiceContext.SphinxAmbassadorNameChoice(alice.getId(), alice.getId());
            gameData.queueInteraction(new PendingSphinxAmbassadorChoice(null, alice.getId(), alice.getId(),
                    card("Sphinx Ambassador")));

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "Shock"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            assertThat(gameData.peekPendingInteraction(PendingSphinxAmbassadorChoice.class)).isNull();
        }

        @Test
        @DisplayName("Liar's Pendulum's guess is not checked as a card name")
        void liarsPendulumGuessSkipsNameChecks() {
            var context = new ChoiceContext.LiarsPendulumChoice(alice.getId(), alice.getId(), null, null, "Shock");

            continuation.validate(gameData, alice, context, answer(context, List.of("Yes", "No"), "Yes"));

            verifyNoInteractions(gameQueryService, libraryRevealSupport);
        }

        @Test
        @DisplayName("Liar's Pendulum's name asks the opponent's guess next and ends nothing yet")
        void liarsPendulumNameAsksTheGuess() {
            var context = new ChoiceContext.LiarsPendulumChoice(alice.getId(), alice.getId(), null, null, null);

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "Shock"));

            assertThat(ending).isEqualTo(Epilogue.NONE);
            ArgumentCaptor<ChoiceContext.LiarsPendulumChoice> guess =
                    ArgumentCaptor.forClass(ChoiceContext.LiarsPendulumChoice.class);
            verify(playerInputService).beginLiarsPendulumGuessChoice(eq(gameData), guess.capture());
            assertThat(guess.getValue().chosenName()).isEqualTo("Shock");
        }

        @Test
        @DisplayName("A token named by its controller is created with that name")
        void createsNamedToken() {
            CreateTokenEffect template = mock(CreateTokenEffect.class);
            CreateTokenEffect named = mock(CreateTokenEffect.class);
            when(template.withTokenName("Grumpy")).thenReturn(named);
            when(permanentControlSupport.applyCreateToken(eq(gameData), eq(alice.getId()), eq(named), anyInt(),
                    any(), anyInt(), anyInt())).thenReturn(List.of());
            var context = new ChoiceContext.CreateTokenWithChosenNameChoice(card("Maker"), alice.getId(), template,
                    1, 1, 1);

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "Grumpy"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(permanentControlSupport).applyCreateToken(eq(gameData), eq(alice.getId()), eq(named), eq(1),
                    any(), eq(1), eq(1));
        }
    }

    @Nested
    @DisplayName("Chosen spell value")
    class ChosenSpellValue {

        private ChosenSpellValueContinuation continuation;

        @BeforeEach
        void setUp() {
            continuation = new ChosenSpellValueContinuation(gameLogService);
        }

        private void assertRecorded(ChoiceContext context, String key, Function<GameData, Object> recorded,
                                    Object expected, String logged) {
            continuation.validate(gameData, alice, context, answer(context, key));
            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, key));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            assertThat(recorded.apply(gameData)).isEqualTo(expected);
            assertThat(loggedLine()).isEqualTo("Alice chooses " + logged + ".");
        }

        @Test
        @DisplayName("Records a creature type for the resolving spell")
        void creatureType() {
            assertRecorded(new ChoiceContext.SpellCreatureTypeChoice(alice.getId()), "ELF",
                    gd -> gd.chosenSpellSubtype, CardSubtype.ELF, "Elf");
        }

        @Test
        @DisplayName("Records a basic land type for the resolving spell")
        void landType() {
            assertRecorded(new ChoiceContext.SpellLandTypeChoice(alice.getId()), "FOREST",
                    gd -> gd.chosenSpellSubtype, CardSubtype.FOREST, "Forest");
        }

        @Test
        @DisplayName("Records a card type for the resolving spell")
        void cardType() {
            assertRecorded(new ChoiceContext.SpellCardTypeChoice(alice.getId()), "ARTIFACT",
                    gd -> gd.chosenSpellCardType, CardType.ARTIFACT, "artifact");
        }

        @Test
        @DisplayName("Records a color for the resolving spell")
        void color() {
            assertRecorded(new ChoiceContext.SpellColorChoice(alice.getId()), "RED",
                    gd -> gd.chosenSpellColor, CardColor.RED, "red");
        }

        @Test
        @DisplayName("Records a number for the resolving spell")
        void number() {
            assertRecorded(new ChoiceContext.SpellNumberChoice(alice.getId()), "3",
                    gd -> gd.chosenSpellNumber, 3, "3");
        }

        @Test
        @DisplayName("Records odd or even for the resolving spell")
        void parity() {
            assertRecorded(new ChoiceContext.SpellManaValueParityChoice(alice.getId()), "ODD",
                    gd -> gd.chosenSpellManaValueParity, ManaValueParity.ODD, "odd");
        }
    }

    @Nested
    @DisplayName("Game start choices")
    class GameStart {

        private GameStartChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            continuation = new GameStartChoiceContinuation(gameLogService);
        }

        @Test
        @DisplayName("Refuses a Legacy word the card doesn't offer")
        void refusesUnofferedLegacyWord() {
            var context = new ChoiceContext.LegacyWordChoice(card("Legacy"), List.of("Flying"));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "Trample")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Invalid Legacy keyword or ability word choice: Trample");
        }

        @Test
        @DisplayName("Records a Legacy word and goes on starting the game")
        void recordsLegacyWord() {
            Card legacy = card("Legacy");
            var context = new ChoiceContext.LegacyWordChoice(legacy, List.of("Flying"));

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "Flying"));

            assertThat(ending).isEqualTo(Epilogue.START_GAME);
            assertThat(gameData.legacyChosenWordsByCardId).containsKey(legacy.getId());
        }

        @Test
        @DisplayName("Records a Secret Mission by its index, logging only that one was chosen")
        void recordsSecretMission() {
            Card mission = card("Secret Mission");
            var context = new ChoiceContext.SecretMissionChoice(mission, List.of("First", "Second"));

            Epilogue ending = continuation.apply(gameData, alice, context,
                    answer(context, List.of("First", "Second"), "Second"));

            assertThat(ending).isEqualTo(Epilogue.START_GAME);
            assertThat(gameData.secretMissionChoices).containsEntry(mission.getId(), 1);
            assertThat(loggedLine()).isEqualTo("Alice secretly chooses a mission for Secret Mission.");
        }
    }

    @Nested
    @DisplayName("Text change")
    class TextChange {

        private InteractionHandlerRegistry interactionHandlerRegistry;
        private TextChangeContinuation continuation;

        @BeforeEach
        void setUp() {
            interactionHandlerRegistry = mock(InteractionHandlerRegistry.class);
            continuation = new TextChangeContinuation(gameQueryService, gameLogService, interactionHandlerRegistry);
        }

        @Test
        @DisplayName("Refuses a replacement creature type the card excludes")
        void refusesExcludedReplacement() {
            var context = new ChoiceContext.TextChangeToWord(UUID.randomUUID(), "ELF", false, false, true,
                    CardSubtype.GOBLIN, "Source", null);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "GOBLIN")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Invalid creature type choice: GOBLIN");
        }

        @Test
        @DisplayName("The word to replace asks for its replacement among the other words of its kind")
        void asksForReplacement() {
            var context = new ChoiceContext.TextChangeFromWord(UUID.randomUUID(), false, null, null, "Source", null);

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "RED"));

            assertThat(ending).isEqualTo(Epilogue.NONE);
            ArgumentCaptor<PendingInteraction.ColorChoice> next =
                    ArgumentCaptor.forClass(PendingInteraction.ColorChoice.class);
            verify(interactionHandlerRegistry).begin(eq(gameData), next.capture());
            assertThat(next.getValue().keys()).containsExactly("WHITE", "BLUE", "BLACK", "GREEN");
            assertThat(next.getValue().context()).isInstanceOf(ChoiceContext.TextChangeToWord.class);
        }

        @Test
        @DisplayName("A fixed replacement creature type changes the text at once")
        void fixedReplacementChangesAtOnce() {
            Permanent target = new Permanent(card("Target"));
            when(gameQueryService.findPermanentById(gameData, target.getId())).thenReturn(target);
            var context = new ChoiceContext.TextChangeFromWord(target.getId(), false, null, CardSubtype.ELF,
                    "Source", null);

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "GOBLIN"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verifyNoInteractions(interactionHandlerRegistry);
            assertThat(loggedLine()).isEqualTo("Alice changes all instances of Goblin to Elf on Target.");
        }
    }

    @Nested
    @DisplayName("Creature type")
    class Subtype {

        private PreEntryChoiceSupport preEntryChoiceSupport;
        private SubtypeChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            preEntryChoiceSupport = mock(PreEntryChoiceSupport.class);
            continuation = new SubtypeChoiceContinuation(gameQueryService, gameLogService,
                    mock(BattlefieldEntryService.class), preEntryChoiceSupport);
        }

        @Test
        @DisplayName("Writes the type on the player's buddy list")
        void buddyList() {
            var context = new ChoiceContext.BuddyListChoice(alice.getId());

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "ELF"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            assertThat(gameData.getBuddyList(alice.getId())).containsExactly(CardSubtype.ELF);
        }

        @Test
        @DisplayName("A type chosen before the permanent enters resumes its entering")
        void beforeEntering() {
            Permanent entering = new Permanent(card("Herald"));
            BattlefieldEntryRequest request = mock(BattlefieldEntryRequest.class);
            when(request.permanent()).thenReturn(entering);
            var context = new ChoiceContext.SubtypeChoice(null, false, false, false, request);

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "ELF"));

            assertThat(ending).isEqualTo(Epilogue.NONE);
            assertThat(entering.getChosenSubtype()).isEqualTo(CardSubtype.ELF);
            verify(preEntryChoiceSupport).resumeEntry(gameData, request);
        }

        @Test
        @DisplayName("A pregame type goes on starting the game")
        void pregame() {
            var context = new ChoiceContext.SubtypeChoice(UUID.randomUUID(), false, true, false, null);

            assertThat(continuation.apply(gameData, alice, context, answer(context, "ELF")))
                    .isEqualTo(Epilogue.START_GAME);
        }
    }

    @Nested
    @DisplayName("As-enters choices")
    class Enter {

        private PreEntryChoiceSupport preEntryChoiceSupport;
        private EnterChoiceContinuation continuation;
        private TurnFaceUpCopyService turnFaceUpCopyService;

        @BeforeEach
        void setUp() {
            turnFaceUpCopyService = mock(TurnFaceUpCopyService.class);
            preEntryChoiceSupport = mock(PreEntryChoiceSupport.class);
            continuation = new EnterChoiceContinuation(gameQueryService, gameLogService, playerInputService,
                    mock(BattlefieldEntryService.class), preEntryChoiceSupport,
                    mock(ExileAndReturnTransformedService.class), turnFaceUpCopyService);
        }

        @Test
        @DisplayName("A form chosen as the permanent turns face up finishes turning it up, keeping priority passes")
        void formForTurningFaceUp() {
            Permanent permanent = new Permanent(card("Shapeshifter"));
            when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(permanent);
            var context = new ChoiceContext.PowerToughnessFormChoice(permanent.getId(),
                    List.of(new PowerToughnessForm("3/3", 3, 3)), true);

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "3/3"));

            verify(turnFaceUpCopyService).finishTurnFaceUp(gameData, alice.getId(), permanent.getId());
            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("A card type chosen as a permanent enters goes onto it and its entry resumes")
        void cardTypeResumesThePausedEntry() {
            BattlefieldEntryRequest request = entryRequest("Totem");
            var context = new ChoiceContext.CardTypeOnEnterChoice(request.permanent().getCard(), alice.getId(),
                    List.of(), request);

            assertThat(continuation.apply(gameData, alice, context, answer(context, "ARTIFACT")))
                    .isEqualTo(Epilogue.NONE);

            assertThat(request.permanent().getChosenCardType()).isEqualTo(CardType.ARTIFACT);
            verify(preEntryChoiceSupport).resumeEntry(gameData, request);
        }

        @Test
        @DisplayName("A read ahead number goes onto the entering Saga and its entry resumes")
        void readAheadNumberResumesThePausedEntry() {
            BattlefieldEntryRequest request = entryRequest("Saga");
            var context = new ChoiceContext.ReadAheadChoice(request);

            assertThat(continuation.apply(gameData, alice, context, answer(context, "2")))
                    .isEqualTo(Epilogue.NONE);

            assertThat(request.permanent().getChosenNumber()).isEqualTo(2);
            verify(preEntryChoiceSupport).resumeEntry(gameData, request);
        }

        @Test
        @DisplayName("Refuses a card type the prompt excludes")
        void refusesExcludedCardType() {
            var context = new ChoiceContext.CardTypeOnEnterChoice(card("Totem"), alice.getId(),
                    List.of(CardType.LAND), null);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "LAND")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Card type is excluded from this choice: LAND");
        }

        @Test
        @DisplayName("Refuses a card type the craft materials don't share")
        void refusesUnsharedCraftedType() {
            var context = new ChoiceContext.CraftedCardTypeOnEnterChoice(new Permanent(card("Craft")),
                    alice.getId(), List.of(CardType.ARTIFACT));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "CREATURE")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Card type is not shared by the craft materials: CREATURE");
        }

        @Test
        @DisplayName("Refuses a basic land type the prompt doesn't allow")
        void refusesDisallowedLandType() {
            var context = new ChoiceContext.BasicLandTypeChoice(UUID.randomUUID(), false, false,
                    List.of(CardSubtype.FOREST));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "ISLAND")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Chosen land type is not allowed: ISLAND");
        }

        @Test
        @DisplayName("Refuses a power/toughness form the permanent doesn't have")
        void refusesUnknownForm() {
            var context = new ChoiceContext.PowerToughnessFormChoice(UUID.randomUUID(),
                    List.of(new PowerToughnessForm("3/3", 3, 3)), false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "9/9")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Invalid power/toughness form: 9/9");
        }

        @Test
        @DisplayName("A first basic land type that chains a second asks the second and publishes")
        void chainsSecondLandType() {
            UUID permanentId = UUID.randomUUID();
            var context = new ChoiceContext.BasicLandTypeChoice(permanentId, false, true, List.of());

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "FOREST"));

            assertThat(ending).isEqualTo(Epilogue.PUBLISH_STATE);
            verify(playerInputService).beginBasicLandTypeChoice(gameData, alice.getId(), permanentId, true, false,
                    List.of(), null);
        }

        @Test
        @DisplayName("Odd or even for a spell with no permanent is recorded on the game")
        void parityForSpell() {
            var context = new ChoiceContext.ManaValueParityChoice(null, null, null, false, 0, 0, false,
                    List.of(), List.of(), List.of());

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "EVEN"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            assertThat(gameData.chosenSpellManaValueParity).isEqualTo(ManaValueParity.EVEN);
        }
    }

    @Nested
    @DisplayName("Colors as it enters")
    class EnterColors {

        private StateBasedActionService stateBasedActionService;
        private EnterColorsContinuation continuation;

        @BeforeEach
        void setUp() {
            stateBasedActionService = mock(StateBasedActionService.class);
            continuation = new EnterColorsContinuation(gameQueryService, gameLogService, playerInputService,
                    mock(BattlefieldEntryService.class), stateBasedActionService);
        }

        @Test
        @DisplayName("Refuses a color already chosen")
        void refusesRepeatedColor() {
            var context = new ChoiceContext.ChooseTwoColorsOnEnterChoice(UUID.randomUUID(), null,
                    List.of(CardColor.RED));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "RED")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Color was already chosen");
        }

        @Test
        @DisplayName("The first of two colors asks the second and publishes")
        void firstColorAsksSecond() {
            UUID permanentId = UUID.randomUUID();
            var context = new ChoiceContext.ChooseTwoColorsOnEnterChoice(permanentId, null, List.of());

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "RED"));

            assertThat(ending).isEqualTo(Epilogue.PUBLISH_STATE);
            verify(playerInputService).beginTwoColorsOnEnterChoice(gameData, alice.getId(), permanentId, null,
                    List.of(CardColor.RED));
        }

        @Test
        @DisplayName("Done with no color records none, then checks state-based actions")
        void doneWithNoColor() {
            Permanent permanent = new Permanent(card("Prism"));
            when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(permanent);
            var context = new ChoiceContext.ChooseUpToTwoColorsOnEnterChoice(permanent.getId(), null,
                    List.of(CardColor.RED), List.of());

            continuation.validate(gameData, alice, context, answer(context, "DONE"));
            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "DONE"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            assertThat(permanent.getChosenColors()).isEmpty();
            assertThat(permanent.isChosenColorChoiceMade()).isTrue();
            verify(stateBasedActionService).performStateBasedActions(gameData);
        }
    }

    @Nested
    @DisplayName("Chosen color effects")
    class ChosenColorEffect {

        private LifeSupport lifeSupport;
        private ChosenColorEffectContinuation continuation;

        @BeforeEach
        void setUp() {
            lifeSupport = mock(LifeSupport.class);
            continuation = new ChosenColorEffectContinuation(gameQueryService, gameLogService,
                    mock(CardRevealService.class), lifeSupport,
                    mock(BecomeColorsEffectHandler.class), playerInputService, mock(PlayerInteractionSupport.class));
        }

        @Test
        @DisplayName("Refuses protection from artifacts when the choice doesn't offer it")
        void refusesArtifactsNotOffered() {
            var context = new ChoiceContext.ProtectionColorChoice(List.of(), List.of(), false, false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "ARTIFACT")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Artifacts are not an option for this protection choice");
        }

        @Test
        @DisplayName("Refuses Done before any color is chosen to become")
        void refusesDoneWithoutColor() {
            var context = new ChoiceContext.BecomeChosenColorsChoice(List.of(), "Source", List.of(),
                    Duration.UNTIL_END_OF_TURN, false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "DONE")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("At least one color must be chosen");
        }

        @Test
        @DisplayName("A color to become asks for another while more may be chosen")
        void becomeColorsAsksAgain() {
            var context = new ChoiceContext.BecomeChosenColorsChoice(List.of(), "Source", List.of(),
                    Duration.UNTIL_END_OF_TURN, false);

            assertThat(continuation.apply(gameData, alice, context, answer(context, "BLUE")))
                    .isEqualTo(Epilogue.PUBLISH_STATE);
            verify(playerInputService).beginBecomeChosenColorsChoice(gameData, alice.getId(), List.of(), "Source",
                    List.of(CardColor.BLUE), Duration.UNTIL_END_OF_TURN, false);
        }

        @Test
        @DisplayName("Gains life for each permanent of the chosen color")
        void gainsLifePerPermanent() {
            Permanent red = new Permanent(card("Red"));
            Permanent blue = new Permanent(card("Blue"));
            gameData.orderedPlayerIds.add(alice.getId());
            gameData.playerBattlefields.put(alice.getId(), new java.util.ArrayList<>(List.of(red, blue)));
            when(gameQueryService.getEffectiveColors(gameData, red)).thenReturn(java.util.Set.of(CardColor.RED));
            when(gameQueryService.getEffectiveColors(gameData, blue)).thenReturn(java.util.Set.of(CardColor.BLUE));
            Card source = card("Treva");
            var context = new ChoiceContext.GainLifePerPermanentOfChosenColorChoice(alice.getId(), source, null);

            Epilogue ending = continuation.apply(gameData, alice, context, answer(context, "RED"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(lifeSupport).applyGainLife(gameData, alice.getId(), 1, null, source, null);
        }
    }

    @Nested
    @DisplayName("Grants")
    class Grant {

        private PhaseOutChosenTypeSupport phaseOutChosenTypeSupport;
        private GrantChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            phaseOutChosenTypeSupport = mock(PhaseOutChosenTypeSupport.class);
            continuation = new GrantChoiceContinuation(gameQueryService, gameLogService,
                    mock(GraveyardService.class), phaseOutChosenTypeSupport);
        }

        @Test
        @DisplayName("Refuses a keyword the effect doesn't offer")
        void refusesUnofferedKeyword() {
            var context = new ChoiceContext.KeywordGrantChoice(UUID.randomUUID(), List.of(Keyword.FLYING));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "TRAMPLE")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Keyword not among valid options: TRAMPLE");
        }

        @Test
        @DisplayName("Refuses a landwalk answer that names neither a landwalk nor a land type")
        void refusesUnparseableLandwalk() {
            var context = new ChoiceContext.LandwalkGrantChoice(UUID.randomUUID());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "NOTATYPE")))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("Refuses a card type that is no permanent type")
        void refusesNonPermanentType() {
            var context = new ChoiceContext.PermanentTypeChoice(alice.getId(), null, "Source");

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "INSTANT")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Invalid permanent type choice: INSTANT");
        }

        @Test
        @DisplayName("Refuses a basic land type the effect doesn't allow")
        void refusesDisallowedBasicLandType() {
            var context = new ChoiceContext.AddBasicLandTypeChoice(List.of(), Duration.UNTIL_END_OF_TURN, false,
                    List.of(CardSubtype.SWAMP));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, answer(context, "ISLAND")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Chosen basic land type is not allowed: ISLAND");
        }

        @Test
        @DisplayName("Teferi's Realm phases out the chosen type and logs it")
        void teferisRealm() {
            Card realm = card("Teferi's Realm");
            var context = new ChoiceContext.TeferisRealmTypeChoice(alice.getId(), realm);

            Epilogue ending = continuation.apply(gameData, alice, context,
                    answer(context, "NON_AURA_ENCHANTMENT"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(phaseOutChosenTypeSupport).phaseOutChosenType(gameData, realm, "NON_AURA_ENCHANTMENT");
            assertThat(loggedLine()).isEqualTo("Alice chooses non-Aura enchantment.");
        }
    }
}
