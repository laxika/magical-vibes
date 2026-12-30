package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.testutil.SpentMana;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.amount.CardsInLibrary;
import com.github.laxika.magicalvibes.model.amount.Comparison;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.amount.ManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.TotalPowerOfControlledCreatures;
import com.github.laxika.magicalvibes.model.amount.TreasureManaSpentToActivate;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/** {@link AmountComparison} as {@link ConditionEvaluationService} judges it in each kind of context. */
@ExtendWith(MockitoExtension.class)
class ConditionEvaluationServiceAmountComparisonTest {

    private static final DynamicAmount LIBRARY = new CardsInLibrary(CountScope.CONTROLLER);
    private static final DynamicAmount CHARGE = new CountersOnSource(CounterType.CHARGE);

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    private ConditionEvaluationService service;
    private AmountEvaluationService amounts;
    private UUID controllerId;
    private GameData gd;
    private Permanent source;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        service = new ConditionEvaluationService(gameQueryService, predicateEvaluationService);
        amounts = new AmountEvaluationService(predicateEvaluationService, gameQueryService);
        controllerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", controllerId, "Player1");
        gd.orderedPlayerIds.add(controllerId);
        gd.playerDecks.put(controllerId, new ArrayList<>(List.of(new Card(), new Card())));
        Card card = new Card();
        card.setName("Source");
        source = new Permanent(card);
        source.setCounterCount(CounterType.CHARGE, 3);
        lenient().when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(source);
        entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, controllerId, "Source", List.of(), 0,
                source.getId());
    }

    private boolean met(Condition condition, ConditionContext context) {
        return service.isMet(gd, condition, context);
    }

    @Test
    @DisplayName("Each comparison holds on its side of the other amount")
    void comparisons() {
        ConditionContext context = ConditionContext.forCasting(controllerId);

        assertThat(List.of(1, 2, 3)).filteredOn(n -> met(
                new AmountComparison(LIBRARY, Comparison.LESS_THAN, new Fixed(n)), context)).containsExactly(3);
        assertThat(List.of(1, 2, 3)).filteredOn(n -> met(AmountComparison.atMost(LIBRARY, n), context))
                .containsExactly(2, 3);
        assertThat(List.of(1, 2, 3)).filteredOn(n -> met(AmountComparison.exactly(LIBRARY, n), context))
                .containsExactly(2);
        assertThat(List.of(1, 2, 3)).filteredOn(n -> met(AmountComparison.atLeast(LIBRARY, n), context))
                .containsExactly(1, 2);
        assertThat(List.of(1, 2, 3)).filteredOn(n -> met(
                AmountComparison.greaterThan(LIBRARY, new Fixed(n)), context)).containsExactly(1);
    }

    @Test
    @DisplayName("A count of permanents compares alike at zero, one fewer, exactly the number and one more")
    void countsOfPermanentsAtTheirEdges() {
        PermanentPredicate filter = new PermanentTruePredicate();
        PermanentCount count = new PermanentCount(filter, CountScope.CONTROLLER);
        ConditionContext context = ConditionContext.forCasting(controllerId);
        lenient().when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class), eq(filter), any()))
                .thenReturn(true);
        List<Permanent> battlefield = new ArrayList<>();
        gd.playerBattlefields.put(controllerId, battlefield);

        for (int permanents = 0; permanents <= 3; permanents++) {
            for (int other = -1; other <= 4; other++) {
                for (Comparison comparison : Comparison.values()) {
                    assertThat(met(new AmountComparison(count, comparison, new Fixed(other)), context))
                            .as("%d %s %d", permanents, comparison, other)
                            .isEqualTo(comparison.holds(permanents, other));
                }
            }
            battlefield.add(new Permanent(new Card()));
        }
    }

    @Test
    @DisplayName("A count of permanents looks at no more of them than decide the comparison")
    void countsOfPermanentsStopOnceDecided() {
        gd.playerBattlefields.put(controllerId, new ArrayList<>(
                List.of(new Permanent(new Card()), new Permanent(new Card()), new Permanent(new Card()))));

        assertThat(List.of(looksAt(Comparison.AT_LEAST), looksAt(Comparison.LESS_THAN), looksAt(Comparison.AT_MOST),
                looksAt(Comparison.EXACTLY), looksAt(Comparison.GREATER_THAN))).containsExactly(1, 1, 2, 2, 2);
    }

    /** How many permanents a comparison with 1 asks its filter about, all of them matching. */
    private int looksAt(Comparison comparison) {
        AtomicInteger asked = new AtomicInteger();
        when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class), any(), any()))
                .thenAnswer(invocation -> asked.incrementAndGet() > 0);
        met(new AmountComparison(new PermanentCount(new PermanentTruePredicate(), CountScope.CONTROLLER), comparison,
                new Fixed(1)), ConditionContext.forCasting(controllerId));
        return asked.get();
    }

    @Test
    @DisplayName("While an ability resolves, both amounts are read for it: its X, its event value and its live source")
    void resolving() {
        entry.setXValue(2);
        entry.setEventValue(1);
        ConditionContext context = ConditionContext.forStackEntry(entry);

        assertThat(met(AmountComparison.exactly(LIBRARY, new XValue()), context)).isTrue();
        assertThat(met(AmountComparison.greaterThan(new XValue(), new EventValue()), context)).isTrue();
        assertThat(met(AmountComparison.exactly(CHARGE, 3), context)).isTrue();
    }

    @Test
    @DisplayName("While an ability resolves whose source left, the source is read as it last existed on the battlefield")
    void resolvingWithDepartedSource() {
        Permanent lastKnown = new Permanent(source);
        entry.setSourcePermanentSnapshot(lastKnown);
        lenient().when(gameQueryService.findPermanentById(gd, source.getId())).thenReturn(null);

        assertThat(met(AmountComparison.exactly(CHARGE, 3), ConditionContext.forStackEntry(entry))).isTrue();
    }

    @Test
    @DisplayName("As a trigger event is judged, the amounts read the source and the event's value")
    void triggering() {
        ConditionContext context = ConditionContext.forPermanent(source, controllerId);

        assertThat(met(AmountComparison.atLeast(CHARGE, 3), context)).isTrue();
        assertThat(met(AmountComparison.atLeast(CHARGE, 4), context)).isFalse();
        assertThat(service.isMet(gd, AmountComparison.atLeast(new EventValue(), 5), context, 5)).isTrue();
        assertThat(met(AmountComparison.atLeast(new EventValue(), 5), context.withEventValue(5))).isTrue();
        assertThat(met(AmountComparison.atLeast(new EventValue(), 5), context)).isFalse();
    }

    @Test
    @DisplayName("As an attack ability triggers its attackers are those attacking now, on the stack those it recorded")
    void declaredAttackers() {
        UUID opponentId = UUID.randomUUID();
        UUID planeswalkerId = UUID.randomUUID();
        source.setAttacking(true);
        source.setAttackTarget(opponentId);
        Permanent other = new Permanent(new Card());
        other.setAttacking(true);
        other.setAttackTarget(planeswalkerId);
        gd.playerBattlefields.put(controllerId, new ArrayList<>(List.of(source, other, new Permanent(new Card()))));
        lenient().when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class), any(), any()))
                .thenReturn(true);
        lenient().when(gameQueryService.getEffectivePower(gd, source)).thenReturn(2);
        lenient().when(gameQueryService.findPermanentById(gd, other.getId())).thenReturn(other);
        lenient().when(gameQueryService.getEffectivePower(gd, other)).thenReturn(3);
        DynamicAmount attackers = PermanentCount.declaredAttackers(new PermanentTruePredicate());
        DynamicAmount power = TotalPowerOfControlledCreatures.declaredAttackers(null);
        ConditionContext context = ConditionContext.forPermanent(source, controllerId);

        assertThat(met(AmountComparison.exactly(attackers, 2), context)).isTrue();
        assertThat(met(AmountComparison.exactly(attackers, 1), context.withAttackedTargetId(opponentId))).isTrue();
        assertThat(met(AmountComparison.exactly(power, 5), context)).isTrue();
        assertThat(met(AmountComparison.exactly(power, 3), context.withAttackedTargetId(planeswalkerId))).isTrue();
        entry.setAttackingPermanentSnapshots(List.of(other));
        assertThat(met(AmountComparison.exactly(attackers, 1), ConditionContext.forStackEntry(entry))).isTrue();
        assertThat(met(AmountComparison.exactly(power, 3), ConditionContext.forStackEntry(entry))).isTrue();
    }

    @Test
    @DisplayName("As a cast trigger is judged the mana spent is the triggering spell's, not that of the ability's source")
    void manaSpentOnTheTriggeringSpell() {
        StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, new Card(), controllerId, "Spell", List.of(), 0);
        spell.setManaSpentOnCast(SpentMana.of(ManaColor.COLORLESS, 1));
        source.setManaSpentOnCast(SpentMana.of(ManaColor.COLORLESS, 6));
        ConditionContext context = ConditionContext.forPermanent(source, controllerId);

        assertThat(met(AmountComparison.exactly(new ManaSpentToCast(), 6), context)).isTrue();
        assertThat(met(AmountComparison.exactly(new ManaSpentToCast(), 1), context.withTriggeringSpell(spell))).isTrue();
    }

    @Test
    @DisplayName("As an activation triggers an ability the Treasure mana is the activation's, with no entry on the stack yet")
    void treasureManaSpentOnTheTriggeringActivation() {
        ConditionContext context = ConditionContext.forPermanent(source, controllerId);

        assertThat(met(AmountComparison.atLeast(new TreasureManaSpentToActivate(), 1), context)).isFalse();
        assertThat(met(AmountComparison.atLeast(new TreasureManaSpentToActivate(), 1),
                context.withTreasureManaSpentToActivate(1))).isTrue();
    }

    @Test
    @DisplayName("For a static ability the amounts read its source and controller")
    void staticAbility() {
        ConditionContext context = ConditionContext.forStaticEffect(source, controllerId);

        assertThat(met(AmountComparison.atLeast(LIBRARY, 2), context)).isTrue();
        assertThat(met(AmountComparison.greaterThan(CHARGE, LIBRARY), context)).isTrue();
    }

    @Test
    @DisplayName("As a spell is cast the amounts read its caster and the announced X")
    void casting() {
        ConditionContext context = ConditionContext.forCasting(controllerId).withXValue(4);

        assertThat(met(AmountComparison.atLeast(LIBRARY, 2), context)).isTrue();
        assertThat(met(AmountComparison.exactly(new XValue(), 4), context)).isTrue();
        assertThat(met(AmountComparison.atLeast(CHARGE, 1), context)).isFalse();
    }

    @Test
    @DisplayName("A comparison inside an amount reads the entry that amount is read for")
    void insideAnAmount() {
        entry.setActivationMana(SpentMana.payment(ManaColor.RED, 2, ManaSourceTrait.TREASURE));
        DynamicAmount amount = new FixedIfCondition(
                AmountComparison.atLeast(new TreasureManaSpentToActivate(), 2), 7, 1);

        assertThat(amounts.evaluate(gd, amount, AmountContext.forStackEntry(entry, source))).isEqualTo(7);
        assertThat(amounts.evaluate(gd, amount, AmountContext.forStaticEffect(source, controllerId))).isEqualTo(1);
    }

    @Test
    @DisplayName("A comparison inside an amount reads the player that amount is read for")
    void insideAnAmountOfAnotherPlayer() {
        UUID otherId = UUID.randomUUID();
        gd.orderedPlayerIds.add(otherId);
        gd.playerDecks.put(otherId, new ArrayList<>());
        DynamicAmount amount = new FixedIfCondition(AmountComparison.atMost(LIBRARY, 0), 7, 1);
        AmountContext context = AmountContext.forStackEntry(entry, source);

        assertThat(amounts.evaluate(gd, amount, context)).isEqualTo(1);
        assertThat(amounts.evaluate(gd, amount, context.withControllerId(otherId))).isEqualTo(7);
    }
}
