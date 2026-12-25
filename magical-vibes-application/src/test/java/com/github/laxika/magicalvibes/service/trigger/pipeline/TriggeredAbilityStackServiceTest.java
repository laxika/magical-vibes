package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceKind;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetLegality;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityRequest.TriggerRecord;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.TreasureManaSpentToActivate;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import static org.mockito.ArgumentMatchers.any;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DelayedReferents;
import com.github.laxika.magicalvibes.model.condition.TriggeringPermanentMatches;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.CountersOnTriggeringPermanent;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.condition.CastForAlternateCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ControllerLosesGameEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageToBlockedAttackersOnDeathEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DistributeCountersAmongControlledCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnTargetForEachDyingSourceCounterEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PutTriggeringCardFromGraveyardIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnAllCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.ZoneChangeTrigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.effect.GraveyardTargetingSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The event binding of the "when this dies" and "when this leaves the battlefield" abilities: what each effect's
 * handler puts toward the stack for the zone change that triggered it.
 */
@ExtendWith(MockitoExtension.class)
class TriggeredAbilityStackServiceTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private com.github.laxika.magicalvibes.service.trigger.TriggerTargetCollector triggerTargetCollector;
    @Mock
    private GameLogService gameLogService;
    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private ConditionEvaluationService conditionEvaluationService;
    @Mock
    private GraveyardTargetingSupport graveyardTargetingSupport;
    @Mock
    private TargetTriggers targetTriggers;
    @Mock
    private AttackTriggers attackTriggers;

    private TriggeredAbilityStackService stackService;

    private GameData gd;

    private static final UUID PLAYER1_ID = UUID.randomUUID();
    private static final UUID PLAYER2_ID = UUID.randomUUID();

    /** The zone change a test triggers an ability for, with the trigger it meets and the permanent that moved. */
    private record Triggering(ZoneChangeTrigger trigger, Card card, Permanent permanent, UUID controllerId,
                              ZoneChangeEvent event) {
    }

    @BeforeEach
    void setUp() {
        stackService = new TriggeredAbilityStackService(conditionEvaluationService, gameQueryService,
                graveyardTargetingSupport, gameLogService, org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.ZoneChangeRequests.class), targetTriggers, org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService.class), amountEvaluationService,
                predicateEvaluationService, triggerTargetCollector);
        org.springframework.test.util.ReflectionTestUtils.setField(stackService, "attackTriggers", attackTriggers);
        gd = new GameData(UUID.randomUUID(), "test-game", PLAYER1_ID, "Player1");
        gd.orderedPlayerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.playerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.playerIdToName.put(PLAYER1_ID, "Player1");
        gd.playerIdToName.put(PLAYER2_ID, "Player2");
        gd.playerBattlefields.put(PLAYER1_ID, new ArrayList<>());
        gd.playerBattlefields.put(PLAYER2_ID, new ArrayList<>());
        gd.playerGraveyards.put(PLAYER1_ID, new ArrayList<>());
        gd.playerGraveyards.put(PLAYER2_ID, new ArrayList<>());
    }

    /** {@code permanent}, the last-known copy of {@code card}, died under {@code controllerId}'s control. */
    private Triggering dies(Card card, UUID controllerId, Permanent permanent) {
        return dies(card, controllerId, permanent, permanent.getEffectivePower());
    }

    private Triggering dies(Card card, UUID controllerId, Permanent permanent, int power) {
        permanent.setLastKnownPower(power);
        ZoneChangeEvent event = new ZoneChangeEvent(card, controllerId, Zone.BATTLEFIELD, Zone.GRAVEYARD,
                ZoneChangeCause.DESTROY, permanent, controllerId);
        return new Triggering(Triggers.dies(ObjectRelation.THIS), card, permanent, controllerId, event);
    }

    /** {@code permanent} left the battlefield for its owner's graveyard. */
    private Triggering leaves(Permanent permanent, UUID controllerId) {
        ZoneChangeEvent event = new ZoneChangeEvent(permanent.getCard(), controllerId, Zone.BATTLEFIELD,
                Zone.GRAVEYARD, ZoneChangeCause.OTHER, permanent, controllerId);
        return new Triggering(Triggers.leavesBattlefield(ObjectRelation.THIS), permanent.getCard(), permanent,
                controllerId, event);
    }

    /** Triggers the ability of {@code effect} the moving object has for its own zone change. */
    private void trigger(Triggering triggering, CardEffect effect) {
        TriggerCandidate candidate = new TriggerCandidate(triggering.card(), triggering.permanent(),
                triggering.controllerId(), Zone.BATTLEFIELD, new TriggeredAbility(triggering.trigger(), effect));
        stackService.trigger(gd, candidate, triggering.event(), triggering.trigger());
    }

    private Card createCreature(String name, int power, int toughness) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("");
        card.setPower(power);
        card.setToughness(toughness);
        return card;
    }

    private Card createEnchantment(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ENCHANTMENT);
        card.setManaCost("");
        return card;
    }

    private Card createEquipment(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setSubtypes(List.of(CardSubtype.EQUIPMENT));
        card.setManaCost("");
        return card;
    }

    @Test
    @DisplayName("An ability of a card in exile records the exile stay the card is in")
    void exileAbilityRecordsTheExileStayOfItsCard() {
        Card card = createCreature("Exiled", 1, 1);
        gd.addToExile(PLAYER1_ID, card);
        long stay = gd.exileEntryVersions.get(card.getId());

        stackService.put(gd, new TriggeredAbilityRequest(
                new TriggeredAbility(new TriggerCondition(Triggers.upkeep(ActivePlayer.YOU), AbilityZones.EXILE),
                        new GainLifeEffect(1)),
                card, null, PLAYER1_ID, "Exiled's ability", ConditionContext.forCard(card, PLAYER1_ID),
                TriggerRecord.NONE));

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getSourceExileEntryVersion()).isEqualTo(stay);
        assertThat(entry.isSourceCardExileStay(stay)).isTrue();
        assertThat(entry.isSourceCardExileStay(stay + 1)).isFalse();
    }

    @Test
    @DisplayName("Uses the dying creature's power snapshot for incubate-by-power triggers")
    void usesDyingPowerSnapshotForIncubate() {
        Card card = createCreature("Furnace Gremlin", 1, 2);
        Permanent perm = new Permanent(card);
        var effect = new CreateXTokenWithXCountersEffect(
                null, new EventValue(), CounterType.PLUS_ONE_PLUS_ONE, true);
        var ctx = dies(card, PLAYER1_ID, perm, 2);

        trigger(ctx, effect);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEventValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("Blocked-attacker damage goes on the stack unchanged, with the dying blocker as its triggering permanent")
    void blockedAttackerDamageCarriesTheDyingBlocker() {
        Card card = createCreature("Blocker", 1, 1);
        var deathDmg = new DealDamageToBlockedAttackersOnDeathEffect(2);
        Permanent perm = new Permanent(card);
        UUID attackerId = UUID.randomUUID();
        perm.addBlockingTargetId(attackerId);
        gd.currentStep = TurnStep.COMBAT_DAMAGE;
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, deathDmg);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEffectsToResolve()).containsExactly(deathDmg);
        assertThat(entry.getTargetIds()).isEmpty();
        assertThat(entry.getTriggeringPermanentSnapshot().getId()).isEqualTo(perm.getId());
    }

    @Test
    @DisplayName("A \"you may\" counter distribution goes on the stack unchanged, with the dying creature as its triggering permanent")
    void mayDistributionGoesOnTheStackWithTheDyingCreature() {
        Card card = createCreature("Hydra", 0, 0);
        var effect = new MayEffect(new DistributeCountersAmongControlledCreaturesEffect(CounterType.PLUS_ONE_PLUS_ONE,
                new CountersOnTriggeringPermanent(CounterType.PLUS_ONE_PLUS_ONE)), "Distribute the counters?");
        Permanent perm = new Permanent(card);
        perm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, effect);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEffectsToResolve()).containsExactly(effect);
        assertThat(entry.triggeringPermanentCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Modular's \"you may\" waits for its target unchanged, with the dying creature as the triggering permanent")
    void modularWaitsForItsTargetWithTheDyingCreature() {
        Card card = createCreature("Arcbound Bruiser", 0, 0);
        Permanent perm = new Permanent(card);
        perm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 3);
        var effect = new MayEffect(PutCounterOnTargetForEachDyingSourceCounterEffect.modularAbility(),
                PutCounterOnTargetForEachDyingSourceCounterEffect.MODULAR_PROMPT);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, effect);

        var pending = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(pending.triggerRecord().getEffectsToResolve()).containsExactly(effect);
        assertThat(pending.triggerRecord().getTriggeringPermanentSnapshot()
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(3);
    }

    @Test
    @DisplayName("Counters equal to its power wait for their target unchanged, with the dying creature as it last existed")
    void powerCountersCarryTheDyingCreature() {
        Card card = createCreature("Galuf's target", 3, 2);
        Permanent perm = new Permanent(card);
        var effect = new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new SourcePower(), null,
                new PermanentIsCreaturePredicate(), false, null, true);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, effect);

        var pending = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(pending.triggerRecord().getEffectsToResolve()).containsExactly(effect);
        assertThat(pending.triggerRecord().getSourcePermanentSnapshot().getLastKnownPower()).isEqualTo(3);
        assertThat(pending.triggerRecord().getTriggeringPermanentSnapshot().getId()).isEqualTo(perm.getId());
    }

    @Test
    @DisplayName("Queues may ability with mana cost")
    void queuesMayAbility() {
        Card card = createCreature("Mana Dude", 2, 2);
        var mayPay = UnlessPaysEffect.youMayPay("{2}", new DrawCardEffect(1));
        Permanent perm = new Permanent(card);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, mayPay);
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.get(0).getEffectsToResolve().get(0)).isInstanceOf(UnlessPaysEffect.class);
    }

    @Test
    @DisplayName("Adds the optional life payment to the stack")
    void addsLifePaymentToStack() {
        Card card = createCreature("Life Watcher", 2, 2);
        var mayPay = UnlessPaysEffect.youMayPayLife(2, new DrawCardEffect(1));
        Permanent perm = new Permanent(card);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, mayPay);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.get(0).getEffectsToResolve().get(0)).isEqualTo(mayPay);
    }

    @Test
    @DisplayName("Queues a triggered modal choice")
    void queuesTriggeredModalChoice() {
        Card card = createCreature("Shambling Ghast", 1, 1);
        Permanent perm = new Permanent(card);
        var choice = new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1)),
                new ChooseOneEffect.ChooseOneOption("Gain life", new GainLifeEffect(1))));
        var effect = new ChooseOneAtTriggerTimeEffect(choice);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, effect);

        var pending = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(pending.triggerRecord().getCard()).isEqualTo(card);
        assertThat(pending.triggerRecord().getControllerId()).isEqualTo(PLAYER1_ID);
        assertThat(TriggerChoices.of(pending.triggerRecord()).modal()).isEqualTo(choice);
        assertThat(pending.triggerRecord().getSourcePermanentId()).isEqualTo(perm.getId());
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Non-targeting MayEffect queues may ability")
    void nonTargetingQueuesMayAbility() {
        Card card = createCreature("Optional", 1, 1);
        var may = new MayEffect(new DrawCardEffect(1), "Draw?");
        Permanent perm = new Permanent(card);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, may);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.get(0).getEffectsToResolve().get(0)).isInstanceOf(MayEffect.class);
    }

    @Test
    @DisplayName("Targeting MayEffect waits at the door for its target (CR 603.3d)")
    void targetingGoesToPendingTargets() {
        Card card = createCreature("Targeted May", 2, 2);
        var may = new MayEffect(new LoseLifeEffect(3, Subjects.targetPlayer()), "Drain?");
        Permanent perm = new Permanent(card);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, may);

        assertThat(gd.pendingInteractions).filteredOn(PermanentChoiceContext.TriggerTargetChoice.class::isInstance).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Non-targeting effect adds to stack")
    void nonTargetingAddsToStack() {
        Card card = createCreature("Dying Dude", 2, 2);
        var effect = new DrawCardEffect(1);
        Permanent perm = new Permanent(card);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, effect);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.get(0);
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        assertThat(entry.getControllerId()).isEqualTo(PLAYER1_ID);
        assertThat(entry.getSourcePermanentId()).isEqualTo(perm.getId());
        assertThat(entry.getEffectsToResolve().get(0)).isInstanceOf(DrawCardEffect.class);
    }

    @Test
    @DisplayName("A delayed ability about a dying creature has its maker's source and ends once it triggers")
    void delayedAbilityAboutADyingCreatureEndsOnceItTriggers() {
        Card maker = createCreature("Merieke Ri Berit", 1, 1);
        UUID makerPermanentId = UUID.randomUUID();
        Card stolen = createCreature("Stolen Bear", 2, 2);
        Permanent stolenPermanent = new Permanent(stolen);
        TemporaryGlobalTriggeredAbility once = gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.about(PLAYER1_ID, maker,
                new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), new DrawCardEffect(1)),
                stolenPermanent.getId(), makerPermanentId, false));
        TemporaryGlobalTriggeredAbility thisTurn = gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.about(PLAYER1_ID, maker,
                new TriggeredAbility(Triggers.dies(ObjectRelation.THIS), new DrawCardEffect(1)),
                stolenPermanent.getId(), makerPermanentId, true));
        var ctx = dies(stolen, PLAYER2_ID, stolenPermanent);

        stackService.trigger(gd, TriggerCandidate.of(once), ctx.event(), ctx.trigger());
        stackService.trigger(gd, TriggerCandidate.of(thisTurn), ctx.event(), ctx.trigger());

        assertThat(gd.stack).hasSize(2);
        StackEntry entry = gd.stack.get(0);
        assertThat(entry.getControllerId()).isEqualTo(PLAYER1_ID);
        assertThat(entry.getSourcePermanentId()).isEqualTo(makerPermanentId);
        assertThat(entry.getTriggeringCardId()).isEqualTo(stolen.getId());
        assertThat(entry.getTriggeringPermanentControllerId()).isEqualTo(PLAYER2_ID);
        assertThat(gd.temporaryGlobalTriggeredAbilities).containsExactly(thisTurn);
    }

    @Test
    @DisplayName("A delayed ability about a dying creature judges its intervening \"if\" with that creature as its triggering permanent")
    void delayedAbilityAboutADyingCreatureJudgesItsIfOnThatCreature() {
        Card maker = createCreature("Xira, the Golden Sting", 3, 3);
        UUID makerPermanentId = UUID.randomUUID();
        Card marked = createCreature("Marked Bear", 2, 2);
        Permanent markedPermanent = new Permanent(marked);
        var condition = new TriggeringPermanentMatches(new PermanentHasCountersPredicate(CounterType.EGG));
        TemporaryGlobalTriggeredAbility delayed = gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.about(PLAYER1_ID, maker,
                new TriggeredAbility(Triggers.dies(ObjectRelation.THIS),
                        TriggerOptions.DEFAULT.withInterveningIf(condition), new DrawCardEffect(1)),
                markedPermanent.getId(), makerPermanentId, false));
        when(conditionEvaluationService.isMet(eq(gd), eq(condition),
                argThat((ConditionContext context) -> markedPermanent.getId().equals(context.triggeringPermanentId()))))
                .thenReturn(true);
        var ctx = dies(marked, PLAYER2_ID, markedPermanent);

        stackService.trigger(gd, TriggerCandidate.of(delayed), ctx.event(), ctx.trigger());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEffectsToResolve())
                .containsExactly(new ConditionalEffect(condition, new DrawCardEffect(1)));
    }

    @Test
    @DisplayName("A \"when you next ...\" delayed ability ends as it triggers; one for the turn stays")
    void nextDelayedAbilityEndsOnceItTriggers() {
        Card maker = createCreature("Teach by Example", 0, 0);
        TriggeredAbility copy = new TriggeredAbility(Triggers.youCastSpell(), new DrawCardEffect(1));
        TemporaryGlobalTriggeredAbility next = gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.nextThisTurn(PLAYER1_ID, maker, copy,
                null));
        TemporaryGlobalTriggeredAbility thisTurn = gd.addDelayedAbility(new TemporaryGlobalTriggeredAbility(PLAYER1_ID, maker, copy));

        for (TemporaryGlobalTriggeredAbility delayed : List.of(next, thisTurn)) {
            assertThat(stackService.put(gd, new TriggeredAbilityRequest(copy, maker, null, PLAYER1_ID,
                    "Teach by Example's ability", ConditionContext.forCard(maker, PLAYER1_ID),
                    EventAbilitySupport.delayedRecord(delayed, entry -> { })))).isTrue();
        }

        assertThat(gd.stack).hasSize(2).allMatch(StackEntry::isMadeByResolution);
        assertThat(gd.temporaryGlobalTriggeredAbilities).containsExactly(thisTurn);
    }

    @Test
    @DisplayName("A boon whose intervening \"if\" is false stays; one whose \"if\" holds is used up as it triggers")
    void boonIsUsedUpOnlyAsItsIfHolds() {
        Card maker = createCreature("Underbridge Warlock", 5, 4);
        var condition = new CastForAlternateCost();
        TriggeredAbility drain = new TriggeredAbility(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(condition), new GainLifeEffect(5));
        TemporaryGlobalTriggeredAbility boon = gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.boon(PLAYER1_ID, maker, drain, null));
        when(conditionEvaluationService.isMet(eq(gd), eq(condition), any(ConditionContext.class)))
                .thenReturn(false, true);
        TriggeredAbilityRequest request = new TriggeredAbilityRequest(drain, maker, null, PLAYER1_ID,
                "Underbridge Warlock's delayed ability", ConditionContext.forCard(maker, PLAYER1_ID),
                EventAbilitySupport.delayedRecord(boon, entry -> { }));

        assertThat(stackService.put(gd, request)).isFalse();
        assertThat(gd.temporaryGlobalTriggeredAbilities).containsExactly(boon);

        assertThat(stackService.put(gd, request)).isTrue();
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    @DisplayName("A one-shot delayed ability that isn't a boon ends as its event occurs even when its \"if\" is false")
    void nonBoonDelayedAbilityEndsWhetherOrNotItsIfHolds() {
        Card maker = createCreature("Delayer", 1, 1);
        var condition = new CastForAlternateCost();
        TriggeredAbility ability = new TriggeredAbility(Triggers.endStep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(condition), new GainLifeEffect(1));
        TemporaryGlobalTriggeredAbility delayed = gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.atNextStep(PLAYER1_ID, maker,
                ability, null, null, null, DelayedReferents.NONE));
        when(conditionEvaluationService.isMet(eq(gd), eq(condition), any(ConditionContext.class))).thenReturn(false);

        assertThat(stackService.put(gd, new TriggeredAbilityRequest(ability, maker, null, PLAYER1_ID,
                "Delayer's delayed ability", ConditionContext.forCard(maker, PLAYER1_ID),
                EventAbilitySupport.delayedRecord(delayed, entry -> { })))).isFalse();
        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    @DisplayName("A death entry keeps the card the source had exiled as its linked exiled card")
    void deathEntryKeepsTheLinkedExiledCard() {
        Card card = createCreature("Hoarding Dragon", 4, 4);
        Card exiled = createEquipment("Hoarded Equipment");
        gd.setImprintedCard(card, exiled);
        var effect = new MayEffect(new PutCardsIntoHandEffect(Subjects.exiledWithSource()), "Put the exiled card into its owner's hand?");

        trigger(dies(card, PLAYER1_ID, new Permanent(card)), effect);
        gd.setImprintedCard(card, createEquipment("Later Equipment"));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEffectsToResolve()).containsExactly(effect);
        assertThat(gd.stack.getFirst().getLinkedExiledCardId()).isEqualTo(exiled.getId());
    }

    @Test
    void transformedDeathGivesThePhysicalCardAsTheTriggeringCard() {
        Card front = createCreature("Front", 2, 2);
        Card back = createCreature("Back", 4, 4);
        Permanent permanent = new Permanent(front);
        permanent.setCard(back);
        permanent.setTransformed(true);
        var effect = new PutTriggeringCardFromGraveyardIntoLibraryEffect(
                PutTriggeringCardFromGraveyardIntoLibraryEffect.Destination.BOTTOM);
        var context = dies(back, PLAYER1_ID, permanent);

        trigger(context, effect);

        assertThat(gd.stack.getFirst().getEffectsToResolve()).containsExactly(effect);
        assertThat(gd.stack.getFirst().getTriggeringCardId()).isEqualTo(front.getId());
    }

    @Test
    void unchangedDeathSequencePreservesItsTargetBinding() {
        Card card = createCreature("Optional death trigger", 2, 2);
        CardEffect effect = SequenceEffect.of(
                new MayEffect(new DrawCardEffect(1), "Draw?"),
                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE));
        card.target(0, 1).addTrigger(Triggers.dies(ObjectRelation.THIS), effect);
        Permanent permanent = new Permanent(card);

        trigger(dies(card, PLAYER1_ID, permanent), effect);

        var pending = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(pending).isNotNull();
        assertThat(pending.triggerRecord().getCard().isEffectBoundToTargetGroup(pending.triggerRecord().getEffectsToResolve().getFirst(), 0)).isTrue();
    }

    @Test
    @DisplayName("Preserves alternate-cost state for a conditional death trigger")
    void preservesAlternateCostState() {
        Card card = createCreature("Blitz Creature", 2, 2);
        var effect = new ConditionalEffect(new CastForAlternateCost(), new DrawCardEffect(1));
        Permanent perm = new Permanent(card);
        perm.setAlternateCost(true);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, effect);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().isAlternateCost()).isTrue();
    }

    @Test
    @DisplayName("Targeting effect waits at the door for its target")
    void targetingWaitsForItsTarget() {
        Card card = createCreature("Targeting Dude", 3, 3);
        var effect = new PutCountersEffect(CounterType.CHARGE);
        Permanent perm = new Permanent(card);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, effect);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingInteractions).filteredOn(PermanentChoiceContext.TriggerTargetChoice.class::isInstance).hasSize(1);
    }

    @Test
    @DisplayName("Graveyard-targeting effect waits at the door for its graveyard target (Ruin Rat)")
    void graveyardTargetingWaitsForItsTarget() {
        Card card = createCreature("Ruin Rat", 1, 1);
        var effect = new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD);
        Permanent perm = new Permanent(card);
        var ctx = dies(card, PLAYER1_ID, perm);

        trigger(ctx, effect);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingInteractions).filteredOn(PermanentChoiceContext.SpellGraveyardTargetTrigger.class::isInstance).hasSize(1);
    }

    @Test
    @DisplayName("Multi-target graveyard return waits at the door for its graveyard targets")
    void multiTargetGraveyardReturnWaitsForItsTargets() {
        Card card = createCreature("Forked-Branch Garami", 4, 4);
        var effect = new ReturnTargetCardsFromGraveyardToHandEffect(null, 2);
        Permanent perm = new Permanent(card);
        var ctx = dies(card, PLAYER1_ID, perm);
        when(graveyardTargetingSupport.findTarget(List.of(effect))).thenReturn(
                new com.github.laxika.magicalvibes.service.effect.GraveyardTargetingSupport.Target(
                        null, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, "to your hand", 2));

        trigger(ctx, effect);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.pendingInteractions).filteredOn(PermanentChoiceContext.SpellGraveyardTargetTrigger.class::isInstance).hasSize(1);
    }

    @Test
    @DisplayName("Carries the Equipment's last-known attachment as the triggering permanent")
    void carriesLastKnownAttachment() {
        Card equipment = createEquipment("Oathkeeper");
        Permanent perm = new Permanent(equipment);
        UUID equippedId = UUID.randomUUID();
        perm.setAttachedTo(equippedId);
        var effect = new ExileTargetPermanentEffect(Subjects.attached());
        var ctx = dies(equipment, PLAYER1_ID, perm);

        trigger(ctx, effect);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.get(0).getEffectsToResolve()).containsExactly(effect);
        assertThat(gd.stack.get(0).getTriggeringPermanentSnapshot().getAttachedTo()).isEqualTo(equippedId);
    }

    @Test
    @DisplayName("Still triggers when the Equipment was unattached (no intervening if, CR 603.2)")
    void unattachedStillTriggers() {
        Card equipment = createEquipment("Oathkeeper");
        Permanent perm = new Permanent(equipment);
        var effect = new ExileTargetPermanentEffect(Subjects.attached());
        var ctx = dies(equipment, PLAYER1_ID, perm);

        trigger(ctx, effect);
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("\"You lose the game\" goes on the stack as written, controlled by the leaving permanent's controller")
    void controllerLosesGameGoesOnTheStackAsWritten() {
        Card card = createCreature("Pact Creature", 5, 5);
        var effect = new ControllerLosesGameEffect();
        Permanent perm = new Permanent(card);
        var ctx = leaves(perm, PLAYER1_ID);

        trigger(ctx, effect);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.get(0).getEffectsToResolve()).containsExactly(effect);
        assertThat(gd.stack.get(0).getControllerId()).isEqualTo(PLAYER1_ID);
    }

    @Test
    @DisplayName("Generic effect adds to stack")
    void genericEffectAddsToStack() {
        Card card = createCreature("Leaving Dude", 2, 2);
        var effect = new DrawCardEffect(1);
        Permanent perm = new Permanent(card);
        var ctx = leaves(perm, PLAYER1_ID);

        trigger(ctx, effect);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.get(0).getEffectsToResolve().get(0)).isInstanceOf(DrawCardEffect.class);
    }

    @Test
    @DisplayName("Leaving-source counter trigger carries the leaving permanent and queues target selection")
    void leavingSourceCounterTriggerCarriesTheLeavingPermanent() {
        Card card = createCreature("Counter Captain", 1, 1);
        Permanent perm = new Permanent(card);
        perm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        var effect = new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE,
                new CountersOnTriggeringPermanent(CounterType.PLUS_ONE_PLUS_ONE));
        var ctx = leaves(perm, PLAYER1_ID);

        trigger(ctx, effect);

        var pending = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(pending.triggerRecord().getEffectsToResolve()).containsExactly(effect);
        assertThat(pending.triggerRecord().getTriggeringPermanentSnapshot()
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("A destroy-enchanted-creature leaves trigger goes on the stack as written, the Aura as it last existed its source")
    void destroyEnchantedCreatureKeepsTheAuraAsItLastExisted() {
        Permanent aura = new Permanent(createEnchantment("Leaving Aura"));
        Permanent creature = new Permanent(createCreature("Enchanted Creature", 2, 2));
        aura.setAttachedTo(creature.getId());
        var effect = new DestroyTargetPermanentEffect(Subjects.attached(), true);
        var ctx = leaves(aura, PLAYER1_ID);

        trigger(ctx, effect);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.get(0);
        assertThat(entry.getEffectsToResolve()).containsExactly(effect);
        assertThat(entry.getSourcePermanentId()).isEqualTo(aura.getId());
        assertThat(entry.getSourcePermanentSnapshot().getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("ReturnAllCardsExiledWithSourceEffect preserves the leaving permanent ID")
    void returnAllCardsExiledWithSourcePreservesSourceId() {
        Permanent perm = new Permanent(createCreature("Leaving Angel", 6, 6));
        var effect = new ReturnAllCardsExiledWithSourceEffect();
        var ctx = leaves(perm, PLAYER1_ID);

        trigger(ctx, effect);

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.get(0);
        assertThat(entry.getSourcePermanentId()).isEqualTo(perm.getId());
        assertThat(entry.getEffectsToResolve()).containsExactly(effect);
    }

    @Test
    @DisplayName("Logs trigger message")
    void logsMessage() {
        Card card = createCreature("Logged Leaver", 2, 2);
        var effect = new DrawCardEffect(1);
        Permanent perm = new Permanent(card);
        var ctx = leaves(perm, PLAYER1_ID);

        trigger(ctx, effect);

        verify(gameLogService).append(eq(gd), argThat((GameLogEntry logEntry) -> logEntry.plainText().contains("Logged Leaver")
                && logEntry.plainText().contains("triggers")));
    }

    @Test
    @DisplayName("A \"choose one\" death ability's mode is chosen as it goes on the stack (CR 603.3c)")
    void chooseOneModeIsChosenAsItTriggers() {
        Card card = createCreature("Ao, the Dawn Sky", 5, 4);
        Permanent perm = new Permanent(card);
        var choice = new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1)),
                new ChooseOneEffect.ChooseOneOption("Gain life", new GainLifeEffect(1))));

        trigger(dies(card, PLAYER1_ID, perm), choice);

        // Each mode takes no more than one target, so the mode is announced as the ability is on the stack.
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getEffectsToResolve()).containsExactly(choice);
        assertThat(gd.stack.getFirst().getSourcePermanentId()).isEqualTo(perm.getId());
    }

    @Test
    @DisplayName("A leaves-the-battlefield entry records the permanent as it last existed whatever the effect is")
    void leavesEntryRecordsTheLeavingPermanent() {
        Card card = createCreature("Leaving Dude", 3, 3);
        Permanent perm = new Permanent(card);
        perm.setLastKnownPower(3);
        perm.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);

        trigger(leaves(perm, PLAYER1_ID), new DrawCardEffect(1));

        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.isNonTargeting()).isTrue();
        assertThat(entry.getSourcePermanentId()).isEqualTo(perm.getId());
        assertThat(entry.getEventValue()).isEqualTo(3);
        assertThat(entry.getTriggeringPermanentPowerAtTrigger()).isEqualTo(3);
        assertThat(entry.triggeringPermanentCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
        assertThat(entry.getTriggeringCardId()).isEqualTo(card.getId());
        assertThat(entry.getDyingPermanentManaValue()).isEqualTo(card.getManaValue());
    }

    /** A blocker's ability handed to the stack door, with the attacker it blocked as "that creature". */
    private TriggeredAbilityRequest blockRequest(TriggeredAbility ability, Card card, Permanent blocker,
                                                 Permanent attacker) {
        return new TriggeredAbilityRequest(ability, card, blocker, PLAYER1_ID, card.getName() + "'s block trigger",
                ConditionContext.forPermanent(blocker, PLAYER1_ID), entry -> {
                    entry.setTargetId(attacker.getId());
                    entry.setNonTargeting(true);
                    entry.setTriggeringPermanentId(attacker.getId());
                });
    }

    @Test
    @DisplayName("The door puts an ability that chooses nothing on the stack with its record, whatever its effects")
    void doorPutsAnAbilityThatChoosesNothingWithItsRecord() {
        Card card = createCreature("Blocker", 1, 1);
        Permanent blocker = new Permanent(card);
        Permanent attacker = new Permanent(createCreature("Attacker", 2, 2));
        var effect = new GainLifeEffect(1);

        boolean triggered = stackService.put(gd, blockRequest(new TriggeredAbility(Triggers.blocks(), effect),
                card, blocker, attacker));

        assertThat(triggered).isTrue();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEffectsToResolve()).containsExactly(effect);
        assertThat(entry.getTargetId()).isEqualTo(attacker.getId());
        assertThat(entry.isNonTargeting()).isTrue();
        assertThat(entry.getTriggeringPermanentId()).isEqualTo(attacker.getId());
        assertThat(entry.getSourcePermanentId()).isEqualTo(blocker.getId());
        assertThat(entry.isParkedAtStackDoor()).isFalse();
    }

    @Test
    @DisplayName("The door judges the intervening \"if\" as the ability triggers and wraps it for resolution")
    void doorJudgesAndWrapsTheInterveningIf() {
        Card card = createCreature("Blocker", 1, 1);
        Permanent blocker = new Permanent(card);
        Permanent attacker = new Permanent(createCreature("Attacker", 2, 2));
        var condition = new CastForAlternateCost();
        var ability = new TriggeredAbility(Triggers.blocks(), TriggerOptions.DEFAULT.withInterveningIf(condition),
                new GainLifeEffect(1));
        when(conditionEvaluationService.isMet(eq(gd), eq(condition), any(ConditionContext.class)))
                .thenReturn(false, true);

        assertThat(stackService.put(gd, blockRequest(ability, card, blocker, attacker))).isFalse();
        assertThat(gd.stack).isEmpty();

        assertThat(stackService.put(gd, blockRequest(ability, card, blocker, attacker))).isTrue();
        assertThat(gd.stack.getFirst().getEffectsToResolve())
                .containsExactly(new ConditionalEffect(condition, new GainLifeEffect(1)));
    }

    @Test
    @DisplayName("The door keeps an ability limited to once each turn from triggering again")
    void doorMarksTheLimit() {
        Card card = createCreature("Blocker", 1, 1);
        Permanent blocker = new Permanent(card);
        Permanent attacker = new Permanent(createCreature("Attacker", 2, 2));
        var ability = new TriggeredAbility(Triggers.blocks(),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN), new GainLifeEffect(1));

        assertThat(stackService.put(gd, blockRequest(ability, card, blocker, attacker))).isTrue();
        assertThat(stackService.put(gd, blockRequest(ability, card, blocker, attacker))).isFalse();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("\"Once each turn for each creature\" is judged and marked by the creature the event names")
    void doorMarksTheLimitForEachCreature() {
        Card card = createCreature("Blocker", 1, 1);
        Permanent blocker = new Permanent(card);
        Permanent attacker = new Permanent(createCreature("Attacker", 2, 2));
        Permanent otherAttacker = new Permanent(createCreature("Other attacker", 2, 2));
        var ability = new TriggeredAbility(Triggers.blocks(),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN_FOR_EACH_CREATURE),
                new GainLifeEffect(1));

        assertThat(stackService.put(gd, blockRequest(ability, card, blocker, attacker)
                .withLimitCreature(attacker.getId()))).isTrue();
        assertThat(stackService.put(gd, blockRequest(ability, card, blocker, attacker)
                .withLimitCreature(attacker.getId()))).isFalse();
        assertThat(stackService.put(gd, blockRequest(ability, card, blocker, otherAttacker)
                .withLimitCreature(otherAttacker.getId()))).isTrue();
        assertThat(gd.stack).hasSize(2);
    }

    @Test
    @DisplayName("Each additional time the ability triggers is another stack object")
    void doorAddsAStackObjectForEachAdditionalTrigger() {
        Card card = createCreature("Blocker", 1, 1);
        Permanent blocker = new Permanent(card);
        Permanent attacker = new Permanent(createCreature("Attacker", 2, 2));
        when(gameQueryService.countAdditionalTriggeredAbilityTriggers(gd, PLAYER1_ID, blocker, false, null))
                .thenReturn(1);

        stackService.put(gd, blockRequest(new TriggeredAbility(Triggers.blocks(), new GainLifeEffect(1)),
                card, blocker, attacker));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.get(0)).isNotSameAs(gd.stack.get(1));
    }

    @Test
    @DisplayName("An effect whose target the card doesn't declare acts on the creature the event names, without a choice")
    void undeclaredTargetIsTheObjectTheEventNames() {
        Card card = createCreature("Blocker", 1, 1);
        Permanent blocker = new Permanent(card);
        Permanent attacker = new Permanent(createCreature("Attacker", 2, 2));
        var effect = DealDamageEffect.toTargetCreature(1);

        stackService.put(gd, blockRequest(new TriggeredAbility(Triggers.blocks(), effect), card, blocker, attacker));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(attacker.getId());
        assertThat(gd.hasPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class)).isFalse();
    }

    @Test
    @DisplayName("A target the card declares is chosen as the ability goes on the stack, with the record parked")
    void declaredTargetParksTheAbilityForItsChoice() {
        Card card = createCreature("Javelineer", 2, 2);
        var effect = DealDamageEffect.toTargetCreature(1);
        card.target(1, 1).addTrigger(Triggers.blocks(), effect);
        Permanent blocker = new Permanent(card);
        Permanent attacker = new Permanent(createCreature("Attacker", 2, 2));

        stackService.put(gd, blockRequest(card.getTriggeredAbilities().getFirst(), card, blocker, attacker));

        assertThat(gd.stack).isEmpty();
        var choice = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(choice.triggerRecord().getEffectsToResolve()).containsExactly(effect);
        assertThat(choice.triggerRecord().isParkedAtStackDoor()).isTrue();
        assertThat(choice.triggerRecord().getTriggeringPermanentId()).isEqualTo(attacker.getId());
    }

    @Test
    @DisplayName("A mode chosen as the ability triggers parks it for the mode choice")
    void modalAbilityParksForItsMode() {
        Card card = createCreature("Blocker", 1, 1);
        Permanent blocker = new Permanent(card);
        Permanent attacker = new Permanent(createCreature("Attacker", 2, 2));
        var choice = new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1)),
                new ChooseOneEffect.ChooseOneOption("Gain life", new GainLifeEffect(1))));

        stackService.put(gd, blockRequest(new TriggeredAbility(Triggers.blocks(),
                new ChooseOneAtTriggerTimeEffect(choice)), card, blocker, attacker));

        assertThat(gd.stack).isEmpty();
        var modal = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(TriggerChoices.of(modal.triggerRecord()).modal()).isEqualTo(choice);
        assertThat(modal.triggerRecord().isParkedAtStackDoor()).isTrue();
    }

    @Test
    @DisplayName("The continuation puts a new stack object of the parked record and the choice on the stack")
    void finishParkedPutsTheRecordWithTheChoice() {
        Card card = createCreature("Javelineer", 2, 2);
        StackEntry record = TestStackDoor.triggered(card, PLAYER1_ID, "record",
                List.of(new GainLifeEffect(1)), null, UUID.randomUUID());
        UUID triggeringId = UUID.randomUUID();
        record.setTriggeringPermanentId(triggeringId);
        UUID targetId = UUID.randomUUID();

        assertThatThrownBy(() -> stackService.finishParked(gd, record, entry -> {
        })).isInstanceOf(IllegalStateException.class);
        record.setParkedAtStackDoor(true);
        StackEntry finished = stackService.finishParked(gd, record, entry -> entry.setTargetId(targetId));

        assertThat(finished).isNotSameAs(record);
        assertThat(gd.stack).containsExactly(finished);
        assertThat(finished.isParkedAtStackDoor()).isFalse();
        assertThat(finished.getTargetId()).isEqualTo(targetId);
        assertThat(finished.getTriggeringPermanentId()).isEqualTo(triggeringId);
        assertThat(finished.getTargetableId()).isNotEqualTo(record.getTargetableId());
    }

    @Test
    @DisplayName("A graveyard target is chosen as the ability goes on the stack, with the record parked")
    void graveyardTargetParksTheAbilityWithItsRecord() {
        Card card = createCreature("Blocked", 2, 2);
        Permanent attacker = new Permanent(card);
        Permanent blocker = new Permanent(createCreature("Blocker", 1, 1));
        var effect = ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.HAND)
                .targetGraveyard(true)
                .build();

        stackService.put(gd, blockRequest(new TriggeredAbility(Triggers.becomesBlocked(), effect), card, attacker,
                blocker));

        assertThat(gd.stack).isEmpty();
        var choice = gd.peekPendingInteraction(PermanentChoiceContext.SpellGraveyardTargetTrigger.class);
        assertThat(choice.triggerRecord().getEffectsToResolve()).containsExactly(effect);
        assertThat(choice.triggerRecord().isParkedAtStackDoor()).isTrue();
        assertThat(choice.triggerRecord().getTriggeringPermanentId()).isEqualTo(blocker.getId());
    }

    @Test
    @DisplayName("A parked ability that targets graveyard cards checks the abilities its targets trigger")
    void finishParkedWithGraveyardTargetsChecksTargetTriggers() {
        Card card = createCreature("Javelineer", 2, 2);
        StackEntry record = TestStackDoor.triggered(card, PLAYER1_ID, "record",
                List.of(new GainLifeEffect(1)), null, UUID.randomUUID());
        record.setParkedAtStackDoor(true);
        UUID graveyardCardId = UUID.randomUUID();

        StackEntry finished = stackService.finishParked(gd, record,
                entry -> entry.setTargetCardIds(List.of(graveyardCardId)));

        verify(targetTriggers).checkBecomesTargetOfAbilityTriggers(gd);
    }

    /** A combat damage record naming the damaged player PLAYER2 as "that player", as the combat collector stamps it. */
    private TriggeredAbilityRequest damageRequest(TriggeredAbility ability, Card card, Permanent creature) {
        return new TriggeredAbilityRequest(ability, card, creature, PLAYER1_ID, card.getName() + "'s ability",
                ConditionContext.forPermanent(creature, PLAYER1_ID), entry -> {
                    entry.setTargetId(PLAYER2_ID);
                    entry.setNonTargeting(true);
                    entry.setTriggeringPlayerId(PLAYER2_ID);
                    entry.setEventValue(3);
                });
    }

    @Test
    @DisplayName("A player-only effect acts on the player the event names, without a choice")
    void playerOnlyEffectIsThePlayerTheEventNames() {
        Card card = createCreature("Raider", 2, 2);
        Permanent creature = new Permanent(card);

        stackService.put(gd, damageRequest(new TriggeredAbility(Triggers.dealsCombatDamageToPlayer(),
                new DiscardEffect(1, Subjects.targetPlayer())), card, creature));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(PLAYER2_ID);
        assertThat(gd.hasPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class)).isFalse();
    }

    @Test
    @DisplayName("An \"any target\" effect chooses its target although the event names a player")
    void anyTargetEffectChoosesItsTargetBesideThePlayerTheEventNames() {
        Card card = createCreature("Raider", 2, 2);
        Permanent creature = new Permanent(card);

        stackService.put(gd, damageRequest(new TriggeredAbility(Triggers.dealsCombatDamageToPlayer(),
                DealDamageEffect.toAnyTarget(1)), card, creature));

        assertThat(gd.stack).isEmpty();
        var choice = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(TriggerTargetLegality.targetChooser(gd, choice.triggerRecord())).isEqualTo(PLAYER1_ID);
        assertThat(choice.triggerRecord().getTriggeringPlayerId()).isEqualTo(PLAYER2_ID);
        assertThat(choice.triggerRecord().getEventValue()).isEqualTo(3);
        assertThat(choice.triggerRecord().isParkedAtStackDoor()).isTrue();
    }

    @Test
    @DisplayName("The defending player chooses the target of a card whose combat ability says so")
    void defendingPlayerChoosesTheTargetWhenTheCardSaysSo() {
        Card card = createCreature("Erithizon", 4, 4);
        card.setCombatTriggerTargetChosenByDefendingPlayer(true);
        Permanent creature = new Permanent(card);
        var ability = new TriggeredAbility(Triggers.attacks(), new PutCountersEffect(
                com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE));

        stackService.put(gd, new TriggeredAbilityRequest(ability, card, creature, PLAYER1_ID, "attack",
                ConditionContext.forPermanent(creature, PLAYER1_ID), entry -> {
                    entry.setAttackedTargetId(PLAYER2_ID);
                    entry.setDefendingPlayerId(PLAYER2_ID);
                }).causedBySourceAttacking());

        var choice = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(TriggerTargetLegality.targetChooser(gd, choice.triggerRecord())).isEqualTo(PLAYER2_ID);
        assertThat(choice.triggerRecord().getAttackedTargetId()).isEqualTo(PLAYER2_ID);
    }

    @Test
    @DisplayName("Any target of an opponent's choice waits for the choice whose controller picks the opponent who chooses")
    void anyTargetOfAnOpponentsChoiceIsChosenByAnOpponent() {
        Card card = createCreature("Karplusan Minotaur", 3, 3);
        Permanent creature = new Permanent(card);
        var ability = new TriggeredAbility(Triggers.youLoseCoinFlip(),
                DealDamageEffect.toAnyTargetOfAnOpponentsChoice(1));

        boolean triggered = stackService.put(gd, new TriggeredAbilityRequest(ability, card, creature, PLAYER1_ID,
                "coin flip", ConditionContext.forPermanent(creature, PLAYER1_ID), TriggerRecord.NONE));

        assertThat(triggered).isTrue();
        assertThat(gd.stack).isEmpty();
        var choice = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(TriggerChoiceKind.of(choice.triggerRecord())).isEqualTo(TriggerChoiceKind.CHOOSER);
        assertThat(choice.triggerRecord().getSourcePermanentId()).isEqualTo(creature.getId());
        assertThat(choice.triggerRecord().isParkedAtStackDoor()).isTrue();
    }

    @Test
    @DisplayName("Targets in two groups are chosen group by group; one group of two targets in one choice")
    void groupsDecideHowTargetsAreChosen() {
        Card twoGroups = createCreature("Two groups", 2, 2);
        CardEffect destroy = DealDamageEffect.toTargetCreature(1);
        CardEffect boost = new PutCountersEffect(
                com.github.laxika.magicalvibes.model.CounterType.PLUS_ONE_PLUS_ONE);
        twoGroups.target(1, 1).bindEffect(destroy);
        twoGroups.target(1, 1).bindEffect(boost);
        stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(Triggers.attacks(), destroy, boost),
                twoGroups, new Permanent(twoGroups), PLAYER1_ID, "attack",
                ConditionContext.forCard(twoGroups, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE));

        Card oneGroup = createCreature("One group", 2, 2);
        CardEffect damage = DealDamageEffect.toTargetCreature(1);
        oneGroup.target(2, 2).bindEffect(damage);
        stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(Triggers.attacks(), damage),
                oneGroup, new Permanent(oneGroup), PLAYER1_ID, "attack",
                ConditionContext.forCard(oneGroup, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE));

        assertThat(gd.peekPendingInteraction(PermanentChoiceContext.ETBTokenMultiTargetTrigger.class).sourceCard())
                .isSameAs(twoGroups);
        assertThat(gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class).triggerRecord().getCard())
                .isSameAs(oneGroup);
    }

    @Test
    @DisplayName("An opponent's graveyard of an ability about one player is that player's")
    void opponentGraveyardOfAnAbilityAboutOnePlayerIsThatPlayers() {
        Card card = createCreature("Raider", 2, 2);
        var effect = new ExileCardsEffect(1, GraveyardExileScope.TARGET_CARDS_OPPONENT_GRAVEYARD, null,
                false, false, false, null, false, false);

        stackService.put(gd, damageRequest(new TriggeredAbility(Triggers.dealsCombatDamageToPlayer(), effect), card,
                new Permanent(card)));
        stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(Triggers.attacks(), effect), card,
                new Permanent(card), PLAYER1_ID, "attack", ConditionContext.forCard(card, PLAYER1_ID),
                entry -> entry.setDefendingPlayerId(PLAYER2_ID)));

        var choices = gd.pendingInteractions.stream()
                .filter(PermanentChoiceContext.SpellGraveyardTargetTrigger.class::isInstance)
                .map(PermanentChoiceContext.SpellGraveyardTargetTrigger.class::cast).toList();
        assertThat(choices).extracting(PermanentChoiceContext.SpellGraveyardTargetTrigger::graveyardOwnerId)
                .containsExactly(PLAYER2_ID, null);
    }

    @Test
    @DisplayName("The doublers judge an attack's ability as attack-caused, with the event they read")
    void doublersReadTheAttackAndTheEvent() {
        Card card = createCreature("Raider", 2, 2);
        Permanent creature = new Permanent(card);
        TriggerCause event = TriggerCause.Damage.toPlayer(new TriggerCause.CombatDamageToPlayer(
                card, creature.getId(), PLAYER1_ID, true));

        stackService.put(gd, damageRequest(new TriggeredAbility(Triggers.attacks(), new GainLifeEffect(1)), card,
                creature).causedByAttack().withCause(event));

        verify(gameQueryService).countAdditionalTriggeredAbilityTriggers(gd, PLAYER1_ID, creature, true, event);
    }

    @Test
    @DisplayName("The entry names the permanent that granted the ability")
    void entryNamesTheGrantingPermanent() {
        Card card = createCreature("Equipped", 2, 2);
        UUID grantingId = UUID.randomUUID();
        var ability = new TriggeredAbility(Triggers.attacks(), new GainLifeEffect(1))
                .withGrantingPermanentId(grantingId);

        stackService.put(gd, new TriggeredAbilityRequest(ability, card, new Permanent(card), PLAYER1_ID, "attack",
                ConditionContext.forCard(card, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE));

        assertThat(gd.stack.getFirst().getGrantingPermanentId()).isEqualTo(grantingId);
    }

    @Test
    @DisplayName("The entry keeps the gain its source gained the ability through")
    void entryKeepsTheGainLink() {
        Card card = createCreature("Borrower", 2, 2);
        var ability = new TriggeredAbility(Triggers.attacks(), new GainLifeEffect(1)).withGainLink("gained:lender");

        stackService.put(gd, new TriggeredAbilityRequest(ability, card, new Permanent(card), PLAYER1_ID, "attack",
                ConditionContext.forCard(card, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE));

        assertThat(gd.stack.getFirst().getGainLink()).isEqualTo("gained:lender");
    }

    @Test
    @DisplayName("An ability its attacking source's attack caused is reported as it reaches the stack")
    void abilityOfTheAttackingSourceIsReported() {
        Card card = createCreature("Attacker", 2, 2);
        Permanent attacker = new Permanent(card);
        attacker.setAttacking(true);
        when(gameQueryService.findPermanentById(gd, attacker.getId())).thenReturn(attacker);

        stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(Triggers.attacks(),
                new GainLifeEffect(1)), card, attacker, PLAYER1_ID, "attack",
                ConditionContext.forPermanent(attacker, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE)
                .causedBySourceAttacking());

        assertThat(gd.stack.getFirst().isTriggeredBySourceAttacking()).isTrue();
        verify(attackTriggers).triggerAttackingSourceAbility(gd, attacker, gd.stack.getFirst());
    }

    @Test
    @DisplayName("An effect that acts only on a spell is aimed at the spell the event was about, without targeting it")
    void spellOnlyEffectIsAimedAtTheTriggeringSpell() {
        Card card = createCreature("Warded", 2, 2);
        Permanent warded = new Permanent(card);
        StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, createCreature("Bolt", 0, 0), PLAYER2_ID,
                "Bolt", List.of());

        stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(
                Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(2)), card, warded,
                PLAYER1_ID, "ward", ConditionContext.forPermanent(warded, PLAYER1_ID), entry -> {
                    entry.setTargetId(PLAYER2_ID);
                    entry.setNonTargeting(true);
                    entry.setTriggeringSpell(spell);
                }));

        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getTargetId()).isEqualTo(spell.getTargetableId());
        assertThat(entry.getTargetZone()).isEqualTo(Zone.STACK);
        assertThat(entry.isNonTargeting()).isTrue();
    }

    @Test
    @DisplayName("A permanent the record names keeps the entry aimed at it beside an effect that acts on a spell")
    void namedPermanentIsNotReplacedByTheTriggeringSpell() {
        Card card = createCreature("Watcher", 2, 2);
        Permanent watcher = new Permanent(card);
        Permanent named = new Permanent(createCreature("Named", 1, 1));
        StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, createCreature("Bolt", 0, 0), PLAYER2_ID,
                "Bolt", List.of());

        stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(
                Triggers.becomesTargetOfOpponentSpellOrAbility(), UnlessPaysEffect.counterUnlessPays(2)), card, watcher,
                PLAYER1_ID, "watch", ConditionContext.forPermanent(watcher, PLAYER1_ID), entry -> {
                    entry.setTargetId(named.getId());
                    entry.setNonTargeting(true);
                    entry.setTriggeringSpell(spell);
                }));

        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(named.getId());
    }

    @Test
    @DisplayName("An intervening \"if\" that is a fact of the event is judged as the ability triggers, not again")
    void eventFactInterveningIfIsJudgedOnce() {
        Card card = createCreature("Negotiator", 3, 3);
        Permanent source = new Permanent(card);
        var condition = new TreasureManaSpentToActivate();
        when(conditionEvaluationService.isMet(eq(gd), eq(condition), any(ConditionContext.class))).thenReturn(true);

        stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(Triggers.opponentActivatesAbility(),
                TriggerOptions.DEFAULT.withInterveningIf(condition), new GainLifeEffect(1)), card, source,
                PLAYER1_ID, "activation", ConditionContext.forPermanent(source, PLAYER1_ID),
                TriggeredAbilityRequest.TriggerRecord.NONE));

        assertThat(gd.stack.getFirst().getEffectsToResolve()).containsExactly(new GainLifeEffect(1));
    }

    @Test
    @DisplayName("\"Choose up to X\" reads X as the ability goes on the stack; with none to choose it is removed")
    void chooseUpToXReadsXAsItGoesOnTheStack() {
        Card card = createCreature("Riku", 2, 2);
        Permanent source = new Permanent(card);
        var modes = ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1)),
                new ChooseOneEffect.ChooseOneOption("Gain life", new GainLifeEffect(1))));
        var maximum = new Fixed(1);
        var ability = new TriggeredAbility(Triggers.youCastSpell(), new ChooseOneAtTriggerTimeEffect(modes, maximum));
        when(amountEvaluationService.evaluate(eq(gd), eq(maximum), any())).thenReturn(0, 1);

        stackService.put(gd, new TriggeredAbilityRequest(ability, card, source, PLAYER1_ID, "cast",
                ConditionContext.forPermanent(source, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE));
        assertThat(gd.hasPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class)).isFalse();
        assertThat(gd.stack).isEmpty();

        stackService.put(gd, new TriggeredAbilityRequest(ability, card, source, PLAYER1_ID, "cast",
                ConditionContext.forPermanent(source, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE));
        var modeChoice = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        ChooseOneEffect offered = TriggerChoices.of(modeChoice.triggerRecord()).modal();
        assertThat(offered.choicesRequired()).isZero();
        assertThat(offered.choicesMax()).isEqualTo(1);
    }

    @Test
    @DisplayName("A \"you may pay\" beside another effect has the target of what it offers chosen as it goes on the stack")
    void youMayPayBesideAnotherEffectChoosesItsTarget() {
        Card card = createCreature("Talisman", 0, 0);
        Permanent source = new Permanent(card);
        var pay = UnlessPaysEffect.youMayPay("{1}", DealDamageEffect.toTargetCreature(1));

        stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(Triggers.youCastSpell(), pay,
                new GainLifeEffect(1)), card, source, PLAYER1_ID, "cast",
                ConditionContext.forPermanent(source, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class).triggerRecord().getEffectsToResolve())
                .containsExactly(pay, new GainLifeEffect(1));
    }

    @Test
    @DisplayName("An ability with a target filter of its own chooses its target beside the player the event names")
    void abilityTargetFilterDeclaresItsTarget() {
        Card card = createCreature("Emblem", 0, 0);
        Permanent source = new Permanent(card);
        var ability = new TriggeredAbility(Triggers.youCastSpell(),
                new DiscardEffect(1, Subjects.targetPlayer()))
                .withTargetFilter(new PlayerPredicateTargetFilter(
                        new PlayerRelationPredicate(PlayerRelation.OPPONENT), "Target must be an opponent"));

        stackService.put(gd, new TriggeredAbilityRequest(ability, card, source, PLAYER1_ID, "cast",
                ConditionContext.forPermanent(source, PLAYER1_ID), entry -> {
                    entry.setTargetId(PLAYER1_ID);
                    entry.setNonTargeting(true);
                }));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.hasPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class)).isTrue();
    }

    @Test
    @DisplayName("The doublers judge a becomes-the-target ability with its event")
    void doublersReadTheTargetEvent() {
        Card card = createCreature("Watcher", 2, 2);
        Permanent watcher = new Permanent(card);
        TriggerCause event = new TriggerCause.BecameTarget(watcher, PLAYER1_ID);

        stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(
                Triggers.becomesTargetOfSpellOrAbility(), new GainLifeEffect(1)), card, watcher, PLAYER1_ID,
                "watch", ConditionContext.forPermanent(watcher, PLAYER1_ID),
                TriggeredAbilityRequest.TriggerRecord.NONE).withCause(event));

        verify(gameQueryService).countAdditionalTriggeredAbilityTriggers(gd, PLAYER1_ID, watcher, false, event);
    }

    @Test
    @DisplayName("An inherent ability of a designation has no source, chooses nothing and is put once")
    void inherentAbilityIsSourcelessAndPutOnce() {
        stackService.putInherent(gd, PLAYER2_ID, "Combat damage causes a player to become the monarch",
                List.of(new com.github.laxika.magicalvibes.model.effect.BecomeMonarchEffect(
                        com.github.laxika.magicalvibes.model.effect.Subjects.targetPlayerDeclaredElsewhere())), entry -> {
                    entry.setTargetId(PLAYER1_ID);
                    entry.setNonTargeting(true);
                });

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isNull();
            assertThat(entry.getSourcePermanentId()).isNull();
            assertThat(entry.getControllerId()).isEqualTo(PLAYER2_ID);
            assertThat(entry.getTargetId()).isEqualTo(PLAYER1_ID);
            assertThat(entry.isNonTargeting()).isTrue();
        });
        verify(gameQueryService, never()).countAdditionalTriggeredAbilityTriggers(any(), any(), any(),
                org.mockito.ArgumentMatchers.anyBoolean(), any());
    }

    @Test
    @DisplayName("An inherent ability of a rule goes on the stack with no source, its record and no additional copies")
    void inherentAbilityHasNoSource() {
        var draw = new DrawCardEffect(1);

        stackService.putInherent(gd, PLAYER2_ID, "The monarch draws a card", List.of(draw), entry -> {
            entry.setTargetId(PLAYER2_ID);
            entry.setNonTargeting(true);
        });

        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getCard()).isNull();
        assertThat(entry.getControllerId()).isEqualTo(PLAYER2_ID);
        assertThat(entry.getEffectsToResolve()).containsExactly(draw);
        assertThat(entry.getTargetId()).isEqualTo(PLAYER2_ID);
        assertThat(entry.isNonTargeting()).isTrue();
        verifyNoInteractions(gameQueryService);
    }

    @Test
    @DisplayName("An inherent ability of a rule targets nothing")
    void inherentAbilityRefusesATarget() {
        assertThatThrownBy(() -> stackService.putInherent(gd, PLAYER1_ID, "bad",
                List.of(DealDamageEffect.toAnyTarget(1)), entry -> { }))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A triggered mana ability resolves at once, once for each time it triggers (CR 605.4, 605.4a)")
    void manaAbilityResolvesAtOnceForEachTimeItTriggers() {
        Card card = createCreature("Mana Grower", 1, 1);
        Permanent grower = new Permanent(card);
        when(gameQueryService.countAdditionalTriggeredAbilityTriggers(gd, PLAYER1_ID, grower, false, null))
                .thenReturn(1);
        List<StackEntry> resolved = new ArrayList<>();

        stackService.putManaAbility(gd, new TriggeredAbilityRequest(new TriggeredAbility(Triggers.tappedForMana(),
                new GainLifeEffect(1)), card, grower, PLAYER1_ID, "mana", ConditionContext.forPermanent(grower,
                PLAYER1_ID), entry -> entry.setTriggeringPlayerId(PLAYER2_ID)), resolved::add);

        assertThat(resolved).hasSize(2).allSatisfy(entry -> {
            assertThat(entry.getTriggeringPlayerId()).isEqualTo(PLAYER2_ID);
            assertThat(entry.getSourcePermanentId()).isEqualTo(grower.getId());
        });
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("An ability held for its produced mana waits, then chooses its target as it goes on the stack")
    void heldAbilityChoosesItsTargetOnceItsRecordIsComplete() {
        Card card = createEnchantment("Fortification");

        stackService.holdForProducedMana(gd, new TriggeredAbilityRequest(new TriggeredAbility(
                Triggers.tappedForMana(), DealDamageEffect.toTargetCreature(1)), card, null, PLAYER1_ID, "held",
                ConditionContext.forCard(card, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE));

        assertThat(gd.stack).isEmpty();
        StackEntry held = gd.pendingManaAbilityTriggers.getFirst();
        assertThat(held.isAwaitingProducedManaColor()).isTrue();

        gd.pendingManaAbilityTriggers.remove(held);
        stackService.putHeld(gd, held);

        assertThat(held.isAwaitingProducedManaColor()).isFalse();
        assertThat(gd.pendingInteractions).filteredOn(PermanentChoiceContext.TriggerTargetChoice.class::isInstance)
                .singleElement()
                .satisfies(choice -> {
                    StackEntry record = ((PermanentChoiceContext.TriggerTargetChoice) choice).triggerRecord();
                    assertThat(record.isParkedAtStackDoor()).isTrue();
                    assertThat(record.getDescription()).isEqualTo("held");
                });
    }

    @Test
    @DisplayName("An ability whose targets were announced goes on the stack with them, choosing nothing")
    void announcedTargetsAreKept() {
        Card card = createCreature("Cycler", 2, 2);
        UUID target = UUID.randomUUID();

        stackService.putWithAnnouncedTargets(gd, new TriggeredAbilityRequest(new TriggeredAbility(
                Triggers.youCycleThisCard(), DealDamageEffect.toTargetCreature(1)), card, null, PLAYER1_ID,
                "cycle", ConditionContext.forCard(card, PLAYER1_ID), entry -> {
                    entry.chooseTargetIds(List.of(target));
                    entry.setTargetId(target);
                }));

        assertThat(gd.pendingInteractions).isEmpty();
        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getTargetId()).isEqualTo(target);
            assertThat(entry.getTargetIds()).containsExactly(target);
        });
    }

    @Test
    @DisplayName("A Saga chapter's own target filter parks its entry for the chapter's target choice")
    void chapterTargetFilterParksForTheChapterChoice() {
        Card card = createCreature("Saga", 0, 0);
        Permanent saga = new Permanent(card);
        var counter = new PutCountersEffect(CounterType.SHIELD);
        var filter = com.github.laxika.magicalvibes.model.filter.TargetFilters.creatureYouControl();
        var chapter = new TriggeredAbility(List.of(new com.github.laxika.magicalvibes.model.trigger.TriggerCondition(
                Triggers.chapter(2))), TriggerOptions.DEFAULT,
                List.of(new com.github.laxika.magicalvibes.model.EffectRegistration(counter)),
                new com.github.laxika.magicalvibes.model.SagaChapterTargets(java.util.Set.of(filter), List.of(),
                        false));

        stackService.put(gd, new TriggeredAbilityRequest(chapter, card, saga, PLAYER1_ID, "chapter",
                ConditionContext.forPermanent(saga, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE));

        assertThat(gd.stack).isEmpty();
        var choice = gd.peekPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class);
        assertThat(choice.chapterName()).isEqualTo("II");
        assertThat(choice.targetFilters()).containsExactly(filter);
        assertThat(choice.triggerRecord().isParkedAtStackDoor()).isTrue();
        assertThat(choice.triggerRecord().getSourcePermanentId()).isEqualTo(saga.getId());
    }

    @Test
    @DisplayName("A Saga chapter whose target may be a player or a permanent takes the chapter's any-target filter")
    void chapterAnyTargetTakesTheOrdinaryTargetChoice() {
        Card card = createCreature("Saga", 0, 0);
        Permanent saga = new Permanent(card);
        var chapter = new TriggeredAbility(Triggers.chapter(1),
                com.github.laxika.magicalvibes.model.effect.DealDamageEffect.toAnyTarget(2));

        stackService.put(gd, new TriggeredAbilityRequest(chapter, card, saga, PLAYER1_ID, "chapter",
                ConditionContext.forPermanent(saga, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.hasPendingInteraction(PermanentChoiceContext.SagaChapterTarget.class)).isFalse();
        var choice = gd.peekPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class);
        assertThat(choice.triggerRecord().getTargetFilter())
                .isInstanceOf(com.github.laxika.magicalvibes.model.filter.AnyTargetPredicateTargetFilter.class);
    }

    /** The request for {@code source}'s own "when this enters" ability, triggered by {@code source} entering. */
    private static TriggeredAbilityRequest ownEntry(TriggeredAbility ability, Permanent source) {
        return new TriggeredAbilityRequest(ability, source.getCard(), source, PLAYER1_ID, "enters",
                ConditionContext.forPermanent(source, PLAYER1_ID), TriggeredAbilityRequest.TriggerRecord.NONE)
                .withCause(new TriggerCause.Entered(
                        source.getCard(), PLAYER1_ID, source.getId()));
    }

    @Test
    @DisplayName("Evoke's sacrifice is judged as the entering permanent's own ability triggers: none unless evoked")
    void evokeSacrificeIsJudgedAsTheOwnEntryAbilityTriggers() {
        Card card = createCreature("Evoker", 2, 2);
        var ability = new TriggeredAbility(Triggers.enters(ObjectRelation.THIS),
                new com.github.laxika.magicalvibes.model.effect.SacrificeSelfIfEvokedEffect());
        Permanent hardcast = new Permanent(card);

        assertThat(stackService.put(gd, ownEntry(ability, hardcast))).isFalse();
        assertThat(gd.stack).isEmpty();

        Permanent evoked = new Permanent(card);
        evoked.setEvoked(true);
        assertThat(stackService.put(gd, ownEntry(ability, evoked))).isTrue();
        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getEffectsToResolve())
                .containsExactly(new com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect(true)));
    }

    @Test
    @DisplayName("An effect's \"if it was kicked\" is judged as the entering permanent's own ability triggers")
    void entryFactOfAnEffectIsJudgedAsTheOwnEntryAbilityTriggers() {
        Card card = createCreature("Kicker", 2, 2);
        var kicked = new ConditionalEffect(new com.github.laxika.magicalvibes.model.condition.Kicked(),
                new GainLifeEffect(3));
        var ability = new TriggeredAbility(Triggers.enters(ObjectRelation.THIS), kicked);
        Permanent source = new Permanent(card);

        when(conditionEvaluationService.isMet(eq(gd), eq(kicked.condition()), any())).thenReturn(true);
        stackService.put(gd, ownEntry(ability, source));
        when(conditionEvaluationService.isMet(eq(gd), eq(kicked.condition()), any())).thenReturn(false);
        stackService.put(gd, ownEntry(ability, source));

        assertThat(gd.stack).extracting(entry -> entry.getEffectsToResolve().getFirst())
                .containsExactly(new GainLifeEffect(3), new DrawCardEffect(0));
    }

    @Test
    @DisplayName("Another permanent's enters ability doesn't judge its effects' facts as the entering one's")
    void othersEntersAbilityKeepsItsEffectsUnjudged() {
        Card card = createCreature("Watcher", 2, 2);
        Card entering = createCreature("Newcomer", 1, 1);
        var kicked = new ConditionalEffect(new com.github.laxika.magicalvibes.model.condition.Kicked(),
                new GainLifeEffect(3));
        Permanent watcher = new Permanent(card);
        Permanent newcomer = new Permanent(entering);

        stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(
                Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL), kicked), card, watcher,
                PLAYER1_ID, "watch", ConditionContext.forPermanent(watcher, PLAYER1_ID),
                TriggeredAbilityRequest.TriggerRecord.NONE)
                .withCause(new TriggerCause.Entered(
                        entering, PLAYER1_ID, newcomer.getId())));

        assertThat(gd.stack).singleElement().satisfies(entry ->
                assertThat(entry.getEffectsToResolve()).containsExactly(kicked));
    }

    @Test
    @DisplayName("A permanent entering doesn't trigger a permanent's ability while an opponent's Elesh Norn says so")
    void enteringPermanentTriggersNothingUnderOpposingSuppression() {
        Card card = createCreature("Watcher", 2, 2);
        Card entering = createCreature("Newcomer", 1, 1);
        Permanent watcher = new Permanent(card);
        Permanent newcomer = new Permanent(entering);
        when(gameQueryService.areOpponentPermanentETBTriggersSuppressed(gd, PLAYER1_ID)).thenReturn(true);

        boolean triggered = stackService.put(gd, new TriggeredAbilityRequest(new TriggeredAbility(
                Triggers.enters(Triggers.CREATURE, ObjectRelation.ANOTHER_YOU_CONTROL), new GainLifeEffect(1)), card,
                watcher, PLAYER1_ID, "watch", ConditionContext.forPermanent(watcher, PLAYER1_ID),
                TriggeredAbilityRequest.TriggerRecord.NONE)
                .withCause(new TriggerCause.Entered(
                        entering, PLAYER1_ID, newcomer.getId())));

        assertThat(triggered).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("\"If [condition], choose all of them instead\" makes every mode chosen when the condition is met")
    void allModesWhenTheConditionIsMet() {
        Card card = createCreature("Commander", 2, 2);
        Permanent source = new Permanent(card);
        ChooseOneEffect modes = ChooseOneEffect.allWhen(List.of(
                new ChooseOneEffect.ChooseOneOption("Gain", new GainLifeEffect(1)),
                new ChooseOneEffect.ChooseOneOption("Draw", new DrawCardEffect(1))),
                new com.github.laxika.magicalvibes.model.condition.Delirium());
        when(conditionEvaluationService.isMet(eq(gd), eq(modes.choicesMaxCondition()), any())).thenReturn(true);

        stackService.put(gd, ownEntry(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS),
                new com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect(modes)), source));

        ChooseOneEffect offered = TriggerChoices.of(gd.peekPendingInteraction(
                PermanentChoiceContext.TriggerTargetChoice.class).triggerRecord()).modal();
        assertThat(offered.choicesRequired()).isEqualTo(2);
        assertThat(offered.choicesMax()).isEqualTo(2);
    }

    @Test
    @DisplayName("Permanents and graveyard cards chosen together wait for one selection across both zones")
    void battlefieldAndGraveyardTargetsWaitForTheirSelection() {
        Card card = createCreature("Angel", 5, 6);
        Permanent source = new Permanent(card);

        stackService.put(gd, ownEntry(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS),
                new com.github.laxika.magicalvibes.model.effect.ExileTargetCreaturesUntilSourceLeavesEffect(3, true)),
                source));

        assertThat(gd.stack).isEmpty();
        var choice = gd.peekPendingInteraction(PermanentChoiceContext.SpellGraveyardTargetTrigger.class);
        assertThat(choice.deferredTargeting()).isNotNull();
        assertThat(choice.triggerRecord().isParkedAtStackDoor()).isTrue();
    }

    @Test
    @DisplayName("A target player and target cards in that player's graveyard wait for their choices, the player first")
    void targetPlayerThenItsGraveyardCardsWaitForTheirChoices() {
        Card card = createCreature("Shaman", 2, 2);
        Permanent source = new Permanent(card);

        stackService.put(gd, ownEntry(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS),
                com.github.laxika.magicalvibes.model.effect.ShuffleTargetCardsFromGraveyardIntoLibraryEffect
                        .fromTargetPlayersGraveyard(null, 0)), source));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.hasPendingInteraction(PermanentChoiceContext.TriggerTargetChoice.class)).isFalse();
        var choice = gd.peekPendingInteraction(PermanentChoiceContext.SpellGraveyardTargetTrigger.class);
        assertThat(choice.deferredTargeting()).isNotNull();
        assertThat(choice.triggerRecord().isParkedAtStackDoor()).isTrue();
    }

    @Test
    @DisplayName("Two targets, the second judged against the first, are chosen one after the other")
    void secondTargetJudgedAgainstTheFirstIsChosenAfterIt() {
        Card card = createCreature("Broker", 1, 1);
        Permanent source = new Permanent(card);

        stackService.put(gd, ownEntry(new TriggeredAbility(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                com.github.laxika.magicalvibes.model.effect.ExchangeControlOfTargetPermanentsEffect
                        .forControlledTargetsWithPowerRestriction(
                                new com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate()),
                "Exchange?")), source));

        assertThat(gd.stack).isEmpty();
        var choice = gd.peekPendingInteraction(PermanentChoiceContext.PucasMischiefOwnTarget.class);
        assertThat(choice.triggerRecord().isParkedAtStackDoor()).isTrue();
        assertThat(choice.triggerRecord().getSourcePermanentId()).isEqualTo(source.getId());
    }

    @Test
    @DisplayName("The continuation puts a chosen mode's ability on the stack with the card its modes' targets are declared on")
    void finishParkedOnTheModesCardKeepsTheRecord() {
        Card card = createCreature("Command", 2, 2);
        StackEntry record = TestStackDoor.triggered(card, PLAYER1_ID, "record", List.of(new GainLifeEffect(1)),
                null, UUID.randomUUID());
        UUID triggeringId = UUID.randomUUID();
        record.setTriggeringPermanentId(triggeringId);
        record.setParkedAtStackDoor(true);
        Card modesCard = card.createRuntimeCopy();

        record.setProgress(TriggerChoices.NONE.withChooser(PLAYER2_ID));
        record.chooseModes(modesCard, List.of(new DrawCardEffect(1)));

        StackEntry finished = stackService.finishParked(gd, record, entry -> entry.setNonTargeting(false));

        assertThat(gd.stack).containsExactly(finished);
        assertThat(finished.getCard()).isSameAs(modesCard);
        assertThat(finished.getEffectsToResolve()).containsExactly(new DrawCardEffect(1));
        assertThat(finished.progress(TriggerChoices.class)).isNull();
        assertThat(finished.getTriggeringPermanentId()).isEqualTo(triggeringId);
        assertThat(finished.isParkedAtStackDoor()).isFalse();
        assertThat(finished.isReleasedToStack()).isTrue();
    }

    @Test
    @DisplayName("Only a parked ability becomes the ability of its chosen modes")
    void onlyAParkedAbilityTakesModes() {
        Card card = createCreature("Command", 2, 2);
        StackEntry entry = TestStackDoor.triggered(card, PLAYER1_ID, "record", List.of(new GainLifeEffect(1)));

        assertThatThrownBy(() -> entry.chooseModes(card, List.of(new DrawCardEffect(1))))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("An ability that triggers while abilities are held waits in that list and goes on the stack only when put")
    void heldAbilityWaitsUntilPut() {
        Card card = createCreature("Grizzly Bears", 2, 2);
        Triggering dying = dies(card, PLAYER1_ID, new Permanent(card));

        stackService.holding(gd, gd.triggersHeldForCombatDamage, () -> trigger(dying, new DrawCardEffect(1)));

        assertThat(gd.stack).isEmpty();
        assertThat(gd.triggersHeldForCombatDamage).hasSize(1);
        StackEntry held = gd.triggersHeldForCombatDamage.getFirst();
        assertThat(held.isHeldUnchosen()).isTrue();

        stackService.putHeld(gd, held);
        trigger(dying, new DrawCardEffect(1));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getFirst()).isSameAs(held);
        assertThat(held.isHeldUnchosen()).isFalse();
    }

    @Test
    @DisplayName("An ability of another game triggers onto that game's stack while one game's abilities are held")
    void holdingLeavesOtherGamesAlone() {
        Card card = createCreature("Grizzly Bears", 2, 2);
        Triggering dying = dies(card, PLAYER1_ID, new Permanent(card));
        GameData other = new GameData(UUID.randomUUID(), "other-game", PLAYER1_ID, "Player1");

        stackService.holding(other, other.triggersHeldForCombatDamage, () -> trigger(dying, new DrawCardEffect(1)));

        assertThat(other.triggersHeldForCombatDamage).isEmpty();
        assertThat(gd.stack).hasSize(1);
    }
}
