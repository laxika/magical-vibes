package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.LeastAmongPlayers;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PlayerSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.github.laxika.magicalvibes.testutil.AskedChoices.lastPermanentChoiceContext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChoosePermanentsEffectHandlerTest {

    private static final PlayerSubject CHOSEN_PLAYER = Subjects.playersThisWay(StepKind.CHOOSE);

    @Mock private GameQueryService gameQueryService;
    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private PlayerInputService playerInputService;
    @Mock private GameLogService gameLogService;
    @Mock private EquipSupport equipSupport;
    @Mock private ValidTargetService validTargetService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private ResolutionCostPaymentService costPayment;
    @Mock private PotentialManaService potentialManaService;

    private ChoosePermanentsEffectHandler handler;
    private GameData gd;
    private UUID controllerId;
    private UUID opponentId;

    @BeforeEach
    void setUp() {
        handler = new ChoosePermanentsEffectHandler(gameQueryService, subjectResolutionService,
                amountEvaluationService, playerInputService, gameLogService, equipSupport, validTargetService,
                predicateEvaluationService, costPayment, potentialManaService);
        org.mockito.Mockito.lenient().when(gameQueryService.canEffectCauseSacrifice(any(), any(), any()))
                .thenReturn(true);
        controllerId = UUID.randomUUID();
        opponentId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        gd.playerIdToName.put(controllerId, "Player1");
        gd.playerIdToName.put(opponentId, "Player2");
    }

    private static Permanent land(String name) {
        Card card = new Card();
        card.setName(name);
        return new Permanent(card);
    }

    private StackEntry entry(CardEffect effect) {
        Card card = new Card();
        card.setName("Demonic Hordes");
        return new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId, "ability", List.of(effect));
    }

    /** "Sacrifice a land of an opponent's choice": the opponent chosen by an earlier step picks one of yours. */
    private static ChoosePermanentsEffect landOfAnOpponentsChoice() {
        return ChoosePermanentsEffect.exactly(1,
                        Subjects.controlledBy(Subjects.you(), new PermanentIsLandPredicate()), "a land")
                .chosenBy(CHOSEN_PLAYER)
                .toBeSacrificedBy(Subjects.you());
    }

    @Test
    @DisplayName("The player an earlier step chose picks among the sacrificer's lands that could be sacrificed")
    void chosenPlayerPicksAmongTheSacrificersSacrificeableLands() {
        Permanent first = land("Swamp");
        Permanent second = land("Island");
        Permanent unsacrificeable = land("Plains");
        ChoosePermanentsEffect choose = landOfAnOpponentsChoice();
        StackEntry entry = entry(choose);
        entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(), List.of(opponentId)));
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                .thenReturn(List.of(first, second, unsacrificeable));
        when(subjectResolutionService.players(gd, entry, choose, CHOSEN_PLAYER)).thenReturn(List.of(opponentId));
        when(subjectResolutionService.players(gd, entry, choose, Subjects.you())).thenReturn(List.of(controllerId));
        for (Permanent land : List.of(first, second, unsacrificeable)) {
            when(gameQueryService.findPermanentController(gd, land.getId())).thenReturn(controllerId);
            when(gameQueryService.cantBeChosenToSacrifice(gd, land)).thenReturn(land == unsacrificeable);
        }
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        verify(playerInputService).beginPermanentChoice(eq(gd), eq(opponentId),
                eq(List.of(first.getId(), second.getId())), any(PermanentChoiceContext.class), any(GameText.class));
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).playerIds())
                .as("the earlier choice stands until this one is made")
                .containsExactly(opponentId);
    }

    @Test
    @DisplayName("A lone sacrificeable land is chosen unasked and replaces the earlier choice")
    void loneLandIsChosenUnasked() {
        Permanent only = land("Swamp");
        ChoosePermanentsEffect choose = landOfAnOpponentsChoice();
        StackEntry entry = entry(choose);
        entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(), List.of(opponentId)));
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates())).thenReturn(List.of(only));
        when(subjectResolutionService.players(gd, entry, choose, CHOSEN_PLAYER)).thenReturn(List.of(opponentId));
        when(subjectResolutionService.players(gd, entry, choose, Subjects.you())).thenReturn(List.of(controllerId));
        when(gameQueryService.findPermanentController(gd, only.getId())).thenReturn(controllerId);
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(),
                any(PermanentChoiceContext.class), any(GameText.class));
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds()).containsExactly(only.getId());
    }

    @Test
    @DisplayName("With no land to choose, the step records that nothing was chosen")
    void nothingToChooseRecordsAnEmptyStep() {
        ChoosePermanentsEffect choose = landOfAnOpponentsChoice();
        StackEntry entry = entry(choose);
        entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(), List.of(opponentId)));
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates())).thenReturn(List.of());
        when(subjectResolutionService.players(gd, entry, choose, CHOSEN_PLAYER)).thenReturn(List.of(opponentId));
        when(subjectResolutionService.players(gd, entry, choose, Subjects.you())).thenReturn(List.of(controllerId));
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        StepOutcome outcome = entry.getResolutionResults().outcome(StepKind.CHOOSE);
        assertThat(outcome.objectIds()).isEmpty();
        assertThat(outcome.playerIds()).isEmpty();
    }

    @Test
    @DisplayName("With no source on the battlefield, a choice to exile until the source leaves asks nothing and records nothing chosen")
    void choiceToExileUntilTheSourceLeavesNeedsTheSource() {
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.anyNumber(Subjects.allLands(), "any number of lands")
                .toExileUntilThisLeaves();
        StackEntry entry = entry(choose);

        handler.resolve(gd, entry, choose);

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds()).isEmpty();
        verify(playerInputService, never()).beginMultiPermanentChoice(any(), any(), any(), anyInt(), any(),
                any(GameText.class));
    }

    @Test
    @DisplayName("A permanent the resolving ability can't exile is no option of a choice to exile")
    void choiceToExileLeavesOutProtectedPermanents() {
        Permanent first = land("Swamp");
        Permanent second = land("Island");
        Permanent protectedLand = land("Plains");
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.exactly(1, Subjects.allLands(), "a land").toExile();
        StackEntry entry = entry(choose);
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                .thenReturn(List.of(first, second, protectedLand));
        for (Permanent land : List.of(first, second, protectedLand)) {
            when(gameQueryService.cantBeExiledByResolvingEffect(gd, land)).thenReturn(land == protectedLand);
        }
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        verify(playerInputService).beginPermanentChoice(eq(gd), eq(controllerId),
                eq(List.of(first.getId(), second.getId())), any(PermanentChoiceContext.class), any(GameText.class));
    }

    @Test
    @DisplayName("A choice to sacrifice names its sacrificer only as one choice to sacrifice")
    void sacrificerNeedsASacrificeChoice() {
        ChoosePermanentsEffect plain = ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(), "a creature");

        assertThat(plain.toBeSacrificedBy(Subjects.you()).sacrificer()).isEqualTo(Subjects.you());
        assertThat(plain.toSacrifice().sacrificer()).as("the choosing player sacrifices").isNull();
        assertThat(plain.toSacrifice().choosingPlayer()).isEqualTo(Subjects.you());
        assertThat(plain.chosenBy(CHOSEN_PLAYER).toSacrifice().sacrificer()).isNull();
        assertThat(plain.chosenBy(CHOSEN_PLAYER).toSacrifice().choosingPlayer()).isEqualTo(CHOSEN_PLAYER);
        assertThatThrownBy(() -> new ChoosePermanentsEffect(
                        plain.candidates(), plain.minimum(), plain.maximum(), null, "a creature", null, false, null,
                        null, null, null, false, ChoosePermanentsEffect.Purpose.ANY, Subjects.you(), null, null, null, false, false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A choice with different names refuses two with a name in common, and one without a name beside another")
    void differentNamesRefusesCommonAndMissingNames() {
        Permanent bear = land("Bear");
        Permanent otherBear = land("Bear");
        Permanent elf = land("Elf");
        Permanent nameless = land("Face-down");
        Permanent otherNameless = land("Face-down");
        List<Permanent> all = List.of(bear, otherBear, elf, nameless, otherNameless);
        when(gameQueryService.findPermanentById(eq(gd), any())).thenAnswer(invocation -> all.stream()
                .filter(permanent -> permanent.getId().equals(invocation.getArgument(1))).findFirst().orElse(null));
        when(gameQueryService.namesOf(eq(gd), any(Permanent.class))).thenAnswer(invocation -> {
            Permanent permanent = invocation.getArgument(1);
            return permanent == nameless || permanent == otherNameless ? List.of()
                    : List.of(permanent.getCard().getName());
        });
        var context = new MultiPermanentChoiceContext.ChoosePermanents(
                ChoosePermanentsEffect.anyNumber(Subjects.allCreatures(), "any number of creatures")
                        .withDifferent(ChoosePermanentsEffect.Different.NAME), 0);

        for (List<Permanent> refused : List.of(List.of(bear, otherBear), List.of(bear, nameless),
                List.of(nameless, otherNameless))) {
            assertThatThrownBy(() -> handler.validateChoice(gd, controllerId,
                    refused.stream().map(Permanent::getId).toList(), context))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("different names");
        }
        handler.validateChoice(gd, controllerId, List.of(bear.getId(), elf.getId()), context);
        handler.validateChoice(gd, controllerId, List.of(nameless.getId()), context);
    }

    @Test
    @DisplayName("A choice kept apart is also its CHOOSE_APART outcome, which a later CHOOSE step doesn't replace")
    void keptApartChoiceSurvivesALaterChoice() {
        Permanent creature = land("Grizzly Bears");
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(),
                "a creature you control").keptApart();
        StackEntry entry = entry(choose);
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                .thenReturn(List.of(creature));
        when(gameQueryService.findPermanentController(gd, creature.getId())).thenReturn(controllerId);
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);
        entry.recordStep(StepKind.CHOOSE, StepOutcome.ofAmount(1, List.of(opponentId)));

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE_APART).objectIds())
                .containsExactly(creature.getId());
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).playerIds()).containsExactly(opponentId);
    }

    @Test
    @DisplayName("A choice not kept apart leaves no CHOOSE_APART outcome")
    void plainChoiceRecordsNoApartOutcome() {
        Permanent creature = land("Grizzly Bears");
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(),
                "a creature you control");
        StackEntry entry = entry(choose);
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                .thenReturn(List.of(creature));
        when(gameQueryService.findPermanentController(gd, creature.getId())).thenReturn(controllerId);
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                .containsExactly(creature.getId());
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE_APART)).isEqualTo(StepOutcome.NONE);
    }

    @Test
    @DisplayName("A host for one of several attachments is offered when any one of them could be attached to it")
    void hostForOneOfOffersACandidateAnyAttachmentFits() {
        Permanent fitsOne = land("Samurai A");
        Permanent fitsNone = land("Samurai B");
        Permanent firstEquipment = land("Sword");
        Permanent secondEquipment = land("Axe");
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(),
                "a Samurai you control").thatCanHostOneOf(Subjects.returnedThisResolution());
        StackEntry entry = entry(choose);
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                .thenReturn(List.of(fitsOne, fitsNone));
        when(subjectResolutionService.permanents(gd, entry, choose, Subjects.returnedThisResolution()))
                .thenReturn(List.of(firstEquipment, secondEquipment));
        when(equipSupport.canAttach(gd, firstEquipment, fitsOne)).thenReturn(false);
        when(equipSupport.canAttach(gd, secondEquipment, fitsOne)).thenReturn(true);
        when(equipSupport.canAttach(gd, firstEquipment, fitsNone)).thenReturn(false);
        when(equipSupport.canAttach(gd, secondEquipment, fitsNone)).thenReturn(false);
        when(gameQueryService.findPermanentController(gd, fitsOne.getId())).thenReturn(controllerId);
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                .containsExactly(fitsOne.getId());
    }

    @Test
    @DisplayName("A host for every attachment needs each of them to fit")
    void hostForEveryNeedsEachAttachmentToFit() {
        Permanent fitsOne = land("Samurai A");
        Permanent firstEquipment = land("Sword");
        Permanent secondEquipment = land("Axe");
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(),
                "a creature you control").thatCanHost(Subjects.returnedThisResolution());
        StackEntry entry = entry(choose);
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                .thenReturn(List.of(fitsOne));
        when(subjectResolutionService.permanents(gd, entry, choose, Subjects.returnedThisResolution()))
                .thenReturn(List.of(firstEquipment, secondEquipment));
        when(equipSupport.canAttach(gd, firstEquipment, fitsOne)).thenReturn(false);
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE)).isEqualTo(StepOutcome.NONE);
    }

    @Test
    @DisplayName("A host the attachment is already attached to stays a candidate, so the player may leave it there")
    void hostForKeepsTheCurrentHost() {
        Permanent currentHost = land("Enchanted creature");
        Permanent otherHost = land("Other creature");
        Permanent aura = land("Aura");
        aura.setAttachedTo(currentHost.getId());
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(),
                "a creature you control").thatCanHost(Subjects.source());
        StackEntry entry = entry(choose);
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                .thenReturn(List.of(currentHost, otherHost));
        when(subjectResolutionService.permanents(gd, entry, choose, Subjects.source()))
                .thenReturn(List.of(aura));
        when(equipSupport.canAttach(gd, aura, currentHost)).thenReturn(true);
        when(equipSupport.canAttach(gd, aura, otherHost)).thenReturn(false);
        when(gameQueryService.findPermanentController(gd, currentHost.getId())).thenReturn(controllerId);
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

        handler.resolve(gd, entry, choose);

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                .containsExactly(currentHost.getId());
    }

    @Nested
    @DisplayName("Each player choosing")
    class EachPlayerChoosing {

        private ChoosePermanentsEffect choose;
        private StackEntry entry;
        private Permanent yours;
        private Permanent theirs;

        @BeforeEach
        void setUpPlayers() {
            gd.orderedPlayerIds.add(controllerId);
            gd.orderedPlayerIds.add(opponentId);
            yours = land("Grizzly Bears");
            theirs = land("Hill Giant");
        }

        private void resolve(ChoosePermanentsEffect effect, List<UUID> playersInApnapOrder) {
            choose = effect;
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(yours, theirs));
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(playersInApnapOrder);
            when(gameQueryService.findPermanentById(eq(gd), any())).thenAnswer(invocation -> {
                UUID id = invocation.getArgument(1);
                return yours.getId().equals(id) ? yours : theirs.getId().equals(id) ? theirs : null;
            });
            lenient(yours, controllerId);
            lenient(theirs, opponentId);
            when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);
            handler.resolve(gd, entry, choose);
        }

        private void lenient(Permanent permanent, UUID controller) {
            org.mockito.Mockito.lenient().when(gameQueryService.findPermanentController(gd, permanent.getId()))
                    .thenReturn(controller);
        }

        private ChoosePermanentsEffect anyCreature() {
            return ChoosePermanentsEffect.eachChoosesOneOf(Subjects.eachPlayer(),
                    Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()), "a creature");
        }

        @Test
        @DisplayName("Each chooses among all the candidates, not only their own")
        void eachChoosesAmongAll() {
            resolve(anyCreature(), List.of(controllerId, opponentId));

            verify(playerInputService).beginPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(yours.getId(), theirs.getId())), any(PermanentChoiceContext.class), any(GameText.class));
        }

        @Test
        @DisplayName("Starting with the next opponent, the opponent chooses first even on your turn")
        void startingWithTheNextOpponent() {
            resolve(anyCreature().startingWith(ChoosePermanentsEffect.FirstChooser.NEXT_OPPONENT),
                    List.of(controllerId, opponentId));

            verify(playerInputService).beginPermanentChoice(eq(gd), eq(opponentId), any(),
                    any(PermanentChoiceContext.class), any(GameText.class));
        }

        @Test
        @DisplayName("Starting with you, you choose first even on an opponent's turn")
        void startingWithYou() {
            resolve(anyCreature().startingWith(ChoosePermanentsEffect.FirstChooser.YOU),
                    List.of(opponentId, controllerId));

            verify(playerInputService).beginPermanentChoice(eq(gd), eq(controllerId), any(),
                    any(PermanentChoiceContext.class), any(GameText.class));
        }

        @Test
        @DisplayName("Each player's answer asks the next, and all the choices are recorded together after the last")
        void answersAccumulateIntoOneStep() {
            resolve(anyCreature(), List.of(controllerId, opponentId));
            var first = (PermanentChoiceContext.RecordChosenPermanents) lastPermanentChoiceContext(playerInputService);

            assertThat(handler.completeSingleChoice(gd, theirs.getId(), first)).isTrue();
            var second = (PermanentChoiceContext.RecordChosenPermanents) lastPermanentChoiceContext(playerInputService);
            assertThat(handler.completeSingleChoice(gd, yours.getId(), second)).isFalse();

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(theirs.getId(), yours.getId());
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).choices()).containsExactly(
                    new StepOutcome.Choice(controllerId, theirs.getId()),
                    new StepOutcome.Choice(opponentId, yours.getId()));
        }

        @Test
        @DisplayName("A permanent two players choose is chosen once, and kept as each player's choice")
        void samePermanentChosenTwiceKeepsBothChoices() {
            resolve(anyCreature(), List.of(controllerId, opponentId));
            var first = (PermanentChoiceContext.RecordChosenPermanents) lastPermanentChoiceContext(playerInputService);

            assertThat(handler.completeSingleChoice(gd, theirs.getId(), first)).isTrue();
            var second = (PermanentChoiceContext.RecordChosenPermanents) lastPermanentChoiceContext(playerInputService);
            assertThat(second.chooserId()).isEqualTo(opponentId);
            assertThat(handler.completeSingleChoice(gd, theirs.getId(), second)).isFalse();

            var outcome = entry.getResolutionResults().outcome(StepKind.CHOOSE);
            assertThat(outcome.objectIds()).containsExactly(theirs.getId());
            assertThat(outcome.whoChose(theirs.getId(), controllerId)).containsExactly(controllerId, opponentId);
            assertThat(outcome.whoChose(yours.getId(), controllerId)).isEmpty();
        }

        @Test
        @DisplayName("Each chooses among the candidates they don't control")
        void eachChoosesAmongThoseTheyDontControl() {
            resolve(ChoosePermanentsEffect.eachChoosesOneTheyDontControl(Subjects.eachPlayer(),
                            Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsCreaturePredicate()),
                            "a creature you don't control"),
                    List.of(controllerId, opponentId));

            verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(), any(GameText.class));
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).choices()).containsExactly(
                    new StepOutcome.Choice(controllerId, theirs.getId()),
                    new StepOutcome.Choice(opponentId, yours.getId()));
        }

        @Test
        @DisplayName("Offered once, a permanent an earlier player chose isn't offered to a later one")
        void offeredOnceAcrossChoosers() {
            resolve(anyCreature().offeringEachOnce(), List.of(controllerId, opponentId));
            var first = (PermanentChoiceContext.RecordChosenPermanents) lastPermanentChoiceContext(playerInputService);

            assertThat(handler.completeSingleChoice(gd, theirs.getId(), first)).isFalse();

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).choices()).containsExactly(
                    new StepOutcome.Choice(controllerId, theirs.getId()),
                    new StepOutcome.Choice(opponentId, yours.getId()));
        }

        @Test
        @DisplayName("Up to one for each player: you are asked about each player's lone permanent, and may choose none"
                + " for one of them")
        void upToOneForEachPlayer() {
            resolve(ChoosePermanentsEffect.upToOneForEach(Subjects.eachPlayer(),
                    Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsLandPredicate()), "a land"),
                    List.of(controllerId, opponentId));

            var first = ArgumentCaptor.forClass(MultiPermanentChoiceContext.class);
            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(yours.getId())), eq(1), first.capture(), any(GameText.class));
            var forYou = (MultiPermanentChoiceContext.ChoosePermanents) first.getValue();
            assertThat(forYou.minimum()).isZero();

            clearInvocations(playerInputService);
            assertThat(handler.completeMultiChoice(gd, List.of(), forYou)).isTrue();
            var second = ArgumentCaptor.forClass(MultiPermanentChoiceContext.class);
            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(theirs.getId())), eq(1), second.capture(), any(GameText.class));

            assertThat(handler.completeMultiChoice(gd, List.of(theirs.getId()),
                    (MultiPermanentChoiceContext.ChoosePermanents) second.getValue())).isFalse();
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(theirs.getId());
        }

        @Test
        @DisplayName("Up to one of yours for each player: you are asked for each player among all of them, one chosen"
                + " for a player isn't offered for the next, and each choice is recorded for its player")
        void upToOneOfThemForEachPlayer() {
            resolve(ChoosePermanentsEffect.upToOneOfThemForEach(Subjects.eachPlayer(),
                    Subjects.controlledBy(Subjects.you(), new PermanentIsLandPredicate()), "a land you control"),
                    List.of(controllerId, opponentId));

            var first = ArgumentCaptor.forClass(MultiPermanentChoiceContext.class);
            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(yours.getId(), theirs.getId())), eq(1), first.capture(),
                    readsPublicly("Demonic Hordes — you may choose a land you control for Player1."));
            var forYou = (MultiPermanentChoiceContext.ChoosePermanents) first.getValue();
            assertThat(forYou.minimum()).isZero();
            assertThat(forYou.chosenFor()).isEqualTo(controllerId);

            clearInvocations(playerInputService);
            assertThat(handler.completeMultiChoice(gd, List.of(yours.getId()), forYou)).isTrue();
            var second = ArgumentCaptor.forClass(MultiPermanentChoiceContext.class);
            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(theirs.getId())), eq(1), second.capture(), any(GameText.class));
            var forThem = (MultiPermanentChoiceContext.ChoosePermanents) second.getValue();
            assertThat(forThem.chosenFor()).isEqualTo(opponentId);

            assertThat(handler.completeMultiChoice(gd, List.of(theirs.getId()), forThem)).isFalse();
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).choices()).containsExactly(
                    StepOutcome.Choice.of(controllerId, yours.getId(), controllerId),
                    StepOutcome.Choice.of(controllerId, theirs.getId(), opponentId));
        }

        @Test
        @DisplayName("Up to one of yours for each player is your choice, made for the players in APNAP order")
        void upToOneOfThemForEachShape() {
            ChoosePermanentsEffect choice = ChoosePermanentsEffect.upToOneOfThemForEach(Subjects.eachOpponent(),
                    Subjects.creaturesYouControl(), "a creature you control");

            assertThat(choice.chosenByEach()).isFalse();
            assertThatThrownBy(() -> choice.startingWith(ChoosePermanentsEffect.FirstChooser.YOU))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("A player who may choose none is asked even about one candidate, and may choose none")
        void mayChooseNone() {
            ChoosePermanentsEffect theirsOnly = ChoosePermanentsEffect.eachChoosesOneOf(Subjects.eachPlayer(),
                            Subjects.controlledBy(Subjects.eachOpponent(), new PermanentIsCreaturePredicate()),
                            "a creature")
                    .eachMayChooseNone();
            choose = theirsOnly;
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(theirs));
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));
            when(gameQueryService.findPermanentById(gd, theirs.getId())).thenReturn(theirs);
            when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

            handler.resolve(gd, entry, choose);

            var asked = inOrder(playerInputService);
            asked.verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(theirs.getId())), eq(1),
                    argThat(context -> context instanceof MultiPermanentChoiceContext.ChoosePermanents choice
                            && choice.minimum() == 0 && choice.laterChoices().size() == 1),
                    any(GameText.class));
            var context = new MultiPermanentChoiceContext.ChoosePermanents(choose, 0, controllerId, List.of(),
                    List.of(new PermanentChoiceContext.RecordChosenPermanents.Offer(opponentId,
                            List.of(theirs.getId()), GameText.plain("choose"))));
            assertThat(handler.completeMultiChoice(gd, List.of(), context)).isTrue();
            asked.verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(opponentId),
                    eq(List.of(theirs.getId())), eq(1), any(MultiPermanentChoiceContext.ChoosePermanents.class),
                    any(GameText.class));

            var last = new MultiPermanentChoiceContext.ChoosePermanents(choose, 0, opponentId, List.of(), List.of());
            assertThat(handler.completeMultiChoice(gd, List.of(theirs.getId()), last)).isFalse();
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(theirs.getId());
        }

        @Test
        @DisplayName("Each chooses several of their own; one with no more than that many chooses them all unasked")
        void eachChoosesSeveralUnaskedWhenNoMore() {
            Permanent yoursToo = land("Forest");
            choose = ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 2, Subjects.allLands(), "two lands");
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(yours, yoursToo, theirs));
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));
            when(gameQueryService.findPermanentById(eq(gd), any())).thenAnswer(invocation -> {
                UUID id = invocation.getArgument(1);
                return List.of(yours, yoursToo, theirs).stream().filter(p -> p.getId().equals(id)).findFirst()
                        .orElse(null);
            });
            lenient(yours, controllerId);
            lenient(yoursToo, controllerId);
            lenient(theirs, opponentId);
            when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(2);

            handler.resolve(gd, entry, choose);

            verify(playerInputService, never()).beginMultiPermanentChoice(any(), any(), any(), anyInt(),
                    any(), any(GameText.class));
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(yours.getId(), yoursToo.getId(), theirs.getId());
        }

        @Test
        @DisplayName("Each keeps a count read as the step resolves; with a count of 0 nothing is chosen")
        void eachChoosesADynamicCountOfZeroChoosesNothing() {
            Permanent yoursToo = land("Forest");
            choose = ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(),
                    new LeastAmongPlayers(new PermanentCount(new PermanentIsLandPredicate(), CountScope.CONTROLLER)),
                    Subjects.allLands(), "lands");
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(yours, yoursToo, theirs));
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));
            when(amountEvaluationService.evaluate(eq(gd), eq(choose.maximum()), any())).thenReturn(0);

            handler.resolve(gd, entry, choose);

            verify(playerInputService, never()).beginMultiPermanentChoice(any(), any(), any(), anyInt(),
                    any(), any(GameText.class));
            verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(),
                    any(PermanentChoiceContext.class), any(GameText.class));
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds()).isEmpty();
        }

        @Test
        @DisplayName("A player with more candidates than they must choose is asked for exactly that many")
        void eachChoosesSeveralAskedForExactlyThatMany() {
            Permanent second = land("Forest");
            Permanent third = land("Island");
            choose = ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 2, Subjects.allLands(), "two lands");
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(yours, second, third, theirs));
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));
            when(gameQueryService.findPermanentById(eq(gd), any())).thenAnswer(invocation -> {
                UUID id = invocation.getArgument(1);
                return List.of(yours, second, third, theirs).stream().filter(p -> p.getId().equals(id))
                        .findFirst().orElse(null);
            });
            lenient(yours, controllerId);
            lenient(second, controllerId);
            lenient(third, controllerId);
            lenient(theirs, opponentId);
            when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(2);

            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(yours.getId(), second.getId(), third.getId())), eq(2),
                    argThat(context -> context instanceof MultiPermanentChoiceContext.ChoosePermanents choice
                            && choice.minimum() == 2 && choice.laterChoices().size() == 1),
                    any(GameText.class));
        }

        @Test
        @DisplayName("One or two of their own: asked for one to two, a lone one taken unasked, each one's order kept")
        void eachChoosesOneOrTwoKeepingTheirOrder() {
            Permanent yoursToo = land("Forest");
            choose = ChoosePermanentsEffect.eachChoosesBetween(Subjects.eachPlayer(), 1, 2, Subjects.allLands(),
                    "one or two lands");
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(yours, yoursToo, theirs));
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));
            when(gameQueryService.findPermanentById(eq(gd), any())).thenAnswer(invocation -> {
                UUID id = invocation.getArgument(1);
                return List.of(yours, yoursToo, theirs).stream().filter(p -> p.getId().equals(id)).findFirst()
                        .orElse(null);
            });
            lenient(yours, controllerId);
            lenient(yoursToo, controllerId);
            lenient(theirs, opponentId);
            when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(2);

            handler.resolve(gd, entry, choose);

            var asked = ArgumentCaptor.forClass(MultiPermanentChoiceContext.class);
            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(yours.getId(), yoursToo.getId())), eq(2), asked.capture(), any(GameText.class));
            var context = (MultiPermanentChoiceContext.ChoosePermanents) asked.getValue();
            assertThat(context.minimum()).isEqualTo(1);

            assertThat(handler.completeMultiChoice(gd, List.of(yoursToo.getId(), yours.getId()), context)).isFalse();

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).choices()).containsExactly(
                    new StepOutcome.Choice(controllerId, yoursToo.getId()),
                    new StepOutcome.Choice(controllerId, yours.getId()),
                    new StepOutcome.Choice(opponentId, theirs.getId()));
            assertThatThrownBy(() -> ChoosePermanentsEffect.eachChoosesBetween(Subjects.eachPlayer(), 2, 1,
                    Subjects.allLands(), "lands")).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("A choice with a total power limit rejects more power, a negative power subtracting from it")
        void totalPowerLimit() {
            Permanent negative = land("Negative");
            ChoosePermanentsEffect limited = ChoosePermanentsEffect.eachChoosesAnyNumber(Subjects.eachPlayer(),
                    Subjects.allCreatures(), "any number of creatures").withTotalPowerAtMost(4);
            when(gameQueryService.findPermanentById(eq(gd), any())).thenAnswer(invocation -> {
                UUID id = invocation.getArgument(1);
                return List.of(yours, theirs, negative).stream().filter(p -> p.getId().equals(id))
                        .findFirst().orElse(null);
            });
            when(gameQueryService.getEffectivePower(gd, yours)).thenReturn(3);
            when(gameQueryService.getEffectivePower(gd, theirs)).thenReturn(2);
            when(gameQueryService.getEffectivePower(gd, negative)).thenReturn(-1);
            var context = new MultiPermanentChoiceContext.ChoosePermanents(limited, 0);

            assertThatThrownBy(() -> handler.validateChoice(gd, controllerId,
                    List.of(yours.getId(), theirs.getId()), context))
                    .isInstanceOf(IllegalStateException.class);
            handler.validateChoice(gd, controllerId, List.of(yours.getId(), theirs.getId(), negative.getId()), context);
        }

        /** Two lands of player1's: {@code yours} a Plains and an Island, {@code yoursToo} only an Island. */
        private Permanent setUpOneOfEach(ChoosePermanentsEffect effect, Permanent yoursToo) {
            choose = effect;
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(yours, yoursToo));
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));
            org.mockito.Mockito.lenient().when(gameQueryService.findPermanentById(eq(gd), any()))
                    .thenAnswer(invocation -> {
                UUID id = invocation.getArgument(1);
                return List.of(yours, yoursToo).stream().filter(p -> p.getId().equals(id)).findFirst().orElse(null);
            });
            lenient(yours, controllerId);
            lenient(yoursToo, controllerId);
            org.mockito.Mockito.lenient().when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), any(),
                    any())).thenAnswer(invocation -> {
                Permanent permanent = invocation.getArgument(1);
                CardSubtype subtype = ((PermanentHasSubtypePredicate) invocation.getArgument(2)).subtype();
                return subtype == CardSubtype.ISLAND || permanent == yours;
            });
            org.mockito.Mockito.lenient().when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);
            return yoursToo;
        }

        @Test
        @DisplayName("One of each quality: a quality with one candidate is taken unasked, and a permanent chosen for one"
                + " quality is offered again for another")
        void oneOfEachOffersAPermanentAgain() {
            Permanent island = setUpOneOfEach(ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(),
                    Subjects.allLands(), "a land of each basic land type",
                    ChoosePermanentsEffect.Each.ofSubtypes(List.of(CardSubtype.PLAINS, CardSubtype.ISLAND))),
                    land("Island"));

            handler.resolve(gd, entry, choose);

            var islandChoice = (PermanentChoiceContext.RecordChosenPermanents) lastPermanentChoiceContext(playerInputService);
            verify(playerInputService).beginPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(yours.getId(), island.getId())), any(PermanentChoiceContext.class),
                    readsPublicly("Demonic Hordes — choose an Island you control (a land of each basic land type)."));
            assertThat(islandChoice.chosenBefore()).containsExactly(new StepOutcome.Choice(controllerId, yours.getId()));
            assertThat(handler.completeSingleChoice(gd, yours.getId(), islandChoice)).isFalse();
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(yours.getId());
        }

        @Test
        @DisplayName("Up to one of each, each offered once: asked even about one, and what was chosen isn't offered"
                + " again")
        void upToOneOfEachOfferedOnce() {
            Permanent island = setUpOneOfEach(ChoosePermanentsEffect.eachChoosesUpToOneOfEach(Subjects.eachPlayer(),
                    Subjects.allLands(), "a party",
                    ChoosePermanentsEffect.Each.ofSubtypes(List.of(CardSubtype.PLAINS, CardSubtype.ISLAND)))
                    .offeringEachOnce(), land("Island"));

            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(yours.getId())), eq(1), any(MultiPermanentChoiceContext.ChoosePermanents.class),
                    readsPublicly("Demonic Hordes — you may choose a Plains you control (a party)."));
            var plainsChoice = new MultiPermanentChoiceContext.ChoosePermanents(choose, 0, controllerId, List.of(),
                    List.of(new PermanentChoiceContext.RecordChosenPermanents.Offer(controllerId,
                            List.of(yours.getId(), island.getId()), GameText.plain("island"))));
            assertThat(handler.completeMultiChoice(gd, List.of(yours.getId()), plainsChoice)).isTrue();
            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(island.getId())), eq(1), any(MultiPermanentChoiceContext.ChoosePermanents.class),
                    eq(GameText.plain("island")));
        }

        @Test
        @DisplayName("In full: a permanent that would leave none for a later quality isn't offered, so a lone option"
                + " is taken unasked and each quality gets a different permanent")
        void inFullOffersOnlyWhatLeavesOneForEachLaterQuality() {
            Permanent island = setUpOneOfEach(ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(),
                    Subjects.allLands(), "an Island and a Plains",
                    ChoosePermanentsEffect.Each.ofSubtypes(List.of(CardSubtype.ISLAND, CardSubtype.PLAINS)))
                    .inFullOrNotAtAll(), land("Island"));

            handler.resolve(gd, entry, choose);

            verify(playerInputService, org.mockito.Mockito.never()).beginPermanentChoice(any(), any(), any(), any(),
                    any(GameText.class));
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(island.getId(), yours.getId());
        }

        @Test
        @DisplayName("In full: a player who couldn't choose a different permanent for each quality chooses none")
        void inFullChoosesNoneWhenAQualityWouldBeLeftEmpty() {
            setUpOneOfEach(ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(), Subjects.allLands(),
                    "two Plains", ChoosePermanentsEffect.Each.ofSubtypes(List.of(CardSubtype.PLAINS,
                            CardSubtype.PLAINS))).inFullOrNotAtAll(), land("Island"));

            handler.resolve(gd, entry, choose);

            verify(playerInputService, org.mockito.Mockito.never()).beginPermanentChoice(any(), any(), any(), any(),
                    any(GameText.class));
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds()).isEmpty();
        }

        /** Resolves {@code effect}, asking the controller alone, over {@code permanents} with the qualities named. */
        private void resolveQualities(ChoosePermanentsEffect effect, Map<Permanent, Set<CardSubtype>> permanents) {
            choose = effect;
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            Map<UUID, Permanent> byId = new HashMap<>();
            permanents.keySet().forEach(permanent -> byId.put(permanent.getId(), permanent));
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.copyOf(permanents.keySet()));
            when(subjectResolutionService.players(gd, entry, choose, choose.oneForEach()))
                    .thenReturn(List.of(controllerId));
            when(gameQueryService.findPermanentById(eq(gd), any()))
                    .thenAnswer(invocation -> byId.get(invocation.<UUID>getArgument(1)));
            when(gameQueryService.findPermanentController(eq(gd), any())).thenReturn(controllerId);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), any(), any()))
                    .thenAnswer(invocation -> permanents.get(invocation.<Permanent>getArgument(1)).contains(
                            invocation.<PermanentHasSubtypePredicate>getArgument(2).subtype()));
            when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);
            handler.resolve(gd, entry, choose);
        }

        private ChoosePermanentsEffect asManyAsPossible(List<CardSubtype> qualities) {
            return ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(), Subjects.allLands(), "lands",
                    ChoosePermanentsEffect.Each.ofSubtypes(qualities)).asManyAsPossible();
        }

        @Test
        @DisplayName("As many as possible: a permanent needed for a later quality isn't offered for an earlier one"
                + " while another is, even where a quality has no permanent at all")
        void asManyAsPossibleKeepsWhatALaterQualityNeeds() {
            Permanent both = land("Tundra");
            Permanent plains = land("Plains");
            resolveQualities(asManyAsPossible(
                            List.of(CardSubtype.PLAINS, CardSubtype.SWAMP, CardSubtype.ISLAND)),
                    Map.of(both, Set.of(CardSubtype.PLAINS, CardSubtype.ISLAND), plains, Set.of(CardSubtype.PLAINS)));

            verify(playerInputService, never()).beginPermanentChoice(any(), any(), any(), any(), any(GameText.class));
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(plains.getId(), both.getId());
        }

        @Test
        @DisplayName("As many as possible: a lone permanent with two qualities is chosen for one of them")
        void asManyAsPossibleWithFewerThanTheQualities() {
            Permanent both = land("Tundra");
            resolveQualities(asManyAsPossible(List.of(CardSubtype.PLAINS, CardSubtype.ISLAND)),
                    Map.of(both, Set.of(CardSubtype.PLAINS, CardSubtype.ISLAND)));

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).choices())
                    .containsExactly(new StepOutcome.Choice(controllerId, both.getId()));
        }

        @Test
        @DisplayName("As many as possible among hundreds of permanents with several qualities doesn't try their"
                + " combinations")
        void asManyAsPossibleAmongManyPermanents() {
            Map<Permanent, Set<CardSubtype>> permanents = new LinkedHashMap<>();
            for (int i = 0; i < 400; i++) {
                permanents.put(land("Land " + i),
                        Set.of(CardSubtype.PLAINS, CardSubtype.ISLAND, CardSubtype.SWAMP));
            }
            Permanent last = land("Last");
            permanents.put(last, Set.of(CardSubtype.values()));

            org.junit.jupiter.api.Assertions.assertTimeoutPreemptively(java.time.Duration.ofSeconds(20), () ->
                    resolveQualities(asManyAsPossible(List.of(CardSubtype.PLAINS, CardSubtype.ISLAND,
                            CardSubtype.SWAMP, CardSubtype.MOUNTAIN, CardSubtype.FOREST)), permanents));

            // Mountain and Forest have the one land between them: it is kept for one of them.
            verify(playerInputService).beginPermanentChoice(eq(gd), eq(controllerId),
                    org.mockito.ArgumentMatchers.argThat(ids -> ids.size() == 400 && !ids.contains(last.getId())),
                    any(PermanentChoiceContext.class), any(GameText.class));
        }

        @Test
        @DisplayName("As many as possible is a player's own choice of one of each quality")
        void asManyAsPossibleShape() {
            assertThatThrownBy(() -> ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(), "a creature")
                    .asManyAsPossible()).isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(() -> anyCreature().asManyAsPossible()).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("One of each quality among all permanents is the controller's choice, whoever controls them")
        void oneOfEachAmongAll() {
            Permanent first = land("Plains A");
            Permanent second = land("Plains B");
            Map<Permanent, Set<CardSubtype>> permanents = new LinkedHashMap<>();
            permanents.put(first, Set.of(CardSubtype.PLAINS));
            permanents.put(second, Set.of(CardSubtype.PLAINS));
            org.mockito.Mockito.lenient().when(gameQueryService.findPermanentController(gd, second.getId()))
                    .thenReturn(opponentId);
            resolveQualities(ChoosePermanentsEffect.oneOfEach(Subjects.allLands(), "a land of each basic land type",
                    ChoosePermanentsEffect.Each.ofSubtypes(List.of(CardSubtype.PLAINS))), permanents);

            verify(playerInputService).beginPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(first.getId(), second.getId())), any(PermanentChoiceContext.class),
                    readsPublicly("Demonic Hordes — choose a Plains (a land of each basic land type)."));
        }

        @Test
        @DisplayName("One for each different power: each power is asked about from the least, a lone one taken unasked")
        void oneForEachDifferentPower() {
            choose = ChoosePermanentsEffect.oneForEachDifferent(ChoosePermanentsEffect.Different.POWER,
                    Subjects.allCreatures(), "a creature");
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            Permanent another = land("Bear Cub");
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(theirs, yours, another));
            when(gameQueryService.getEffectivePower(gd, yours)).thenReturn(2);
            when(gameQueryService.getEffectivePower(gd, another)).thenReturn(2);
            when(gameQueryService.getEffectivePower(gd, theirs)).thenReturn(3);
            List.of(yours, theirs, another).forEach(permanent ->
                    when(gameQueryService.findPermanentById(gd, permanent.getId())).thenReturn(permanent));
            when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

            handler.resolve(gd, entry, choose);

            verify(playerInputService).beginPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(yours.getId(), another.getId())), any(PermanentChoiceContext.class),
                    readsPublicly("Demonic Hordes — choose a creature with power 2."));
            var asked = (PermanentChoiceContext.RecordChosenPermanents) lastPermanentChoiceContext(playerInputService);
            assertThat(handler.completeSingleChoice(gd, another.getId(), asked)).isFalse();
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(another.getId(), theirs.getId());
        }

        @Test
        @DisplayName("To destroy: an indestructible permanent isn't offered while another is tied with it")
        void toDestroyLeavesOutIndestructible() {
            org.mockito.Mockito.lenient().when(gameQueryService.hasKeyword(gd, theirs, Keyword.INDESTRUCTIBLE))
                    .thenReturn(true);
            org.mockito.Mockito.lenient().when(gameQueryService.choosablePermanentIds(eq(gd), any()))
                    .thenAnswer(invocation -> invocation.getArgument(1));
            resolve(anyCreature().breakingTies().toDestroy(), List.of(controllerId));

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(yours.getId());
        }

        @Test
        @DisplayName("Secretly: nothing is logged until all have chosen, then who chose what")
        void secretChoicesAreRevealedTogether() {
            resolve(anyCreature().secretly(), List.of(controllerId, opponentId));
            var first = (PermanentChoiceContext.RecordChosenPermanents) lastPermanentChoiceContext(playerInputService);

            handler.completeSingleChoice(gd, theirs.getId(), first);
            verify(gameLogService, never()).append(any(), any());
            var second = (PermanentChoiceContext.RecordChosenPermanents) lastPermanentChoiceContext(playerInputService);
            handler.completeSingleChoice(gd, yours.getId(), second);

            verify(gameLogService).append(eq(gd), org.mockito.ArgumentMatchers.argThat(line -> line.plainText()
                    .equals("Player1 chose Hill Giant and Player2 chose Grizzly Bears.")));
        }

        @Test
        @DisplayName("To sacrifice: a permanent whose controller the effect can't make sacrifice isn't offered")
        void toSacrificeLeavesOutWhatCantBeCausedToBeSacrificed() {
            when(gameQueryService.canEffectCauseSacrifice(gd, opponentId, controllerId)).thenReturn(false);
            resolve(ChoosePermanentsEffect.eachChoosesOne(Subjects.eachPlayer(), Subjects.allCreatures(),
                    "a creature").toSacrifice(), List.of(controllerId, opponentId));

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(yours.getId());
        }

        @Test
        @DisplayName("Only a player's own choice of one of each quality is made in full or not at all")
        void inFullShape() {
            assertThatThrownBy(() -> ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(), "a creature")
                    .inFullOrNotAtAll()).isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(() -> ChoosePermanentsEffect.oneOfEachForEach(Subjects.eachPlayer(),
                    Subjects.allLands(), "lands", ChoosePermanentsEffect.Each.ofSubtypes(List.of(CardSubtype.ISLAND)))
                    .inFullOrNotAtAll()).isInstanceOf(IllegalStateException.class);
            assertThat(ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(), Subjects.allLands(),
                    "lands", ChoosePermanentsEffect.Each.ofSubtypes(List.of(CardSubtype.ISLAND)))
                    .inFullOrNotAtAll().eachChoice().offeredOnce()).isTrue();
        }

        @Test
        @DisplayName("You choose one of each quality for each player: you are asked about that player's permanents, and"
                + " a quality with one candidate is taken unasked")
        void youChooseOneOfEachForEachPlayer() {
            Permanent both = land("Plains Island");
            Permanent island = land("Island");
            choose = ChoosePermanentsEffect.oneOfEachForEach(Subjects.eachPlayer(), Subjects.allLands(),
                    "a land of each basic land type",
                    ChoosePermanentsEffect.Each.ofSubtypes(List.of(CardSubtype.PLAINS, CardSubtype.ISLAND)));
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(both, island));
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));
            when(gameQueryService.findPermanentById(eq(gd), any())).thenAnswer(invocation -> {
                UUID id = invocation.getArgument(1);
                return List.of(both, island).stream().filter(p -> p.getId().equals(id)).findFirst().orElse(null);
            });
            lenient(both, opponentId);
            lenient(island, opponentId);
            org.mockito.Mockito.lenient().when(predicateEvaluationService.matchesPermanentPredicate(eq(gd), any(),
                    any())).thenAnswer(invocation -> {
                Permanent permanent = invocation.getArgument(1);
                CardSubtype subtype = ((PermanentHasSubtypePredicate) invocation.getArgument(2)).subtype();
                return subtype == CardSubtype.ISLAND || permanent == both;
            });
            org.mockito.Mockito.lenient().when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);

            handler.resolve(gd, entry, choose);

            var islandChoice = (PermanentChoiceContext.RecordChosenPermanents) lastPermanentChoiceContext(playerInputService);
            verify(playerInputService).beginPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(both.getId(), island.getId())), any(PermanentChoiceContext.class),
                    readsPublicly("Demonic Hordes — choose an Island Player2 controls (a land of each basic land type)."));
            assertThat(islandChoice.chosenBefore()).containsExactly(new StepOutcome.Choice(controllerId, both.getId()));
            assertThat(handler.completeSingleChoice(gd, island.getId(), islandChoice)).isFalse();
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(both.getId(), island.getId());
        }

        @Test
        @DisplayName("You choosing one of each for each player takes no first chooser and offers a permanent again;"
                + " card types are qualities too")
        void oneOfEachForEachShape() {
            ChoosePermanentsEffect.Each[] types = ChoosePermanentsEffect.Each.ofCardTypes(
                    List.of(CardType.ARTIFACT, CardType.CREATURE));

            assertThat(types).extracting(ChoosePermanentsEffect.Each::label)
                    .containsExactly("an artifact", "a creature");
            assertThatThrownBy(() -> ChoosePermanentsEffect.oneOfEachForEach(Subjects.eachPlayer(),
                    Subjects.allPermanents(), "permanents")).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> ChoosePermanentsEffect.oneOfEachForEach(Subjects.eachPlayer(),
                    Subjects.allPermanents(), "permanents", types).offeringEachOnce())
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> ChoosePermanentsEffect.oneOfEachForEach(Subjects.eachPlayer(),
                            Subjects.allPermanents(), "permanents", types)
                    .startingWith(ChoosePermanentsEffect.FirstChooser.YOU))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("One of each quality needs a quality; a choice among a player's own offers each once only for"
                + " several qualities")
        void oneOfEachShape() {
            assertThatThrownBy(() -> ChoosePermanentsEffect.eachChoosesOneOfEach(Subjects.eachPlayer(),
                    Subjects.allLands(), "lands")).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> ChoosePermanentsEffect.eachChoosesOne(Subjects.eachPlayer(),
                    Subjects.allCreatures(), "a creature").offeringEachOnce())
                    .isInstanceOf(IllegalArgumentException.class);
            assertThat(ChoosePermanentsEffect.Each.ofSubtypes(List.of(CardSubtype.ISLAND, CardSubtype.CLERIC)))
                    .extracting(ChoosePermanentsEffect.Each::label).containsExactly("an Island", "a Cleric");
        }

        @Test
        @DisplayName("Only a choice each player makes takes a first chooser or a choice of none")
        void orderNeedsAnEachChoice() {
            ChoosePermanentsEffect plain = ChoosePermanentsEffect.exactly(1, Subjects.creaturesYouControl(),
                    "a creature");

            assertThatThrownBy(() -> plain.startingWith(ChoosePermanentsEffect.FirstChooser.YOU))
                    .isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(plain::eachMayChooseNone).isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("Each player choosing among their permanents and the cards in their hand")
    class HandToo {

        private Permanent yours;
        private Permanent theirs;
        private Card yourCard;
        private Card theirCard;

        @BeforeEach
        void setUpPlayers() {
            gd.orderedPlayerIds.add(controllerId);
            gd.orderedPlayerIds.add(opponentId);
            yours = land("Grizzly Bears");
            theirs = land("Hill Giant");
            yourCard = new Card();
            theirCard = new Card();
            gd.playerHands.put(controllerId, new java.util.ArrayList<>(List.of(yourCard)));
            gd.playerHands.put(opponentId, new java.util.ArrayList<>(List.of(theirCard)));
        }

        private ChoosePermanentsEffect oneEach() {
            return ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 1, Subjects.allPermanents(),
                    "a card from your hand or a permanent you control").andCardsInTheirHand();
        }

        private StackEntry resolve(ChoosePermanentsEffect choose, List<Permanent> permanents) {
            StackEntry entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates())).thenReturn(permanents);
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));
            org.mockito.Mockito.lenient().when(gameQueryService.findPermanentById(eq(gd), any()))
                    .thenAnswer(invocation -> {
                        UUID id = invocation.getArgument(1);
                        return permanents.stream().filter(p -> p.getId().equals(id)).findFirst().orElse(null);
                    });
            org.mockito.Mockito.lenient().when(gameQueryService.findPermanentController(gd, yours.getId()))
                    .thenReturn(controllerId);
            org.mockito.Mockito.lenient().when(gameQueryService.findPermanentController(gd, theirs.getId()))
                    .thenReturn(opponentId);
            when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);
            handler.resolve(gd, entry, choose);
            return entry;
        }

        @Test
        @DisplayName("Each is offered the cards of their own hand beside their permanents, asked even for one")
        void offersTheirOwnHandBesideTheirPermanents() {
            resolve(oneEach(), List.of(yours, theirs));

            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId), eq(List.of(yours.getId())),
                    eq(List.of(yourCard.getId())), eq(1),
                    argThat(context -> context instanceof MultiPermanentChoiceContext.ChoosePermanents choice
                            && choice.minimum() == 1 && choice.laterChoices().size() == 1),
                    any(GameText.class));
        }

        @Test
        @DisplayName("A chosen hand card is one of the CHOOSE step's objects and a card in that hand")
        void recordsAChosenHandCardAsACardInThatHand() {
            ChoosePermanentsEffect choose = oneEach();
            StackEntry entry = resolve(choose, List.of(yours, theirs));
            var context = new MultiPermanentChoiceContext.ChoosePermanents(choose, 1, controllerId, List.of(),
                    List.of(new PermanentChoiceContext.RecordChosenPermanents.Offer(opponentId,
                            List.of(theirs.getId(), theirCard.getId()), GameText.plain("choose"))));

            assertThat(handler.completeMultiChoice(gd, List.of(yourCard.getId()), context)).isTrue();
            var last = (MultiPermanentChoiceContext.ChoosePermanents)
                    org.mockito.Mockito.mockingDetails(playerInputService).getInvocations().stream()
                            .filter(call -> call.getMethod().getName().equals("beginMultiPermanentChoice"))
                            .reduce((first, second) -> second).orElseThrow().getArgument(5);
            assertThat(handler.completeMultiChoice(gd, List.of(theirs.getId()), last)).isFalse();

            StepOutcome chosen = entry.getResolutionResults().outcome(StepKind.CHOOSE);
            assertThat(chosen.objectIds()).containsExactly(yourCard.getId(), theirs.getId());
            assertThat(chosen.movedCards()).singleElement().satisfies(card -> {
                assertThat(card.cardId()).isEqualTo(yourCard.getId());
                assertThat(card.zone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.HAND);
                assertThat(card.ownerId()).isEqualTo(controllerId);
            });
            assertThat(chosen.choices()).extracting(StepOutcome.Choice::chooserId)
                    .containsExactly(controllerId, opponentId);
        }

        @Test
        @DisplayName("With no permanents, a player's lone hand card is chosen unasked")
        void choosesALoneHandCardUnasked() {
            gd.playerHands.put(opponentId, new java.util.ArrayList<>());

            StackEntry entry = resolve(oneEach(), List.of());

            verify(playerInputService, never()).beginMultiPermanentChoice(any(), any(), any(), any(), anyInt(),
                    any(), any(GameText.class));
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(yourCard.getId());
        }

        @Test
        @DisplayName("Only each player's plain choice among their own permanents takes in their hand")
        void onlyAnOwnChoiceTakesInTheHand() {
            ChoosePermanentsEffect amongAll = ChoosePermanentsEffect.eachChoosesOneOf(Subjects.eachPlayer(),
                    Subjects.allPermanents(), "a permanent");

            assertThatThrownBy(amongAll::andCardsInTheirHand).isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("A choice paid for")
    class PaidFor {

        private final Permanent first = land("First");
        private final Permanent second = land("Second");
        private final Permanent third = land("Third");
        private final Permanent theirs = land("Theirs");
        private ChoosePermanentsEffect choose;
        private StackEntry entry;

        @BeforeEach
        void setUpPaidFor() {
            choose = ChoosePermanentsEffect.eachChoosesWhichToPayFor(Subjects.eachPlayer(), Subjects.allCreatures(),
                    new PayLifeCost(3), "any number of creatures");
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            gd.playerIds.add(controllerId);
            gd.playerIds.add(opponentId);
            org.mockito.Mockito.lenient().when(gameQueryService.findPermanentById(eq(gd), any()))
                    .thenAnswer(invocation -> {
                        UUID id = invocation.getArgument(1);
                        return List.of(first, second, third, theirs).stream().filter(p -> p.getId().equals(id))
                                .findFirst().orElse(null);
                    });
            for (Permanent mine : List.of(first, second, third)) {
                org.mockito.Mockito.lenient().when(gameQueryService.findPermanentController(gd, mine.getId()))
                        .thenReturn(controllerId);
            }
            org.mockito.Mockito.lenient().when(gameQueryService.findPermanentController(gd, theirs.getId()))
                    .thenReturn(opponentId);
            org.mockito.Mockito.lenient().when(amountEvaluationService.evaluate(eq(gd), eq(new Fixed(3)), any()))
                    .thenReturn(3);
        }

        @Test
        @DisplayName("Each chooser is offered no more than their life pays for, every one of their objects asked about")
        void offersNoMoreThanTheLifePaysFor() {
            gd.playerLifeTotals.put(controllerId, 7);
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(first, second, third, theirs));
            when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));
            when(costPayment.canPayLife(gd, controllerId, 3)).thenReturn(true);

            handler.resolve(gd, entry, choose);

            verify(gameQueryService, never()).cantBeChosen(any(), any());
            verify(playerInputService).beginRuleMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(first.getId(), second.getId(), third.getId())), eq(2),
                    argThat(context -> context instanceof MultiPermanentChoiceContext.ChoosePermanents choice
                            && choice.askedAbout().equals(java.util.Map.of(controllerId, 3, opponentId, 1))),
                    readsPublicly("Demonic Hordes — choose any number of creatures you control and pay 3 life for each."));
        }

        @Test
        @DisplayName("After the last answer each pays for all theirs at once; the step is what was paid for and keeps"
                + " how many each didn't pay for")
        void paysOnceEachAndRecordsWhatWasPaidFor() {
            when(costPayment.pay(eq(gd), argThat(player -> player.getId().equals(controllerId)),
                    eq(new PayLifeCost(6)), any())).thenReturn(ResolutionCostPaymentService.Outcome.PAID);
            when(costPayment.pay(eq(gd), argThat(player -> player.getId().equals(opponentId)),
                    eq(new PayLifeCost(3)), any())).thenReturn(ResolutionCostPaymentService.Outcome.NOT_PAID);
            var last = new MultiPermanentChoiceContext.ChoosePermanents(choose, 0, opponentId,
                    List.of(new StepOutcome.Choice(controllerId, first.getId()),
                            new StepOutcome.Choice(controllerId, second.getId())),
                    List.of(), java.util.Map.of(controllerId, 3, opponentId, 1));

            assertThat(handler.completeMultiChoice(gd, List.of(theirs.getId()), last)).isFalse();

            StepOutcome chosen = entry.getResolutionResults().outcome(StepKind.CHOOSE);
            assertThat(chosen.objectIds()).containsExactly(first.getId(), second.getId());
            assertThat(chosen.amountByPlayer()).isEqualTo(java.util.Map.of(controllerId, 1, opponentId, 1));
        }

        @Test
        @DisplayName("A mana cost is offered as many times as the mana the chooser could make pays it, a sacrifice for"
                + " mana included")
        void offersNoMoreThanTheResolutionPaymentManaPays() {
            ChoosePermanentsEffect paidWithMana = ChoosePermanentsEffect.eachChoosesWhichToPayFor(
                    Subjects.eachPlayer(), Subjects.allCreatures(), new PayManaCost("{1}"), "any number of creatures");
            StackEntry manaEntry = entry(paidWithMana);
            gd.pendingEffectResolutionEntry = manaEntry;
            gd.playerManaPools.put(controllerId, new com.github.laxika.magicalvibes.model.ManaPool());
            com.github.laxika.magicalvibes.model.VirtualManaPool potential =
                    new com.github.laxika.magicalvibes.model.VirtualManaPool();
            potential.add(com.github.laxika.magicalvibes.model.ManaColor.BLACK, 2);
            when(potentialManaService.buildManaWindowPool(gd, controllerId)).thenReturn(potential);
            when(subjectResolutionService.permanents(gd, manaEntry, paidWithMana, paidWithMana.candidates()))
                    .thenReturn(List.of(first, second, third));
            when(subjectResolutionService.players(gd, manaEntry, paidWithMana, Subjects.eachPlayer()))
                    .thenReturn(List.of(controllerId, opponentId));

            handler.resolve(gd, manaEntry, paidWithMana);

            verify(playerInputService).beginRuleMultiPermanentChoice(eq(gd), eq(controllerId),
                    eq(List.of(first.getId(), second.getId(), third.getId())), eq(2), any(),
                    any(com.github.laxika.magicalvibes.model.text.GameText.class));
        }

        @Test
        @DisplayName("A mana answer the chooser's mana pool doesn't pay now is rejected")
        void rejectsMoreThanThePoolPays() {
            ChoosePermanentsEffect paidWithMana = ChoosePermanentsEffect.anyNumber(Subjects.allCreatures(),
                    "any number of creatures").payingForEach(new PayManaCost("{2}"));
            var context = new MultiPermanentChoiceContext.ChoosePermanents(paidWithMana, 0);
            com.github.laxika.magicalvibes.model.ManaPool pool = new com.github.laxika.magicalvibes.model.ManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 3);
            gd.playerManaPools.put(controllerId, pool);

            assertThatThrownBy(() -> handler.validateChoice(gd, controllerId,
                    List.of(first.getId(), second.getId()), context)).isInstanceOf(IllegalStateException.class);
            handler.validateChoice(gd, controllerId, List.of(first.getId()), context);
        }

        @Test
        @DisplayName("Only any number of permanents is paid for, with a plain mana cost or life")
        void shape() {
            assertThatThrownBy(() -> new ChoosePermanentsEffect.PaidFor(PayManaCost.x(), false))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> ChoosePermanentsEffect.exactly(1, Subjects.allCreatures(), "a creature")
                    .payingForEach(new PayManaCost("{1}"))).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    @DisplayName("One for each host is the controller's own choice of up to one")
    void oneForEachHostIsTheControllersChoiceOfUpToOne() {
        ChoosePermanentsEffect choose = ChoosePermanentsEffect.upToOneForEachHost(Subjects.createdThisResolution(),
                Subjects.controlledBy(Subjects.you()), "an Equipment you control");

        assertThatThrownBy(() -> choose.chosenBy(Subjects.eachOpponent()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(choose::toSacrifice).isInstanceOf(IllegalArgumentException.class);
    }

    @Nested
    @DisplayName("Up to one for each host")
    class UpToOneForEachHost {

        private final Permanent firstToken = land("Dwarf Berserker A");
        private final Permanent secondToken = land("Dwarf Berserker B");
        private final Permanent sword = land("Sword");
        private final Permanent axe = land("Axe");
        private final ChoosePermanentsEffect choose = ChoosePermanentsEffect.upToOneForEachHost(
                Subjects.createdThisResolution(),
                Subjects.controlledBy(Subjects.you(), new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT)),
                "an Equipment you control");
        private StackEntry entry;

        @BeforeEach
        void setUpHosts() {
            entry = entry(choose);
            gd.pendingEffectResolutionEntry = entry;
            when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                    .thenReturn(List.of(sword, axe));
            when(subjectResolutionService.permanents(gd, entry, choose, Subjects.createdThisResolution()))
                    .thenReturn(List.of(firstToken, secondToken));
            when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(1);
        }

        private MultiPermanentChoiceContext.ChoosePermanents asked(List<UUID> offered) {
            var context = ArgumentCaptor.forClass(MultiPermanentChoiceContext.class);
            verify(playerInputService).beginMultiPermanentChoice(eq(gd), eq(controllerId), eq(offered), eq(1),
                    context.capture(), any(GameText.class));
            return (MultiPermanentChoiceContext.ChoosePermanents) context.getValue();
        }

        @Test
        @DisplayName("Each host is asked about in turn, one chosen for a host isn't offered for the next, and each"
                + " choice is recorded with its host")
        void eachHostInTurnWithDistinctChoices() {
            for (Permanent token : List.of(firstToken, secondToken)) {
                for (Permanent equipment : List.of(sword, axe)) {
                    when(equipSupport.canAttach(gd, equipment, token)).thenReturn(true);
                }
            }
            when(gameQueryService.findPermanentById(gd, sword.getId())).thenReturn(sword);
            when(gameQueryService.findPermanentById(gd, axe.getId())).thenReturn(axe);

            handler.resolve(gd, entry, choose);
            var first = asked(List.of(sword.getId(), axe.getId()));
            assertThat(first.minimum()).isZero();
            assertThat(first.chosenFor()).isEqualTo(firstToken.getId());

            clearInvocations(playerInputService);
            assertThat(handler.completeMultiChoice(gd, List.of(sword.getId()), first)).isTrue();
            var second = asked(List.of(axe.getId()));
            assertThat(second.chosenFor()).isEqualTo(secondToken.getId());

            assertThat(handler.completeMultiChoice(gd, List.of(axe.getId()), second)).isFalse();
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).choices()).containsExactly(
                    StepOutcome.Choice.of(controllerId, sword.getId(), firstToken.getId()),
                    StepOutcome.Choice.of(controllerId, axe.getId(), secondToken.getId()));
        }

        @Test
        @DisplayName("A host no candidate could be attached to isn't asked about, and choosing none records nothing")
        void hostNoCandidateFitsIsSkipped() {
            when(equipSupport.canAttach(gd, sword, firstToken)).thenReturn(false);
            when(equipSupport.canAttach(gd, axe, firstToken)).thenReturn(false);
            when(equipSupport.canAttach(gd, sword, secondToken)).thenReturn(true);
            when(equipSupport.canAttach(gd, axe, secondToken)).thenReturn(false);
            when(gameQueryService.findPermanentById(gd, sword.getId())).thenReturn(sword);

            handler.resolve(gd, entry, choose);
            var only = asked(List.of(sword.getId()));
            assertThat(only.chosenFor()).isEqualTo(secondToken.getId());
            assertThat(only.laterChoices()).isEmpty();

            assertThat(handler.completeMultiChoice(gd, List.of(), only)).isFalse();
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE)).isEqualTo(StepOutcome.NONE);
        }
    }

    /** A prompt that reads {@code text} to every player. */
    private static GameText readsPublicly(String text) {
        return argThat(prompt -> prompt != null && prompt.renderPublic().equals(text));
    }

    @Test
    @DisplayName("A number counted on the source is read from the source as it is now")
    void numberIsReadFromTheSourceAsItIs() {
        Permanent source = land("Tangle Wire");
        Permanent first = land("Swamp");
        Permanent second = land("Island");
        CountersOnSource fade = new CountersOnSource(CounterType.FADE);
        ChoosePermanentsEffect choose = new ChoosePermanentsEffect(Subjects.allLands(), fade, fade, null, "lands");
        StackEntry entry = entry(choose);
        when(subjectResolutionService.permanents(gd, entry, choose, choose.candidates()))
                .thenReturn(List.of(first, second));
        when(subjectResolutionService.sourceAsItIsOrLastWas(gd, entry)).thenReturn(source);
        when(amountEvaluationService.evaluate(eq(gd), eq(fade), argThat(context -> context.sourcePermanent() == source)))
                .thenReturn(2);

        handler.resolve(gd, entry, choose);

        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                .containsExactly(first.getId(), second.getId());
    }
}
