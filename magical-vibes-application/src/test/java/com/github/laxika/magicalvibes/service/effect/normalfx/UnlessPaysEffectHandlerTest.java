package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.UnlessAnswer;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.AllOfCost;
import com.github.laxika.magicalvibes.model.effect.DamageFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UnlessPaysEffectHandlerTest {

    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private GameQueryService gameQueryService;
    @Mock private GameLogService gameLogService;
    @Mock private LifeSupport lifeSupport;

    private UnlessPaysEffectHandler handler;
    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;
    private StackEntry spell;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerManaPools.put(player1Id, new ManaPool());
        Card elves = new Card();
        elves.setName("Llanowar Elves");
        elves.setType(CardType.CREATURE);
        spell = new StackEntry(StackEntryType.CREATURE_SPELL, elves, player1Id, elves.getName(), List.of());
        gd.stack.add(spell);
        lenient().when(subjectResolutionService.spellOnStack(any(), any(), any())).thenReturn(spell);
        handler = new UnlessPaysEffectHandler(subjectResolutionService, amountEvaluationService, gameQueryService,
                gameLogService, lifeSupport, com.github.laxika.magicalvibes.testutil.TestCostHandlers.registry(
                        null, null, gameLogService, null, gameQueryService, lifeSupport));
    }

    private StackEntry counterEntry(UnlessPaysEffect effect) {
        Card hatchling = new Card();
        hatchling.setName("Spiketail Hatchling");
        return TestStackDoor.triggered(hatchling, player2Id, hatchling.getName(), List.of(effect), 0,
                spell.getCard().getId(), null);
    }

    private void payerIsTheSpellsController(StackEntry entry, UnlessPaysEffect effect) {
        when(subjectResolutionService.players(gd, entry, effect, effect.payer())).thenReturn(List.of(player1Id));
    }

    @Test
    @DisplayName("Asks the spell's controller, naming the cost and the spell, when they can pay")
    void asksThePayerWhoCanPay() {
        gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
        UnlessPaysEffect effect = UnlessPaysEffect.counterUnlessPays(1);
        StackEntry entry = counterEntry(effect);
        payerIsTheSpellsController(entry, effect);

        handler.resolve(gd, entry, effect);

        assertThat(gd.resolvingMayEffectFromStack).isTrue();
        assertThat(gd.pendingMayAbilities).hasSize(1);
        PendingMayAbility ability = gd.pendingMayAbilities.getFirst();
        assertThat(ability.controllerId()).isEqualTo(player1Id);
        assertThat(ability.targetCardId()).isEqualTo(spell.getCard().getId());
        assertThat(ability.manaCost()).isEqualTo("{1}");
        assertThat(ability.description().renderPublic()).isEqualTo("Pay {1} to prevent Llanowar Elves from being countered?");
        assertThat(ability.effects()).containsExactly(effect);
        assertThat(ability.sourceControllerId()).isEqualTo(player2Id);
    }

    @Test
    @DisplayName("A payer without the mana can't pay, so isn't asked")
    void payerWithoutTheManaCantPay() {
        UnlessPaysEffect effect = UnlessPaysEffect.counterUnlessPays(1);
        StackEntry entry = counterEntry(effect);
        payerIsTheSpellsController(entry, effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);
    }

    @Test
    @DisplayName("Nothing is asked once the spell to counter left the stack (countered \"instead\" by an earlier instruction)")
    void nothingAskedOnceTheSpellLeft() {
        UnlessPaysEffect effect = UnlessPaysEffect.counterUnlessPays(1);
        StackEntry entry = counterEntry(effect);
        when(subjectResolutionService.spellOnStack(gd, entry, Subjects.targetSpell()))
                .thenReturn(null);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOTHING);
        handler.resolve(gd, entry, effect);

        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.resolvingMayEffectFromStack).isFalse();
    }

    @Test
    @DisplayName("A life ransom asks for the life, with no mana on the prompt")
    void lifeRansomAsksForLife() {
        gd.playerLifeTotals.put(player1Id, 20);
        UnlessPaysEffect effect = UnlessPaysEffect.counterUnlessPaysLife(3);
        StackEntry entry = counterEntry(effect);
        payerIsTheSpellsController(entry, effect);
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(3);
        when(gameQueryService.canPlayerLoseLife(gd, player1Id)).thenReturn(true);

        handler.resolve(gd, entry, effect);

        PendingMayAbility ability = gd.pendingMayAbilities.getFirst();
        assertThat(ability.manaCost()).isNull();
        assertThat(ability.additionalLifeCost()).isEqualTo(3);
        assertThat(ability.description().renderPublic()).isEqualTo("Pay 3 life to prevent Llanowar Elves from being countered?");
    }

    @Test
    @DisplayName("A player who can't lose life can't pay a life ransom (CR 119.8)")
    void playerWhoCantLoseLifeCantPayLife() {
        gd.playerLifeTotals.put(player1Id, 20);
        UnlessPaysEffect effect = UnlessPaysEffect.counterUnlessPaysLife(3);
        StackEntry entry = counterEntry(effect);
        payerIsTheSpellsController(entry, effect);
        when(amountEvaluationService.evaluate(eq(gd), any(), any())).thenReturn(3);
        when(gameQueryService.canPlayerLoseLife(gd, player1Id)).thenReturn(false);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);
    }

    @Test
    @DisplayName("An {X} ransom is the X announced for the countering spell or ability")
    void xRansomReadsTheAnnouncedX() {
        UnlessPaysEffect effect = UnlessPaysEffect.counterUnlessPaysX();
        StackEntry entry = counterEntry(effect);
        entry.setXValue(2);

        UnlessPaysEffectHandler.Ransom ransom = handler.alternatives(gd, entry, effect).getFirst();

        assertThat(ransom.manaCost()).isEqualTo("{2}");
        assertThat(ransom.xCost()).isTrue();
        assertThat(ransom.action()).isEqualTo("Pay {2}");
    }

    @Test
    @DisplayName("A dynamic ransom reads the source as it last existed once it was sacrificed")
    void dynamicRansomReadsTheSourceSnapshot() {
        Card refrain = new Card();
        refrain.setName("Lilting Refrain");
        Permanent source = new Permanent(refrain);
        source.setCounterCount(CounterType.VERSE, 2);
        UnlessPaysEffect effect = UnlessPaysEffect.counterUnlessPays(new CountersOnSource(CounterType.VERSE));
        StackEntry entry = counterEntry(effect);
        entry.setSourcePermanentSnapshot(source);
        when(amountEvaluationService.evaluate(eq(gd), eq(new CountersOnSource(CounterType.VERSE)), any()))
                .thenReturn(2);

        UnlessPaysEffectHandler.Ransom ransom = handler.alternatives(gd, entry, effect).getFirst();

        assertThat(ransom.manaCost()).isEqualTo("{2}");
        verify(amountEvaluationService).evaluate(eq(gd), eq(new CountersOnSource(CounterType.VERSE)),
                argThat(context -> context.sourcePermanent() == source));
    }

    @Test
    @DisplayName("Mana and life together read as one cost")
    void manaAndLifeReadAsOneCost() {
        UnlessPaysEffect effect = UnlessPaysEffect.counterUnlessPays(2, 2);

        UnlessPaysEffectHandler.Ransom ransom = handler.alternatives(gd, counterEntry(effect), effect).getFirst();

        assertThat(ransom.action()).isEqualTo("Pay {2} and 2 life");
    }

    @Test
    @DisplayName("Every player the payer subject names is asked in APNAP order, the next one even after one paid (CR 101.4)")
    void everyPayerIsAskedEvenAfterOnePaid() {
        gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 2);
        gd.playerManaPools.put(player2Id, new ManaPool());
        gd.playerManaPools.get(player2Id).add(ManaColor.COLORLESS, 2);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        UnlessPaysEffect effect = UnlessPaysEffect.unlessPays(Subjects.eachPlayer(), "{2}", new DrawCardEffect(1));
        StackEntry entry = counterEntry(effect);
        entry.setResolvingEffectIndex(0);
        when(subjectResolutionService.players(gd, entry, effect, effect.payer()))
                .thenReturn(List.of(player1Id, player2Id));
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = 0;

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        PendingMayAbility first = gd.pendingMayAbilities.removeFirst();
        assertThat(first.controllerId()).isEqualTo(player1Id);
        handler.answer(gd, new Player(player1Id, "Player1"), true, first, effect);

        assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        PendingMayAbility second = gd.pendingMayAbilities.removeFirst();
        assertThat(second.controllerId()).isEqualTo(player2Id);
        handler.answer(gd, new Player(player2Id, "Player2"), false, second, effect);

        assertThat(gd.playerManaPools.get(player2Id).getTotal()).isEqualTo(2);
        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.PAID);
        assertThat(entry.unlessAnswer(0)).isNull();
    }

    @Test
    @DisplayName("A payer with no way at all to pay is left out of the loop; the others are still asked")
    void payerWithNoWayToPayIsLeftOut() {
        gd.playerManaPools.put(player2Id, new ManaPool());
        gd.playerManaPools.get(player2Id).add(ManaColor.COLORLESS, 2);
        UnlessPaysEffect effect = UnlessPaysEffect.unlessPays(Subjects.eachPlayer(), "{2}", new DrawCardEffect(1));
        StackEntry entry = counterEntry(effect);
        entry.setResolvingEffectIndex(0);
        when(subjectResolutionService.players(gd, entry, effect, effect.payer()))
                .thenReturn(List.of(player1Id, player2Id));

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);

        assertThat(gd.pendingMayAbilities).singleElement()
                .extracting(PendingMayAbility::controllerId).isEqualTo(player2Id);
    }

    @Test
    @DisplayName("With no payer able to pay at all, nobody is asked and the effect's \"unless\" happens")
    void nobodyAbleToPayTakesTheUnpaidBranch() {
        gd.playerManaPools.put(player2Id, new ManaPool());
        UnlessPaysEffect effect = UnlessPaysEffect.unlessPays(Subjects.eachPlayer(), "{2}", new DrawCardEffect(1));
        StackEntry entry = counterEntry(effect);
        when(subjectResolutionService.players(gd, entry, effect, effect.payer()))
                .thenReturn(List.of(player1Id, player2Id));

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);
        assertThat(gd.pendingMayAbilities).isEmpty();
    }

    @Test
    @DisplayName("An all-of ransom reads as one cost, its parts joined in Oracle order")
    void allOfRansomReadsAsOneCost() {
        UnlessPaysEffect effect = UnlessPaysEffect.youMayPay(
                AllOfCost.of(new PayManaCost("{1}"), new DiscardCardTypeCost(null, null)), new DrawCardEffect(1));

        UnlessPaysEffectHandler.Ransom ransom = handler.alternatives(gd, counterEntry(effect), effect).getFirst();

        assertThat(ransom.action()).isEqualTo("Pay {1} and discard a card");
        assertThat(ransom.manaCost()).isEqualTo("{1}");
    }

    @Test
    @DisplayName("A damage ransom read from the source (\"equal to his power\") is asked with its amount as it resolves")
    void damageRansomIsReadAsItResolves() {
        UnlessPaysEffect effect = UnlessPaysEffect.unlessPays(Subjects.controllerOf(Subjects.target()),
                new DamageFromSourceCost(new com.github.laxika.magicalvibes.model.amount.SourcePower()),
                new DrawCardEffect(1));
        StackEntry entry = counterEntry(effect);
        when(amountEvaluationService.evaluate(eq(gd),
                eq(new com.github.laxika.magicalvibes.model.amount.SourcePower()), any())).thenReturn(5);

        UnlessPaysEffectHandler.Ransom ransom = handler.alternatives(gd, entry, effect).getFirst();

        assertThat(ransom.cost()).isEqualTo(DamageFromSourceCost.of(5));
        assertThat(ransom.action()).isEqualTo("Have Spiketail Hatchling deal 5 damage to you");
        assertThat(ransom.done()).isEqualTo("has Spiketail Hatchling deal 5 damage to them");
    }

    @Test
    @DisplayName("\"Each of them unless they pay\": another payer's payment doesn't make the next one's pointless")
    void perPayerBranchIsNotPaidByAnotherPayer() {
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
        UnlessPaysEffect effect = UnlessPaysEffect.eachUnless(Subjects.eachPlayer(), new PayManaCost("{1}"),
                players -> new DrawCardEffect(1, players));
        StackEntry entry = counterEntry(effect);
        entry.setResolvingEffectIndex(0);
        when(subjectResolutionService.players(gd, entry, effect, effect.payer()))
                .thenReturn(List.of(player1Id, player2Id));
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = 0;

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player1Id, "Player1"), true, gd.pendingMayAbilities.removeFirst(), effect);

        assertThat(entry.unlessAnswer(0).anyPaid()).isTrue();
        assertThat(UnlessPaysEffectHandler.anotherPlayerAlreadyPaid(gd)).isFalse();
    }

    @Test
    @DisplayName("Paid together: each answer only chooses, and after the last one the damage comes as one step (CR 101.4)")
    void paidTogetherChoosesThenPaysOnceAfterTheLastAnswer() {
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        UnlessPaysEffect effect = UnlessPaysEffect.mayPay(Subjects.eachPlayer(), DamageFromSourceCost.of(4),
                new SacrificeSelfEffect()).payingTogether();
        StackEntry entry = counterEntry(effect);
        entry.setResolvingEffectIndex(0);
        when(subjectResolutionService.players(gd, entry, effect, effect.payer()))
                .thenReturn(List.of(player1Id, player2Id));
        when(amountEvaluationService.evaluate(eq(gd), eq(new com.github.laxika.magicalvibes.model.amount.Fixed(4)),
                any())).thenReturn(4);
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = 0;

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player1Id, "Player1"), true, gd.pendingMayAbilities.removeFirst(), effect);
        assertThat(UnlessPaysEffectHandler.anotherPlayerAlreadyPaid(gd)).isTrue();
        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player2Id, "Player2"), true, gd.pendingMayAbilities.removeFirst(), effect);

        assertThat(entry.getAcceptedPlayerIds()).isEmpty();
        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.PAID);
        assertThat(handler.paymentMadeTogether(gd, entry, effect, 0)).singleElement()
                .isEqualTo(DealDamageEffect.to(Subjects.acceptedPlayers(), 4));
        assertThat(entry.getAcceptedPlayerIds()).containsExactly(player1Id, player2Id);
        assertThat(entry.unlessAnswer(0)).isNull();
    }

    @Test
    @DisplayName("Paid together: with every player declining nothing is paid and \"if no one does\" follows")
    void paidTogetherWithEveryoneDecliningPaysNothing() {
        gd.playerIdToName.put(player1Id, "Player1");
        UnlessPaysEffect effect = UnlessPaysEffect.unlessPays(Subjects.eachPlayer(), DamageFromSourceCost.of(4),
                new DrawCardEffect(1)).payingTogether();
        StackEntry entry = counterEntry(effect);
        entry.setResolvingEffectIndex(0);
        when(subjectResolutionService.players(gd, entry, effect, effect.payer())).thenReturn(List.of(player1Id));
        when(amountEvaluationService.evaluate(eq(gd), eq(new com.github.laxika.magicalvibes.model.amount.Fixed(4)),
                any())).thenReturn(4);
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = 0;

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player1Id, "Player1"), false, gd.pendingMayAbilities.removeFirst(), effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);
        assertThat(handler.paymentMadeTogether(gd, entry, effect, 0)).isEmpty();
    }

    @Test
    @DisplayName("A mana ransom can't be paid together")
    void onlyChoosableRansomsArePaidTogether() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> UnlessPaysEffect.youMayPay("{1}",
                new DrawCardEffect(1)).payingTogether()).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("Each payer's own branch: after the last answer the players who chose to pay are the accepted players (CR 101.4)")
    void eachUnlessRecordsWhoPaid() {
        gd.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 2);
        gd.playerManaPools.put(player2Id, new ManaPool());
        gd.playerManaPools.get(player2Id).add(ManaColor.COLORLESS, 2);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        UnlessPaysEffect effect = UnlessPaysEffect.eachUnless(Subjects.eachPlayer(), new PayManaCost("{2}"),
                players -> new com.github.laxika.magicalvibes.model.effect.LoseLifeEffect(1, players));
        StackEntry entry = counterEntry(effect);
        entry.setResolvingEffectIndex(0);
        when(subjectResolutionService.players(gd, entry, effect, effect.payer()))
                .thenReturn(List.of(player1Id, player2Id));
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = 0;

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player1Id, "Player1"), true, gd.pendingMayAbilities.removeFirst(), effect);
        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player2Id, "Player2"), false, gd.pendingMayAbilities.removeFirst(), effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.PAID);
        assertThat(entry.getAcceptedPlayerIds()).containsExactly(player1Id);
        assertThat(effect.ifPaid()).isEqualTo(new com.github.laxika.magicalvibes.model.effect.LoseLifeEffect(1,
                Subjects.except(Subjects.eachPlayer(), Subjects.acceptedPlayers())));
        assertThat(effect.ifNotPaid()).isEqualTo(
                new com.github.laxika.magicalvibes.model.effect.LoseLifeEffect(1, Subjects.eachPlayer()));
    }

    @Test
    @DisplayName("A plain \"unless\" keeps the accepted players an earlier \"each player may\" choice of the entry recorded")
    void plainUnlessKeepsAnEarlierChoicesAcceptedPlayers() {
        gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
        gd.playerIdToName.put(player1Id, "Player1");
        UnlessPaysEffect effect = UnlessPaysEffect.counterUnlessPays(1);
        StackEntry entry = counterEntry(effect);
        entry.setResolvingEffectIndex(0);
        entry.setAcceptedPlayerIds(List.of(player2Id));
        payerIsTheSpellsController(entry, effect);
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = 0;

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player1Id, "Player1"), true, gd.pendingMayAbilities.removeFirst(), effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.PAID);
        assertThat(entry.getAcceptedPlayerIds()).containsExactly(player2Id);
    }

    @Test
    @DisplayName("\"{G} for each wind counter\" reads as that many {G}, and as {0} with none")
    void manaPerAmountReadsAsThatManySymbols() {
        UnlessPaysEffect effect = UnlessPaysEffect.unlessYouPay(
                PayManaCost.perAmount("{G}", new CountersOnSource(CounterType.WIND)), new SacrificeSelfEffect());
        StackEntry entry = counterEntry(effect);
        when(amountEvaluationService.evaluate(eq(gd), eq(new CountersOnSource(CounterType.WIND)), any()))
                .thenReturn(3, 0);

        assertThat(handler.alternatives(gd, entry, effect).getFirst().manaCost()).isEqualTo("{G}{G}{G}");
        assertThat(handler.alternatives(gd, entry, effect).getFirst().manaCost()).isEqualTo("{0}");
    }

    @Test
    @DisplayName("The return, put-on-top, land-drop and total-power ransoms ask in their own words")
    void otherRansomsAskInTheirOwnWords() {
        StackEntry entry = counterEntry(UnlessPaysEffect.counterUnlessPays(1));
        java.util.function.Function<com.github.laxika.magicalvibes.model.effect.CostEffect, String> action =
                cost -> handler.alternatives(gd, entry, UnlessPaysEffect.unlessYouPay(cost, new SacrificeSelfEffect())).getFirst()
                        .action();

        assertThat(action.apply(com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost.youControl(
                new com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate(),
                "artifact you control"))).isEqualTo("Return an artifact you control to its owner's hand");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.PutCardFromHandOnTopOfLibraryCost()))
                .isEqualTo("Put a card from your hand on top of your library");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.LandDropCost())).isEqualTo("Pay {D}");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.SacrificeCreaturesWithTotalPowerCost(12)))
                .isEqualTo("Sacrifice creatures with total power 12 or greater");
    }

    @Test
    @DisplayName("A payer that is the effect's target declares it when no branch targets (\"unless target opponent pays\")")
    void payerTargetIsDeclaredWhenNoBranchTargets() {
        UnlessPaysEffect effect = UnlessPaysEffect.unlessPaysLife(Subjects.targetPlayer(), 3, new DrawCardEffect(1));

        assertThat(effect.targetSpec()).isEqualTo(com.github.laxika.magicalvibes.model.effect.TargetSpec.harmful(
                com.github.laxika.magicalvibes.model.effect.TargetPredicates.player()));
        assertThat(UnlessPaysEffect.unlessPaysLife(Subjects.you(), 3, new DrawCardEffect(1)).targetSpec())
                .isEqualTo(com.github.laxika.magicalvibes.model.effect.TargetSpec.NONE);
    }

    private StackEntry upkeepEntry(UnlessPaysEffect effect, Permanent source) {
        return TestStackDoor.triggered(source.getCard(), player1Id, source.getCard().getName(), List.of(effect), 0,
                source.getId());
    }

    private static Permanent permanentCosting(String name, String manaCost) {
        Card card = new Card();
        card.setName(name);
        card.setManaCost(manaCost);
        return new Permanent(card);
    }

    @Test
    @DisplayName("\"Unless you pay its mana cost\" reads the source permanent's mana cost, an {X} in it being 0")
    void itsManaCostReadsTheSourcesManaCost() {
        UnlessPaysEffect effect = UnlessPaysEffect.unlessYouPay(PayManaCost.forSourceManaCost(),
                new SacrificeSelfEffect());
        Permanent ornithopter = permanentCosting("Endless One", "{X}{G}");
        StackEntry entry = upkeepEntry(effect, ornithopter);
        when(gameQueryService.findPermanentById(gd, ornithopter.getId())).thenReturn(ornithopter);

        UnlessPaysEffectHandler.Ransom ransom = handler.alternatives(gd, entry, effect).getFirst();

        assertThat(ransom.unpayable()).isFalse();
        assertThat(ransom.manaCost()).isEqualTo("{0}{G}");
    }

    @Test
    @DisplayName("\"Its mana cost\" of a source that left reads the source as it last existed (CR 608.2h)")
    void itsManaCostReadsTheSourceAsItLastExisted() {
        UnlessPaysEffect effect = UnlessPaysEffect.unlessYouPay(PayManaCost.forSourceManaCost(),
                new SacrificeSelfEffect());
        Permanent bauble = permanentCosting("Mox Opal", "{2}");
        StackEntry entry = upkeepEntry(effect, bauble);
        entry.setSourcePermanentSnapshot(bauble);

        assertThat(handler.alternatives(gd, entry, effect).getFirst().manaCost()).isEqualTo("{2}");
    }

    @Test
    @DisplayName("A source with no mana cost, or a face-down one, has an unpayable cost: the payer isn't asked (CR 118.6)")
    void noManaCostIsUnpayableAndNotAsked() {
        UnlessPaysEffect effect = UnlessPaysEffect.unlessYouPay(PayManaCost.forSourceManaCost(),
                new SacrificeSelfEffect());
        Permanent token = permanentCosting("Construct", null);
        StackEntry entry = upkeepEntry(effect, token);
        when(gameQueryService.findPermanentById(gd, token.getId())).thenReturn(token);
        when(subjectResolutionService.players(gd, entry, effect, effect.payer())).thenReturn(List.of(player1Id));

        assertThat(handler.alternatives(gd, entry, effect).getFirst().unpayable()).isTrue();
        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);

        Permanent faceDown = permanentCosting("Krosan Cloudscraper", "{7}{G}{G}{G}");
        faceDown.setFaceDown(2, 2, java.util.Set.of(CardType.CREATURE));
        StackEntry faceDownEntry = upkeepEntry(effect, faceDown);
        when(gameQueryService.findPermanentById(gd, faceDown.getId())).thenReturn(faceDown);
        assertThat(handler.alternatives(gd, faceDownEntry, effect).getFirst().unpayable()).isTrue();
    }

    @Test
    @DisplayName("A life-only ransom, \"another\" and a counted sacrifice ask in the Oracle text's words")
    void lifeAnotherAndCountedSacrificesAskInTheirWords() {
        StackEntry entry = counterEntry(UnlessPaysEffect.counterUnlessPays(1));
        java.util.function.Function<UnlessPaysEffect, String> action = effect -> handler.alternatives(gd, entry, effect).getFirst()
                .action();
        when(amountEvaluationService.evaluate(eq(gd), eq(new com.github.laxika.magicalvibes.model.amount.Fixed(1)), any()))
                .thenReturn(1);

        assertThat(action.apply(UnlessPaysEffect.unlessYouPayLife(1, new SacrificeSelfEffect()))).isEqualTo("Pay 1 life");
        assertThat(action.apply(UnlessPaysEffect.unlessYouPay(new com.github.laxika.magicalvibes.model.effect
                .SacrificePermanentCost(new com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate(),
                "another creature"), new SacrificeSelfEffect()))).isEqualTo("Sacrifice another creature");
        assertThat(action.apply(UnlessPaysEffect.unlessYouPay(com.github.laxika.magicalvibes.model.effect
                .SacrificePermanentCost.of(2, new com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate(),
                "Swamps"), new SacrificeSelfEffect()))).isEqualTo("Sacrifice two Swamps");
    }

    @Test
    @DisplayName("The energy, mill, graveyard and counter ransoms ask in the Oracle text's words")
    void forcedCostRansomsAskInTheirWords() {
        StackEntry entry = counterEntry(UnlessPaysEffect.counterUnlessPays(1));
        java.util.function.Function<com.github.laxika.magicalvibes.model.effect.CostEffect, String> action =
                cost -> handler.alternatives(gd, entry, UnlessPaysEffect.unlessYouPay(cost, new SacrificeSelfEffect())).getFirst()
                        .action();
        when(amountEvaluationService.evaluate(eq(gd), eq(new com.github.laxika.magicalvibes.model.amount.Fixed(2)), any()))
                .thenReturn(2);

        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.PayEnergyCost(2)))
                .isEqualTo("Pay {E}{E}");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.MillControllerCost(2)))
                .isEqualTo("Mill two cards");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.ExileTopCardOfGraveyardCost(
                com.github.laxika.magicalvibes.model.CardType.CREATURE)))
                .isEqualTo("Exile the top creature card of your graveyard");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost(2)))
                .isEqualTo("Put two cards from your graveyard on the bottom of your library");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost()))
                .isEqualTo("Remove a counter from a permanent you control");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.RemoveCounterFromControlledPermanentCost(
                List.of(com.github.laxika.magicalvibes.model.CounterType.QUEST), 3, null, false)))
                .isEqualTo("Remove three quest counters from among permanents you control");
        assertThat(action.apply(com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost.youControl(2,
                new com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate(), "Forests you control")))
                .isEqualTo("Return two Forests you control to their owner's hand");
    }

    @Test
    @DisplayName("Echo's cost is asked as the cost it names, an {X} read as it resolves, and a \"rather than pay the "
            + "echo cost\" {0} is offered first, the echo cost after it")
    void echoCostIsAskedAsTheCostItNames() {
        StackEntry entry = counterEntry(UnlessPaysEffect.counterUnlessPays(1));
        java.util.function.Function<com.github.laxika.magicalvibes.model.effect.PayEchoCost, List<String>> actions =
                echo -> handler.alternatives(gd, entry, UnlessPaysEffect.unlessYouPay(echo, new SacrificeSelfEffect()))
                        .stream().map(UnlessPaysEffectHandler.Ransom::action).toList();
        com.github.laxika.magicalvibes.model.amount.DynamicAmount life =
                new com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal();
        when(amountEvaluationService.evaluate(eq(gd), eq(life), any())).thenReturn(17);

        assertThat(actions.apply(new com.github.laxika.magicalvibes.model.effect.PayEchoCost("{1}{G}")))
                .containsExactly("Pay {1}{G}");
        assertThat(actions.apply(new com.github.laxika.magicalvibes.model.effect.PayEchoCost(null, null, null, life)))
                .containsExactly("Pay {17}");
        assertThat(actions.apply(new com.github.laxika.magicalvibes.model.effect.PayEchoCost(
                new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null))))
                .containsExactly("Discard a card");
        assertThat(actions.apply(new com.github.laxika.magicalvibes.model.effect.PayEchoCost(
                com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost.of(2,
                        new com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate(), "lands"))))
                .containsExactly("Sacrifice two lands");

        when(gameQueryService.findAlternativeEchoCost(gd, player2Id)).thenReturn("{0}");
        assertThat(actions.apply(new com.github.laxika.magicalvibes.model.effect.PayEchoCost(
                new com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost(null, null))))
                .containsExactly("Pay {0}", "Discard a card");
        assertThat(actions.apply(new com.github.laxika.magicalvibes.model.effect.PayEchoCost("{0}")))
                .containsExactly("Pay {0}");
    }

    @Test
    @DisplayName("Cumulative upkeep ransoms ask in their words, each counted once for each age counter")
    void cumulativeUpkeepRansomsAskInTheirWords() {
        StackEntry entry = counterEntry(UnlessPaysEffect.counterUnlessPays(1));
        java.util.function.Function<com.github.laxika.magicalvibes.model.effect.CostEffect, String> action =
                cost -> handler.alternatives(gd, entry, UnlessPaysEffect.unlessYouPay(cost, new SacrificeSelfEffect())).getFirst()
                        .action();

        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.FlipCoinsCost(2)))
                .isEqualTo("Flip two coins");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.DrawCardsCost(1)))
                .isEqualTo("Draw a card");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.ExileTopCardOfLibraryCost(3)))
                .isEqualTo("Exile the top three cards of your library");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.OpponentGainsLifeCost(2)))
                .isEqualTo("Have an opponent gain 2 life");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.PutCounterOnOpponentCreatureCost(
                com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE, 1)))
                .isEqualTo("Put a +1/+1 counter on a creature an opponent controls");
        assertThat(action.apply(new com.github.laxika.magicalvibes.model.effect.GainControlOfPermanentsCost(2,
                new com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate())))
                .isEqualTo("Gain control of two permanents you don't control");
        assertThat(action.apply(com.github.laxika.magicalvibes.model.effect.PutCardsFromGraveyardOnBottomOfLibraryCost.fromSingleGraveyard(2, 1)))
                .isEqualTo("Put two cards from a single graveyard on the bottom of their owner's library");
        assertThat(action.apply(com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost.of(1,
                new com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate(), "land")))
                .isEqualTo("Sacrifice a land");
    }

    private Permanent permanentNamed(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        return new Permanent(card);
    }

    /** "For each creature, … unless its controller pays {1}" over {@code first} (player 1's) and {@code second}'s. */
    private UnlessPaysEffect forEachCreature(StackEntry[] entryHolder, Permanent first, Permanent second) {
        return forEachCreature(entryHolder, first, second, new PayManaCost("{1}"));
    }

    /** As {@link #forEachCreature(StackEntry[], Permanent, Permanent)}, unless they pay {@code ransom}. */
    private UnlessPaysEffect forEachCreature(StackEntry[] entryHolder, Permanent first, Permanent second,
                                             PayManaCost ransom) {
        UnlessPaysEffect effect = UnlessPaysEffect.forEach(Subjects.allCreatures(),
                Subjects.controllerOf(Subjects.allCreatures()), ransom,
                com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect::new);
        StackEntry entry = counterEntry(effect);
        entry.setResolvingEffectIndex(0);
        entryHolder[0] = entry;
        when(subjectResolutionService.players(gd, entry, effect, Subjects.eachPlayer()))
                .thenReturn(List.of(player1Id, player2Id));
        when(subjectResolutionService.permanentIds(gd, entry, effect, Subjects.allCreatures()))
                .thenReturn(List.of(second.getId(), first.getId()));
        lenient().when(subjectResolutionService.controllerOf(gd, entry, effect, first.getId())).thenReturn(player1Id);
        lenient().when(subjectResolutionService.controllerOf(gd, entry, effect, second.getId())).thenReturn(player2Id);
        lenient().when(gameQueryService.findPermanentById(gd, first.getId())).thenReturn(first);
        lenient().when(gameQueryService.findPermanentById(gd, second.getId())).thenReturn(second);
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = 0;
        return effect;
    }

    @Test
    @DisplayName("For each object: each object's controller is asked in APNAP order, then the unpaid ones are recorded")
    void forEachAsksEachObjectsPayerThenRecordsTheUnpaidObjects() {
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
        gd.playerManaPools.put(player2Id, new ManaPool());
        gd.playerManaPools.get(player2Id).add(ManaColor.GREEN, 1);
        Permanent bears = permanentNamed("Grizzly Bears");
        Permanent elves = permanentNamed("Llanowar Elves");
        StackEntry[] holder = new StackEntry[1];
        UnlessPaysEffect effect = forEachCreature(holder, bears, elves);
        StackEntry entry = holder[0];

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        PendingMayAbility first = gd.pendingMayAbilities.removeFirst();
        assertThat(first.controllerId()).isEqualTo(player1Id);
        assertThat(first.description().renderPublic()).isEqualTo("Pay {1} for Grizzly Bears?");
        handler.answer(gd, new Player(player1Id, "Player1"), true, first, effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        PendingMayAbility second = gd.pendingMayAbilities.removeFirst();
        assertThat(second.controllerId()).isEqualTo(player2Id);
        assertThat(second.targetCardId()).isEqualTo(elves.getId());
        handler.answer(gd, new Player(player2Id, "Player2"), false, second, effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);
        assertThat(entry.getResolutionResults().outcome(com.github.laxika.magicalvibes.model.StepKind.CHOOSE)
                .objectIds()).containsExactly(elves.getId());
        assertThat(entry.unlessAnswer(0)).isNull();
        assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
    }

    @Test
    @DisplayName("For each object paid together: the choices wait past the last object and are paid before the branch")
    void forEachPaidTogetherKeepsEveryObjectsChoiceForThePayment() {
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        Permanent bears = permanentNamed("Grizzly Bears");
        Permanent elves = permanentNamed("Llanowar Elves");
        StackEntry[] holder = new StackEntry[1];
        UnlessPaysEffect effect = forEachCreaturePaidTogether(holder, bears, elves);
        StackEntry entry = holder[0];

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player1Id, "Player1"), true, gd.pendingMayAbilities.removeFirst(), effect);
        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player2Id, "Player2"), false, gd.pendingMayAbilities.removeFirst(), effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);
        assertThat(entry.getResolutionResults().outcome(com.github.laxika.magicalvibes.model.StepKind.CHOOSE)
                .objectIds()).containsExactly(elves.getId());
        assertThat(entry.unlessAnswer(0).choices()).containsExactly(
                new com.github.laxika.magicalvibes.model.UnlessAnswer.Choice(player1Id, 0, List.of(), bears.getId()));
        assertThat(handler.paymentMadeTogether(gd, entry, effect, 0)).singleElement()
                .isInstanceOf(com.github.laxika.magicalvibes.model.effect.DealDamageEffect.class);
        assertThat(entry.getAcceptedPlayerIds()).containsExactly(player1Id);
        assertThat(entry.unlessAnswer(0)).isNull();
    }

    @Test
    @DisplayName("For each object paid together: with every object paid for, the payment is still waiting")
    void forEachPaidTogetherWithEveryObjectPaidForKeepsThePayment() {
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        Permanent bears = permanentNamed("Grizzly Bears");
        Permanent elves = permanentNamed("Llanowar Elves");
        StackEntry[] holder = new StackEntry[1];
        UnlessPaysEffect effect = forEachCreaturePaidTogether(holder, bears, elves);
        StackEntry entry = holder[0];

        handler.nextStep(gd, entry, effect, 0);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player1Id, "Player1"), true, gd.pendingMayAbilities.removeFirst(), effect);
        handler.nextStep(gd, entry, effect, 0);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player2Id, "Player2"), true, gd.pendingMayAbilities.removeFirst(), effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOTHING);
        assertThat(entry.unlessAnswer(0).choices()).extracting(
                com.github.laxika.magicalvibes.model.UnlessAnswer.Choice::forObjectId)
                .containsExactly(bears.getId(), elves.getId());
    }

    /** "For each creature, destroy it unless its controller has this deal 2 damage to them", paid together. */
    private UnlessPaysEffect forEachCreaturePaidTogether(StackEntry[] entryHolder, Permanent first, Permanent second) {
        UnlessPaysEffect effect = UnlessPaysEffect.forEach(Subjects.allCreatures(),
                Subjects.controllerOf(Subjects.allCreatures()),
                com.github.laxika.magicalvibes.model.effect.DamageFromSourceCost.of(2),
                com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect::new).payingTogether();
        StackEntry entry = counterEntry(effect);
        entry.setResolvingEffectIndex(0);
        entryHolder[0] = entry;
        when(subjectResolutionService.players(gd, entry, effect, Subjects.eachPlayer()))
                .thenReturn(List.of(player1Id, player2Id));
        when(subjectResolutionService.permanentIds(gd, entry, effect, Subjects.allCreatures()))
                .thenReturn(List.of(second.getId(), first.getId()));
        lenient().when(subjectResolutionService.controllerOf(gd, entry, effect, first.getId())).thenReturn(player1Id);
        lenient().when(subjectResolutionService.controllerOf(gd, entry, effect, second.getId())).thenReturn(player2Id);
        lenient().when(gameQueryService.findPermanentById(gd, first.getId())).thenReturn(first);
        lenient().when(gameQueryService.findPermanentById(gd, second.getId())).thenReturn(second);
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = 0;
        return effect;
    }

    @Test
    @DisplayName("For each object: \"that creature's mana cost\" is read from each object as it is asked about, an {X} being 0")
    void forEachReadsTheManaCostOfEachObjectAskedAbout() {
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 2);
        gd.playerManaPools.put(player2Id, new ManaPool());
        gd.playerManaPools.get(player2Id).add(ManaColor.WHITE, 1);
        Permanent bears = permanentCosting("Grizzly Bears", "{X}{1}{G}");
        Permanent knight = permanentCosting("Benalish Knight", "{W}");
        StackEntry[] holder = new StackEntry[1];
        UnlessPaysEffect effect = forEachCreature(holder, bears, knight, PayManaCost.ofObjectAskedAbout());
        StackEntry entry = holder[0];

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        PendingMayAbility first = gd.pendingMayAbilities.removeFirst();
        assertThat(first.manaCost()).isEqualTo("{0}{1}{G}");
        assertThat(first.description().renderPublic()).isEqualTo("Pay {0}{1}{G} for Grizzly Bears?");
        handler.answer(gd, new Player(player1Id, "Player1"), false, first, effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        assertThat(gd.pendingMayAbilities.removeFirst().manaCost()).isEqualTo("{W}");
    }

    @Test
    @DisplayName("Only \"for each [object] … unless\" reads the mana cost of the object asked about")
    void theObjectsManaCostNeedsAnObjectAskedAbout() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> UnlessPaysEffect.unlessYouPay(
                PayManaCost.ofObjectAskedAbout(),
                new SacrificeSelfEffect())).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("For each object: an object gone before its turn is skipped, and with every other paid for nothing happens")
    void forEachSkipsAGoneObjectAndDoesNothingWhenEveryOtherWasPaidFor() {
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
        Permanent bears = permanentNamed("Grizzly Bears");
        Permanent elves = permanentNamed("Llanowar Elves");
        StackEntry[] holder = new StackEntry[1];
        UnlessPaysEffect effect = forEachCreature(holder, bears, elves);
        StackEntry entry = holder[0];

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player1Id, "Player1"), true, gd.pendingMayAbilities.removeFirst(), effect);
        when(gameQueryService.findPermanentById(gd, elves.getId())).thenReturn(null);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOTHING);
        assertThat(entry.getResolutionResults().outcome(com.github.laxika.magicalvibes.model.StepKind.CHOOSE)
                .objectIds()).isEmpty();
    }

    @Test
    @DisplayName("For each object: one an earlier step removed is asked about as it last existed, and each player's unpaid count is recorded")
    void forEachAsksAboutAnObjectAnEarlierStepRemoved() {
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
        gd.playerManaPools.put(player2Id, new ManaPool());
        gd.playerManaPools.get(player2Id).add(ManaColor.GREEN, 1);
        Permanent bears = permanentNamed("Grizzly Bears");
        Permanent elves = permanentNamed("Llanowar Elves");
        StackEntry[] holder = new StackEntry[1];
        UnlessPaysEffect effect = forEachCreature(holder, bears, elves);
        StackEntry entry = holder[0];
        entry.recordStep(com.github.laxika.magicalvibes.model.StepKind.DESTROY,
                com.github.laxika.magicalvibes.model.StepOutcome.ofObjects(List.of(elves.getId()), List.of(player2Id)));
        when(gameQueryService.findPermanentById(gd, elves.getId())).thenReturn(null);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        handler.answer(gd, new Player(player1Id, "Player1"), false, gd.pendingMayAbilities.removeFirst(), effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        PendingMayAbility second = gd.pendingMayAbilities.removeFirst();
        assertThat(second.controllerId()).isEqualTo(player2Id);
        assertThat(second.targetCardId()).isEqualTo(elves.getId());
        handler.answer(gd, new Player(player2Id, "Player2"), false, second, effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);
        com.github.laxika.magicalvibes.model.StepOutcome chosen = entry.getResolutionResults()
                .outcome(com.github.laxika.magicalvibes.model.StepKind.CHOOSE);
        assertThat(chosen.objectIds()).containsExactly(bears.getId(), elves.getId());
        assertThat(chosen.amountByPlayer()).containsOnly(
                java.util.Map.entry(player1Id, 1), java.util.Map.entry(player2Id, 1));
    }

    @Test
    @DisplayName("For each card: each card is asked about by name, and the unpaid ones are recorded where they are")
    void forEachCardAsksAboutEachCardThenRecordsTheUnpaidCardsWhereTheyAre() {
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerManaPools.get(player1Id).add(ManaColor.GREEN, 1);
        Card lapse = new Card();
        lapse.setName("Memory Lapse");
        Card counterspell = new Card();
        counterspell.setName("Counterspell");
        UnlessPaysEffect effect = UnlessPaysEffect.forEachCard(Subjects.revealedThisWay(), Subjects.you(),
                new PayManaCost("{1}"), com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect::new);
        StackEntry entry = counterEntry(effect);
        entry.setResolvingEffectIndex(0);
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = 0;
        when(subjectResolutionService.players(gd, entry, effect, effect.payer())).thenReturn(List.of(player1Id));
        when(subjectResolutionService.locatedCards(gd, entry, effect, effect.forEachCard())).thenReturn(List.of(
                new SubjectResolutionService.LocatedCard(lapse, com.github.laxika.magicalvibes.model.Zone.HAND,
                        player1Id),
                new SubjectResolutionService.LocatedCard(counterspell,
                        com.github.laxika.magicalvibes.model.Zone.HAND, player1Id)));

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        handler.resolve(gd, entry, effect);
        PendingMayAbility first = gd.pendingMayAbilities.removeFirst();
        assertThat(first.description().renderPublic()).isEqualTo("Pay {1} for Memory Lapse?");
        assertThat(first.targetCardId()).isEqualTo(lapse.getId());
        handler.answer(gd, new Player(player1Id, "Player1"), true, first, effect);

        // The pool is empty now and nothing could make mana: the second card is decided unasked.
        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);
        var chosen = entry.getResolutionResults().outcome(com.github.laxika.magicalvibes.model.StepKind.CHOOSE);
        assertThat(chosen.objectIds()).containsExactly(counterspell.getId());
        assertThat(chosen.movedCards()).singleElement().satisfies(moved ->
                assertThat(moved.zone()).isEqualTo(com.github.laxika.magicalvibes.model.Zone.HAND));
    }

    private StackEntry payXEntry(UnlessPaysEffect effect) {
        Card dragon = new Card();
        dragon.setName("Flameblast Dragon");
        StackEntry entry = TestStackDoor.triggered(dragon, player1Id, dragon.getName(), List.of(effect));
        lenient().when(subjectResolutionService.players(gd, entry, effect, effect.payer()))
                .thenReturn(List.of(player1Id));
        entry.setProgress(UnlessAnswer.asking(0, List.of(player1Id)));
        return entry;
    }

    @Test
    @DisplayName("An X chosen while paying is paid and becomes the ability's X (CR 107.3f)")
    void chosenXIsPaidAndBecomesTheX() {
        gd.playerManaPools.get(player1Id).add(ManaColor.RED, 3);
        UnlessPaysEffect effect = UnlessPaysEffect.youMayPayX("{X}{R}", new DrawCardEffect(new XValue()));
        StackEntry entry = payXEntry(effect);
        gd.chosenXValue = 2;

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.PAID);

        assertThat(entry.getXValue()).isEqualTo(2);
        assertThat(gd.playerManaPools.get(player1Id).getTotal()).isZero();
        assertThat(gd.chosenXValue).isNull();
    }

    @Test
    @DisplayName("X = 0 is not paying: nothing is paid and the ability's X is left alone")
    void zeroIsNotPaying() {
        gd.playerManaPools.get(player1Id).add(ManaColor.RED, 3);
        UnlessPaysEffect effect = UnlessPaysEffect.youMayPayX("{X}{R}", new DrawCardEffect(new XValue()));
        StackEntry entry = payXEntry(effect);
        gd.chosenXValue = 0;

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);

        assertThat(entry.getXValue()).isZero();
        assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(3);
    }

    @Test
    @DisplayName("An X the pool can't pay now is asked again, nothing paid (CR 118.3)")
    void unpayableXIsAskedAgain() {
        gd.playerManaPools.get(player1Id).add(ManaColor.RED, 2);
        UnlessPaysEffect effect = UnlessPaysEffect.youMayPayX("{X}{R}", new DrawCardEffect(new XValue()));
        StackEntry entry = payXEntry(effect);
        gd.chosenXValue = 2;

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);

        assertThat(entry.getXValue()).isZero();
        assertThat(gd.playerManaPools.get(player1Id).getTotal()).isEqualTo(2);
        assertThat(entry.unlessAnswer(0).currentPayer()).isEqualTo(player1Id);
    }

    private final ResolutionCostPaymentService costPayment =
            org.mockito.Mockito.mock(ResolutionCostPaymentService.class);
    private final InteractionHandlerRegistry interactionHandlerRegistry =
            org.mockito.Mockito.mock(InteractionHandlerRegistry.class);

    private static final DiscardCardTypeCost DISCARD = new DiscardCardTypeCost(null, null);
    private static final PayManaCost PAY_TWO = new PayManaCost("{2}");
    private static final com.github.laxika.magicalvibes.model.effect.PayLifeCost PAY_LIFE =
            new com.github.laxika.magicalvibes.model.effect.PayLifeCost(new Fixed(3));

    /** Player 1 loses 3 life unless they discard a card, pay {2} or pay 3 life; those {@code payable} they could pay. */
    private StackEntry anyOfEntry(CostEffect... payable) {
        handler = new UnlessPaysEffectHandler(subjectResolutionService, amountEvaluationService, gameQueryService,
                gameLogService, costPayment, interactionHandlerRegistry);
        UnlessPaysEffect effect = UnlessPaysEffect.unlessPays(Subjects.triggeringPlayer(),
                com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(DISCARD, PAY_TWO, PAY_LIFE),
                new com.github.laxika.magicalvibes.model.effect.LoseLifeEffect(3, Subjects.triggeringPlayer()));
        Card scarabs = new Card();
        scarabs.setName("Torment of Scarabs");
        StackEntry entry = TestStackDoor.triggered(scarabs, player2Id, scarabs.getName(), List.of(effect));
        entry.setResolvingEffectIndex(0);
        lenient().when(subjectResolutionService.players(gd, entry, effect, Subjects.triggeringPlayer()))
                .thenReturn(List.of(player1Id));
        lenient().when(amountEvaluationService.evaluate(eq(gd), eq(new Fixed(3)), any())).thenReturn(3);
        for (CostEffect cost : payable) {
            lenient().when(costPayment.couldPossiblyPay(eq(gd), eq(player1Id),
                    argThat(asked -> asked != null && asked.getClass() == cost.getClass()), any(), any(), any())).thenReturn(true);
        }
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = 0;
        return entry;
    }

    private static UnlessPaysEffect unlessOf(StackEntry entry) {
        return (UnlessPaysEffect) entry.getEffectsToResolve().getFirst();
    }

    @Test
    @DisplayName("An any-of ransom payable in more than one way is asked once: the payable ways and what not paying brings")
    void anyOfRansomIsOneList() {
        StackEntry entry = anyOfEntry(DISCARD, PAY_LIFE);

        handler.resolve(gd, entry, unlessOf(entry));

        assertThat(gd.pendingMayAbilities).isEmpty();
        assertThat(gd.rerunCurrentEffectAfterInteraction).isTrue();
        ArgumentCaptor<PendingInteraction> asked = ArgumentCaptor.forClass(PendingInteraction.class);
        verify(interactionHandlerRegistry).begin(eq(gd), asked.capture());
        PendingInteraction.ColorChoice list = (PendingInteraction.ColorChoice) asked.getValue();
        assertThat(list.playerId()).isEqualTo(player1Id);
        assertThat(list.options()).containsExactly("Discard a card", "Pay 3 life", "Lose 3 life");
        assertThat(((ChoiceContext.RansomChoice) list.context()).asksForMana()).isFalse();
    }

    @Test
    @DisplayName("An any-of ransom payable in one way only is that way's yes/no question")
    void anyOfRansomWithOnePayableWayIsYesOrNo() {
        StackEntry entry = anyOfEntry(PAY_TWO);

        handler.resolve(gd, entry, unlessOf(entry));

        assertThat(gd.pendingMayAbilities).singleElement().satisfies(question -> {
            assertThat(question.description().renderPublic()).isEqualTo("Pay {2}?");
            assertThat(question.manaCost()).isEqualTo("{2}");
        });
        org.mockito.Mockito.verifyNoInteractions(interactionHandlerRegistry);
    }

    @Test
    @DisplayName("A chosen way the payer can't pay after all leaves the other ways to choose from (CR 118.3)")
    void unpayableChoiceLeavesTheOtherWays() {
        gd.playerIdToName.put(player1Id, "Player1");
        StackEntry entry = anyOfEntry(DISCARD, PAY_TWO, PAY_LIFE);
        when(costPayment.pay(any(), any(), any(), any())).thenReturn(ResolutionCostPaymentService.Outcome.NOT_PAID);
        handler.nextStep(gd, entry, unlessOf(entry), 0);
        entry.setProgress(entry.unlessAnswer(0).choosing(1));

        handler.answer(gd, new Player(player1Id, "Player1"), true, new PendingMayAbility(entry.getCard(), player1Id,
                List.of(unlessOf(entry)), GameText.plain("Pay {2}?"), null, "{2}"), unlessOf(entry));

        assertThat(entry.unlessAnswer(0).alternatives()).containsExactly(0, 2);
        assertThat(handler.nextStep(gd, entry, unlessOf(entry), 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
    }

    @Test
    @DisplayName("Declining the list is not paying, with no further question")
    void decliningTheListIsNotPaying() {
        gd.playerIdToName.put(player1Id, "Player1");
        StackEntry entry = anyOfEntry(DISCARD, PAY_TWO);
        handler.nextStep(gd, entry, unlessOf(entry), 0);

        handler.answer(gd, new Player(player1Id, "Player1"), false, new PendingMayAbility(entry.getCard(), player1Id,
                List.of(unlessOf(entry)), GameText.plain("Discard a card?")), unlessOf(entry));

        assertThat(handler.nextStep(gd, entry, unlessOf(entry), 0)).isEqualTo(UnlessPaysEffectHandler.Step.NOT_PAID);
    }

    @Test
    @DisplayName("Each payer of a repeated \"each of them … unless they pay\" chooses every time in a row, then only the times somebody didn't pay for have a branch (CR 101.4)")
    void repeatedEachUnlessAsksEveryTimeFirst() {
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        UnlessPaysEffect effect = repeatedTwice();
        StackEntry entry = repeatedEntry(effect);

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.ASK);
        assertThat(entry.unlessAnswer(0).remainingPayers())
                .containsExactly(player1Id, player1Id, player2Id, player2Id);
        entry.setProgress(entry.unlessAnswer(0).promising(List.of()).promising(List.of())
                .answered(false).promising(List.of()));

        assertThat(handler.nextStep(gd, entry, effect, 0)).isEqualTo(UnlessPaysEffectHandler.Step.PAID);
        assertThat(handler.branch(gd, entry, effect, 0, true)).isEqualTo(
                new RepeatEffect(new RepeatEffect.ForAccepted(List.of(player1Id)), effect.ifPaid()));
    }

    @Test
    @DisplayName("Nobody paying a repeated \"unless\" brings its branch once for each time, to every payer")
    void repeatedEachUnlessUnpaidHappensEveryTime() {
        UnlessPaysEffect effect = repeatedTwice();
        StackEntry entry = repeatedEntry(effect);

        RepeatEffect toEveryone = new RepeatEffect(new RepeatEffect.ForAccepted(List.of()), effect.ifPaid());
        assertThat(handler.branch(gd, entry, effect, 0, false))
                .isEqualTo(new SequenceEffect(List.of(toEveryone, toEveryone)));
    }

    /** "For each of two things, each player loses 4 life unless they discard a card." */
    private UnlessPaysEffect repeatedTwice() {
        return UnlessPaysEffect.eachUnless(Subjects.eachPlayer(), DISCARD,
                players -> new com.github.laxika.magicalvibes.model.effect.LoseLifeEffect(4, players))
                .payingTogether().repeated(new Fixed(2));
    }

    private StackEntry repeatedEntry(UnlessPaysEffect effect) {
        handler = new UnlessPaysEffectHandler(subjectResolutionService, amountEvaluationService, gameQueryService,
                gameLogService, costPayment, interactionHandlerRegistry);
        Card viper = new Card();
        viper.setName("Rottenmouth Viper");
        StackEntry entry = TestStackDoor.triggered(viper, player2Id, viper.getName(), List.of(effect));
        when(subjectResolutionService.players(gd, entry, effect, Subjects.eachPlayer()))
                .thenReturn(List.of(player1Id, player2Id));
        when(amountEvaluationService.evaluate(eq(gd), eq(new Fixed(2)), any())).thenReturn(2);
        lenient().when(costPayment.couldPossiblyPay(any(), any(), any(), any(), any(), any())).thenReturn(true);
        return entry;
    }

    @Test
    @DisplayName("Only \"each of them … unless they pay\", paid together, can be chosen several times first")
    void onlyEachUnlessPaidTogetherIsRepeated() {
        UnlessPaysEffect once = UnlessPaysEffect.unlessPays(Subjects.eachPlayer(), DISCARD,
                new com.github.laxika.magicalvibes.model.effect.LoseLifeEffect(4));

        assertThatThrownBy(() -> once.repeated(new Fixed(2))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> UnlessPaysEffect.unlessPays(Subjects.eachPlayer(),
                com.github.laxika.magicalvibes.model.effect.AnyOfCost.of(DISCARD, PAY_TWO),
                new com.github.laxika.magicalvibes.model.effect.LoseLifeEffect(4)).payingTogether())
                .isInstanceOf(IllegalArgumentException.class);
    }
}
