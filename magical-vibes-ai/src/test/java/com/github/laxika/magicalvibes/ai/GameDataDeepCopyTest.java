package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.s.StealTheShow;
import com.github.laxika.magicalvibes.model.effect.DamageCantBePreventedThisTurnEffect;
import com.github.laxika.magicalvibes.model.replacement.MoveOutcome;
import com.github.laxika.magicalvibes.model.rules.AttackEvent;
import com.github.laxika.magicalvibes.model.rules.CombatHistory;
import com.github.laxika.magicalvibes.model.rules.TurnEvent;
import com.github.laxika.magicalvibes.model.trigger.StepTrigger;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.PhaseFixtures;
import com.github.laxika.magicalvibes.model.CombatDamageState;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.DamagePortion;
import com.github.laxika.magicalvibes.testutil.DamageHistoryFixtures;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.rules.DamageHistory;
import com.github.laxika.magicalvibes.model.rules.DamageRecord;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.cast.PerpetualCardCastCostSupport;
import com.github.laxika.magicalvibes.testutil.FloatingCombatRules;
import com.github.laxika.magicalvibes.model.effect.SkipKind;
import com.github.laxika.magicalvibes.testutil.DelayedPermanentMoves;
import com.github.laxika.magicalvibes.testutil.Prevention;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;

import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.AlternativeCostKind;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.GrantedAlternateCast;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Emblem;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.PendingDiscard;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.BattlefieldEntryRequest;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureCause;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.model.DepartureStage;
import com.github.laxika.magicalvibes.model.EachPlayerRummageState;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.PendingTokenEntry;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GameLogSegment;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.rules.DamageDealtEvent;
import com.github.laxika.magicalvibes.model.effect.EmpowerNextCreatureSpellThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToNextMatchingSpellEffect;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastTopInstantOrSorceryFromGraveyardUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PowerToughnessBoostEffect;
import com.github.laxika.magicalvibes.model.effect.OnlyMatchingCreaturesCanAttackThisCombatEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaExpiry;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.ManaSpendPermissions;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.ManaCopyRider;
import com.github.laxika.magicalvibes.model.ManaRider;
import com.github.laxika.magicalvibes.model.ManaUnit;
import com.github.laxika.magicalvibes.model.ManaProvenance;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.AttackTargetRestriction;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState;
import com.github.laxika.magicalvibes.model.rules.DepartedAttachments;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.LibrarySearchScope;
import com.github.laxika.magicalvibes.model.SpellExileReplacement;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.GraveyardReturnRiders;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.TriggeringSpellExile;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.StagedHandExile;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.UpcomingPhase;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.rules.LifeHistory;
import com.github.laxika.magicalvibes.model.rules.RulesEventBatch;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("scryfall")
class GameDataDeepCopyTest {

    private GameTestHarness harness;
    private Player player1;
    private Player player2;
    private GameData gd;

    @BeforeEach
    void setUp() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
    }

    @Test
    @DisplayName("Deep copy keeps an open library exile batch, which it closes on its own")
    void deepCopyKeepsLibraryExileBatchIndependently() {
        gd.openExileBatch();

        GameData copy = gd.simulationCopy();
        assertThat(copy.exileBatchOpen).isTrue();
        copy.closeExileBatch();

        assertThat(copy.exileBatchOpen).isFalse();
        assertThat(gd.exileBatchOpen).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps the exile returns waiting for an open simultaneous departure, independently")
    void deepCopyKeepsHeldExileReturns() {
        UUID departed = UUID.randomUUID();
        gd.exileReturnHoldDepth = 1;
        gd.departedExileReturnSourceIds.add(departed);

        GameData copy = gd.simulationCopy();
        copy.departedExileReturnSourceIds.clear();

        assertThat(copy.exileReturnHoldDepth).isEqualTo(1);
        assertThat(gd.departedExileReturnSourceIds).containsExactly(departed);
        assertThat(gd.simulationCopy().departedExileReturnSourceIds).containsExactly(departed);
    }

    @Test
    @DisplayName("Deep copy keeps a card choice step's answers and what a parked resolution chose")
    void deepCopyKeepsCardChoiceAndResolutionChoices() {
        UUID picked = UUID.randomUUID();
        gd.graveyardTargetOperation.chooseCardResume = true;
        gd.graveyardTargetOperation.chooseCardAnswer = List.of(picked);
        gd.graveyardTargetOperation.chooseCardPicked = List.of(picked);
        gd.graveyardTargetOperation.chooseCardIndex = 2;
        StackEntry parked = new StackEntry(
                StackEntryType.SORCERY_SPELL, new GrizzlyBears(), player1.getId(), "Parked spell", List.of());
        parked.setChosenParity(com.github.laxika.magicalvibes.model.ManaValueParity.ODD);
        parked.setChosenCardName("Grizzly Bears");
        parked.setChosenCardType(com.github.laxika.magicalvibes.model.CardType.ARTIFACT);
        gd.pendingEffectResolutionEntry = parked;

        GameData copy = gd.simulationCopy();

        assertThat(copy.graveyardTargetOperation.chooseCardResume).isTrue();
        assertThat(copy.graveyardTargetOperation.chooseCardAnswer).containsExactly(picked);
        assertThat(copy.graveyardTargetOperation.chooseCardPicked).containsExactly(picked);
        assertThat(copy.graveyardTargetOperation.chooseCardIndex).isEqualTo(2);
        assertThat(copy.pendingEffectResolutionEntry.getChosenParity())
                .isEqualTo(com.github.laxika.magicalvibes.model.ManaValueParity.ODD);
        assertThat(copy.pendingEffectResolutionEntry.getChosenCardName()).isEqualTo("Grizzly Bears");
        assertThat(copy.pendingEffectResolutionEntry.getChosenCardType())
                .isEqualTo(com.github.laxika.magicalvibes.model.CardType.ARTIFACT);
    }

    @Test
    @DisplayName("Deep copy keeps a parked resolution's run for each player, which then ends independently")
    void deepCopyKeepsARunForEachPlayer() {
        UUID chosenBefore = UUID.randomUUID();
        UUID chosenInRun = UUID.randomUUID();
        StackEntry parked = new StackEntry(
                StackEntryType.SORCERY_SPELL, new GrizzlyBears(), player1.getId(), "Parked spell", List.of());
        parked.recordStep(com.github.laxika.magicalvibes.model.StepKind.CHOOSE,
                com.github.laxika.magicalvibes.model.StepOutcome.ofObjects(List.of(chosenBefore), List.of()));
        parked.beginPlayerRuns();
        parked.beginPlayerRun(player2.getId());
        parked.recordStep(com.github.laxika.magicalvibes.model.StepKind.CHOOSE,
                com.github.laxika.magicalvibes.model.StepOutcome.ofObjects(List.of(chosenInRun), List.of()));
        gd.pendingEffectResolutionEntry = parked;

        GameData copy = gd.simulationCopy();
        copy.pendingEffectResolutionEntry.endPlayerRuns();

        assertThat(copy.pendingEffectResolutionEntry.getTriggeringPlayerId()).isNull();
        assertThat(copy.pendingEffectResolutionEntry.getResolutionResults()
                .outcome(com.github.laxika.magicalvibes.model.StepKind.CHOOSE).objectIds())
                .containsExactly(chosenInRun);
        assertThat(parked.getTriggeringPlayerId()).isEqualTo(player2.getId());
        parked.endPlayerRuns();
        assertThat(parked.getResolutionResults().outcome(com.github.laxika.magicalvibes.model.StepKind.CHOOSE)
                .objectIds()).containsExactly(chosenInRun);
    }

    @Test
    @DisplayName("Deep copy keeps a token-copy creation waiting for a replacement answer and those deferred behind it")
    void deepCopyKeepsParkedAndDeferredTokenCopyCreations() {
        var creation = com.github.laxika.magicalvibes.model.replacement.TokenCreationEvent.copies(player1.getId(), 1,
                new GrizzlyBears(), null, true, null, null);
        var parked = new com.github.laxika.magicalvibes.model.ParkedTokenCopyCreation(
                new com.github.laxika.magicalvibes.model.PendingTokenCreationReplacement(
                        UUID.randomUUID(), 1, 0, 0, true, player1.getId()),
                null, creation);
        gd.parkedTokenCopyCreation = parked;
        gd.deferredTokenCopyCreations.add(creation);

        GameData copy = gd.simulationCopy();
        copy.deferredTokenCopyCreations.clear();

        assertThat(copy.parkedTokenCopyCreation).isEqualTo(parked);
        assertThat(gd.deferredTokenCopyCreations).containsExactly(creation);
        assertThat(gd.simulationCopy().deferredTokenCopyCreations).containsExactly(creation);
    }

    @Test
    @DisplayName("Deep copy keeps the activations counted for cards in zones other than the battlefield, independently")
    void deepCopyKeepsZoneObjectAbilityUses() {
        var key = new com.github.laxika.magicalvibes.model.ActivationUseKey(
                UUID.randomUUID(), com.github.laxika.magicalvibes.model.Zone.GRAVEYARD, 3L);
        gd.turnRecords.zoneObjectAbilityUses.put(key, new java.util.concurrent.ConcurrentHashMap<>(Map.of(1, 1)));
        gd.zoneObjectAbilityUsesThisGame.put(key, new java.util.concurrent.ConcurrentHashMap<>(Map.of(0, 2)));

        GameData copy = gd.simulationCopy();
        copy.turnRecords.zoneObjectAbilityUses.get(key).merge(1, 1, Integer::sum);
        copy.zoneObjectAbilityUsesThisGame.get(key).merge(0, 1, Integer::sum);

        assertThat(copy.turnRecords.zoneObjectAbilityUses.get(key)).containsEntry(1, 2);
        assertThat(copy.zoneObjectAbilityUsesThisGame.get(key)).containsEntry(0, 3);
        assertThat(gd.turnRecords.zoneObjectAbilityUses.get(key)).containsEntry(1, 1);
        assertThat(gd.zoneObjectAbilityUsesThisGame.get(key)).containsEntry(0, 2);
    }

    @Test
    @DisplayName("Deep copy keeps the activation stopped for a cost choice, and clearing it in the copy keeps the original's")
    void deepCopyKeepsPendingActivation() {
        var request = com.github.laxika.magicalvibes.model.ActivationRequest.from(
                new com.github.laxika.magicalvibes.model.ActivationSource.InGraveyard(player1.getId(), UUID.randomUUID()))
                .pay(com.github.laxika.magicalvibes.model.CostPayment.handCard(
                        com.github.laxika.magicalvibes.model.CostKey.ability(0), 0))
                .build();
        var pending = new com.github.laxika.magicalvibes.model.PendingActivation(player1.getId(), request,
                com.github.laxika.magicalvibes.model.CostKey.ability(0));
        gd.pendingActivation = pending;

        GameData copy = gd.simulationCopy();
        copy.pendingActivation = null;

        assertThat(gd.simulationCopy().pendingActivation).isEqualTo(pending);
        assertThat(gd.pendingActivation).isEqualTo(pending);
    }

    @Test
    @DisplayName("Deep copy keeps the cards waiting to be arranged in a graveyard, independently")
    void deepCopyKeepsSimultaneousGraveyardArrivals() {
        var arrival = new com.github.laxika.magicalvibes.model.SimultaneousGraveyardArrival(
                player1.getId(), List.of(UUID.randomUUID(), UUID.randomUUID()));
        gd.simultaneousGraveyardArrivals.add(arrival);

        GameData copy = gd.simulationCopy();
        copy.simultaneousGraveyardArrivals.clear();

        assertThat(gd.simultaneousGraveyardArrivals).containsExactly(arrival);
        assertThat(gd.simulationCopy().simultaneousGraveyardArrivals).containsExactly(arrival);
    }

    @Test
    @DisplayName("Deep copy keeps the graveyard permissions sharing an exile play quota, independently")
    void deepCopyKeepsSharedGraveyardPermissionsIndependent() {
        UUID groupId = UUID.randomUUID();
        GameData.GraveyardCastFilterPermission permission = new GameData.GraveyardCastFilterPermission(
                UUID.randomUUID(), null);
        gd.shareExilePlayPermissionGroup(groupId, permission);

        GameData copy = gd.simulationCopy();
        assertThat(copy.exileGroupSharedGraveyardPermissions).containsEntry(groupId, permission);
        copy.exileGroupSharedGraveyardPermissions.remove(groupId);

        assertThat(gd.exileGroupSharedGraveyardPermissions).containsEntry(groupId, permission);
    }

    @Test
    @DisplayName("Deep copy keeps the cost a resolution cast announced it pays, independently")
    void deepCopyKeepsResolutionCastAlternativeCostIdsIndependent() {
        UUID cardId = UUID.randomUUID();
        gd.resolutionCastAlternativeCostIds.put(cardId, "permanent-" + cardId);

        GameData copy = gd.simulationCopy();
        assertThat(copy.resolutionCastAlternativeCostIds).containsEntry(cardId, "permanent-" + cardId);
        copy.resolutionCastAlternativeCostIds.remove(cardId);

        assertThat(gd.resolutionCastAlternativeCostIds).containsKey(cardId);
    }

    @Test
    @DisplayName("Deep copy keeps the cards discarded unrevealed and records more of them independently")
    void deepCopyKeepsCardsDiscardedUnrevealed() {
        UUID cardId = UUID.randomUUID();
        gd.cardsDiscardedUnrevealed.add(cardId);

        GameData copy = gd.simulationCopy();
        copy.cardsDiscardedUnrevealed.add(UUID.randomUUID());

        assertThat(copy.cardsDiscardedUnrevealed).contains(cardId).hasSize(2);
        assertThat(gd.cardsDiscardedUnrevealed).containsExactly(cardId);
    }

    @Test
    @DisplayName("Deep copy keeps the damage shields in force and reduces them independently")
    void deepCopyKeepsShieldsInForce() {
        UUID playerId = UUID.randomUUID();
        Prevention.preventNext(gd, playerId, 3);
        gd.addShield(new DamageCantBePreventedThisTurnEffect());

        GameData copy = gd.simulationCopy();
        Prevention.useNext(copy, playerId, 2);
        copy.endShields(DamageCantBePreventedThisTurnEffect.class, shield -> true);

        assertThat(Prevention.next(copy, playerId)).isEqualTo(1);
        assertThat(copy.hasShields(DamageCantBePreventedThisTurnEffect.class)).isFalse();
        assertThat(Prevention.next(gd, playerId)).isEqualTo(3);
        assertThat(gd.hasShields(DamageCantBePreventedThisTurnEffect.class)).isTrue();
        assertThat(Prevention.next(gd.simulationCopy(), playerId)).isEqualTo(3);
    }

    @Test
    @DisplayName("Deep copy keeps the matching blockers seen this combat independently")
    void deepCopyKeepsMatchingBlockersSeen() {
        gd.combatRecords.matchingBlockersSeen.add("seen");

        GameData copy = gd.simulationCopy();
        copy.combatRecords.matchingBlockersSeen.add("later");

        assertThat(copy.combatRecords.matchingBlockersSeen).containsExactlyInAnyOrder("seen", "later");
        assertThat(gd.combatRecords.matchingBlockersSeen).containsExactly("seen");
    }

    @Test
    @DisplayName("Deep copy keeps a permanent's prevention and regeneration shields and uses them independently")
    void deepCopyKeepsPermanentShields() {
        UUID permanentId = UUID.randomUUID();
        Prevention.preventNext(gd, permanentId, 3);
        gd.addRegenerationShields(permanentId, 1);

        GameData copy = gd.simulationCopy();
        Prevention.useNext(copy, permanentId, 2);
        copy.useOldestEffectOnPermanent(permanentId, com.github.laxika.magicalvibes.model.RegenerationShield.class);

        assertThat(Prevention.next(copy, permanentId)).isEqualTo(1);
        assertThat(copy.regenerationShieldCount(permanentId)).isZero();
        assertThat(Prevention.next(gd, permanentId)).isEqualTo(3);
        assertThat(gd.regenerationShieldCount(permanentId)).isEqualTo(1);
    }

    @Test
    @DisplayName("Deep copy keeps floating effects that begin later in an independent list")
    void deepCopyKeepsScheduledFloatingEffects() {
        FloatingContinuousEffect scheduled = gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Test", null,
                player1.getId(), new GainLifeEffect(1), player2.getId(), Duration.DURING_AFFECTED_PLAYERS_NEXT_TURN));

        GameData copy = gd.simulationCopy();
        copy.scheduledFloatingEffects.clear();

        assertThat(gd.scheduledFloatingEffects).containsExactly(scheduled);
        assertThat(gd.simulationCopy().scheduledFloatingEffects).containsExactly(scheduled);
    }

    @Test
    @DisplayName("Deep copy keeps a permanent's \"doesn't untap during its next untap steps\" effects independent")
    void deepCopyKeepsNextUntapStepSkipsIndependent() {
        UUID permanentId = UUID.randomUUID();
        gd.skipNextUntapSteps("Test", null, player1.getId(), permanentId, 2, null);

        GameData copy = gd.simulationCopy();
        copy.useNextUntapStepSkips(permanentId, player1.getId());

        assertThat(copy.nextUntapStepsSkipped(permanentId)).isEqualTo(1);
        assertThat(gd.nextUntapStepsSkipped(permanentId)).isEqualTo(2);
    }

    @Test
    @DisplayName("Deep copy keeps the effects a departed permanent had as it left, in independent lists")
    void deepCopyKeepsDepartedPermanentEffectsIndependent() {
        UUID departedId = UUID.randomUUID();
        FloatingContinuousEffect boost = gd.addPowerToughnessBoost("Test", null, player1.getId(), departedId, 2, 2,
                Duration.UNTIL_END_OF_TURN);
        gd.endFloatingEffectsOnDepartedPermanent(departedId);

        GameData copy = gd.simulationCopy();
        copy.departedPermanentEffects.get(departedId).clear();

        assertThat(gd.floatingEffectsOnPermanent(departedId, PowerToughnessBoostEffect.class)).containsExactly(boost);
        assertThat(gd.simulationCopy().floatingEffectsOnPermanent(departedId, PowerToughnessBoostEffect.class))
                .containsExactly(boost);
    }

    @Test
    @DisplayName("Deep copy keeps a departed permanent's last-known card on an independent snapshot")
    void deepCopyKeepsDepartedSnapshotLastKnownCard() {
        Card card = new GrizzlyBears();
        Permanent departed = new Permanent(card);
        Card lastKnown = card.createRuntimeCopy();
        departed.setLastKnownCard(lastKnown);
        gd.turnRecords.departedPermanentSnapshots.put(card.getId(), departed);

        GameData copy = gd.simulationCopy();
        copy.turnRecords.departedPermanentSnapshots.get(card.getId()).setLastKnownCard(null);

        assertThat(gd.turnRecords.departedPermanentSnapshots.get(card.getId()).getLastKnownCard()).isSameAs(lastKnown);
        assertThat(gd.simulationCopy().turnRecords.departedPermanentSnapshots.get(card.getId()).getLastKnownCard())
                .isSameAs(lastKnown);
    }

    @Test
    @DisplayName("Deep copy keeps the damage events held while several sources deal damage at once, in an independent list")
    void deepCopyKeepsDamageDealtAtOnce() {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new GrizzlyBears(),
                player1.getId(), "Damage", List.of());
        gd.damageDealtAtOnce = new java.util.ArrayList<>(List.of(new DamageDealtEvent.ToPlayer(
                new DamageDealtEvent.Dealer(entry.getCard(), null, null, player1.getId(), entry), player2.getId(), 2)));
        gd.damageDealtAtOnceDepth = 1;

        GameData copy = gd.simulationCopy();
        copy.damageDealtAtOnce.clear();

        assertThat(copy.damageDealtAtOnceDepth).isEqualTo(1);
        assertThat(gd.damageDealtAtOnce).hasSize(1);
    }

    @Test
    @DisplayName("Deep copy keeps the damage dealt in the open damage event, in an independent list")
    void deepCopyKeepsPendingDamageDealt() {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new GrizzlyBears(),
                player1.getId(), "Damage", List.of());
        gd.pendingDamageDealt.add(new DamageDealtEvent.ToPlayer(
                new DamageDealtEvent.Dealer(entry.getCard(), null, null, player1.getId(), entry), player2.getId(), 2));

        GameData copy = gd.simulationCopy();
        assertThat(copy.pendingDamageDealt).hasSize(1);
        copy.pendingDamageDealt.clear();

        assertThat(gd.pendingDamageDealt).hasSize(1);
    }

    @Test
    @DisplayName("Deep copy keeps the turn's damage records and a waiting combat damage step's damage, independently")
    void deepCopyKeepsDamageRecords() {
        UUID sourceId = UUID.randomUUID();
        DamageRecord.Source source = new DamageRecord.Source(sourceId, sourceId, null, null, Set.of(),
                player1.getId(), null, false, false, false);
        DamageRecord dealt = new DamageRecord(source, DamageRecord.Recipient.player(player2.getId()), 3, true, 0);
        DamageHistoryFixtures.record(gd, dealt);
        CombatDamageState state = new CombatDamageState();
        GrizzlyBears attacker = new GrizzlyBears();
        StackEntry attack = new StackEntry(StackEntryType.ACTIVATED_ABILITY, attacker, player1.getId(),
                "Combat damage", List.of(), player2.getId(), sourceId);
        DamageEvent assigned = DamageEvent.combat(player2.getId(), null, false, false,
                List.of(DamagePortion.combat(attack, 2, true, false)));
        state.finishedEvents.add(assigned);
        state.damageDealt = true;
        gd.pendingCombatDamageState = state;

        GameData copy = gd.simulationCopy();
        assertThat(copy.pendingCombatDamageState.damageDealt).isTrue();
        assertThat(copy.pendingCombatDamageState.finishedEvents).hasSize(1);
        copy.pendingCombatDamageState.finishedEvents.clear();

        assertThat(DamageHistory.sum(copy.turnHistory(), DamageHistory.toPlayer(player2.getId()))).isEqualTo(3);
        assertThat(gd.pendingCombatDamageState.finishedEvents).containsExactly(assigned);
    }

    @Test
    @DisplayName("Deep copy keeps the gain a stack entry's ability came through")
    void deepCopyKeepsStackEntryGainLink() {
        StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new GrizzlyBears(),
                player1.getId(), "Gained ability", List.of());
        entry.setGainLink("gained:lender");
        gd.stack.add(entry);

        assertThat(gd.simulationCopy().stack.getFirst().getGainLink()).isEqualTo("gained:lender");
    }

    @Test
    @DisplayName("Deep copy keeps the abilities held until copies made together are on the stack, in an independent list")
    void deepCopyKeepsTriggersHeldForCopies() {
        StackEntry held = new StackEntry(StackEntryType.SORCERY_SPELL, new GrizzlyBears(),
                player1.getId(), "Held", List.of());
        gd.triggersHeldForCopies.add(held);
        gd.beginCopyBatch();

        GameData copy = gd.simulationCopy();
        copy.triggersHeldForCopies.clear();

        assertThat(copy.holdsTriggersForCopies()).isTrue();
        assertThat(gd.triggersHeldForCopies).containsExactly(held);
    }

    @Test
    @DisplayName("Deep copy keeps the abilities combat damage triggered that wait for state-based actions, in an independent list")
    void deepCopyKeepsTriggersHeldForCombatDamage() {
        StackEntry held = new StackEntry(StackEntryType.SORCERY_SPELL, new GrizzlyBears(),
                player1.getId(), "Held", List.of());
        gd.triggersHeldForCombatDamage.add(held);

        GameData copy = gd.simulationCopy();

        assertThat(copy.triggersHeldForCombatDamage).hasSize(1);
        assertThat(copy.triggersHeldForCombatDamage.getFirst()).isNotSameAs(held);
        copy.triggersHeldForCombatDamage.clear();
        assertThat(gd.triggersHeldForCombatDamage).containsExactly(held);
    }

    @Test
    @DisplayName("Deep copy keeps an entry batch's waiting as-enters choices in an independent list")
    void deepCopyKeepsEntryBatchAsEntersQueue() {
        java.util.UUID waiting = java.util.UUID.randomUUID();
        gd.pendingEntryBatchAsEntersIds.add(waiting);
        gd.entryBatchAsEntersOpen = true;
        gd.entryBatchAsEntersOuterCollecting = true;

        GameData copy = gd.simulationCopy();
        copy.pendingEntryBatchAsEntersIds.clear();

        assertThat(copy.entryBatchAsEntersOpen).isTrue();
        assertThat(copy.entryBatchAsEntersOuterCollecting).isTrue();
        assertThat(gd.pendingEntryBatchAsEntersIds).containsExactly(waiting);
    }

    @Test
    @DisplayName("Deep copy keeps the log's lines, with who may read each card, in an independent list")
    void deepCopyKeepsLogLinesWithTheirVisibility() {
        Card hidden = new GrizzlyBears();
        GameLogEntry line = new GameLogEntry(List.of(
                new GameLogSegment.CardSegment(new GameText.ObjectRef(
                        hidden, Permanent.FACE_DOWN_PERMANENT, Set.of(player1.getId()))),
                new GameLogSegment.Text(" is destroyed.")));
        gd.gameLog.add(line);

        GameData copy = gd.simulationCopy();
        copy.gameLog.clear();

        assertThat(gd.gameLog).endsWith(line);
        GameLogEntry copied = gd.simulationCopy().gameLog.getLast();
        assertThat(copied).isEqualTo(line);
        assertThat(copied.renderFor(player1.getId())).isEqualTo("Grizzly Bears is destroyed.");
        assertThat(copied.renderFor(player2.getId())).isEqualTo("A face-down permanent is destroyed.");
    }

    @Test
    @DisplayName("Deep copy keeps an emblem's source, with who may read it, in an independent list")
    void deepCopyKeepsEmblemSourceWithItsVisibility() {
        GameText source = GameText.of(new GameText.ObjectRef(
                new GrizzlyBears(), Permanent.FACE_DOWN_PERMANENT, Set.of(player1.getId())));
        Emblem emblem = new Emblem(player1.getId(), List.of(), null, List.of(), 0L, List.of(), source);
        gd.emblems.add(emblem);

        GameData copy = gd.simulationCopy();
        copy.emblems.clear();

        assertThat(gd.emblems).containsExactly(emblem);
        Emblem copied = gd.simulationCopy().emblems.getFirst();
        assertThat(copied.source().renderFor(player1.getId())).isEqualTo("Grizzly Bears");
        assertThat(copied.source().renderFor(player2.getId())).isEqualTo("a face-down permanent");
    }

    @Test
    @DisplayName("Deep copy preserves primitive fields")
    void deepCopyPreservesPrimitives() {
        gd.turnNumber = 5;
        gd.currentStep = TurnStep.POSTCOMBAT_MAIN;
        gd.activePlayerId = player1.getId();
        gd.playerLifeTotals.put(player1.getId(), 15);
        gd.playerLifeTotals.put(player2.getId(), 8);
        gd.discardPaidAsCost = true;

        GameData copy = gd.simulationCopy();

        assertThat(copy.turnNumber).isEqualTo(5);
        assertThat(copy.currentStep).isEqualTo(TurnStep.POSTCOMBAT_MAIN);
        assertThat(copy.activePlayerId).isEqualTo(player1.getId());
        assertThat(copy.playerLifeTotals.get(player1.getId())).isEqualTo(15);
        assertThat(copy.playerLifeTotals.get(player2.getId())).isEqualTo(8);
        assertThat(copy.discardPaidAsCost).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps the free-cast queue's per-spell mana value cap")
    void deepCopyKeepsFreeCastSpellManaValueCap() {
        gd.pendingFreeCastSpellManaValueCap = 3;

        GameData copy = gd.simulationCopy();

        assertThat(copy.pendingFreeCastSpellManaValueCap).isEqualTo(3);
    }

    @Test
    @DisplayName("Deep copy keeps delayed abilities with no stated duration in an independent list")
    void deepCopyKeepsUntilTriggeredDelayedAbilitiesIndependently() {
        Card source = new GrizzlyBears();
        UUID watchedId = UUID.randomUUID();
        TemporaryGlobalTriggeredAbility delayed = gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.about(player1.getId(), source,
                new TriggeredAbility(Triggers.leavesBattlefield(ObjectRelation.THIS), new DrawCardEffect(1)),
                watchedId, null, false));

        GameData copy = gd.simulationCopy();
        copy.temporaryGlobalTriggeredAbilities.clear();

        assertThat(gd.temporaryGlobalTriggeredAbilities).containsExactly(delayed);
        assertThat(gd.simulationCopy().temporaryGlobalTriggeredAbilities).singleElement()
                .satisfies(copied -> {
                    assertThat(copied.untilTriggered()).isTrue();
                    assertThat(copied.watchedPermanentId()).isEqualTo(watchedId);
                });
    }

    @Test
    @DisplayName("Deep copy keeps the counters of every kind on exiled cards, time counters included, and the copy's changes stay its own")
    void deepCopyKeepsExiledCardCountersIndependently() {
        UUID cardId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        gd.setExiledCardCounters(cardId, CounterType.DELAY, 2);
        gd.addExiledCardCounters(cardId, CounterType.ICE, 1);
        gd.addExiledCardCounters(otherId, CounterType.SILVER, 1);
        gd.setExiledCardCounters(otherId, CounterType.TIME, 3);

        GameData copy = gd.simulationCopy();
        copy.setExiledCardCounters(cardId, CounterType.DELAY, 1);
        copy.setExiledCardCounters(otherId, CounterType.TIME, 2);
        copy.setExiledCardCounters(cardId, CounterType.ICE, 0);
        copy.addExiledCardCounters(otherId, CounterType.HIT, 3);

        assertThat(gd.exiledCardCounterCount(cardId, CounterType.DELAY)).isEqualTo(2);
        assertThat(gd.exiledCardHasCounter(cardId, CounterType.ICE)).isTrue();
        assertThat(gd.exiledCardHasCounter(otherId, CounterType.HIT)).isFalse();
        assertThat(copy.exiledCardCounterCount(cardId, CounterType.DELAY)).isEqualTo(1);
        assertThat(copy.exiledCardHasCounter(cardId, CounterType.ICE)).isFalse();
        assertThat(copy.exiledCardCounterCount(otherId, CounterType.HIT)).isEqualTo(3);
        assertThat(copy.exiledCardHasCounter(otherId, CounterType.SILVER)).isTrue();
        assertThat(gd.exiledCardCounterCount(otherId, CounterType.TIME)).isEqualTo(3);
        assertThat(copy.exiledCardCounterCount(otherId, CounterType.TIME)).isEqualTo(2);
        assertThat(gd.simulationCopy().exiledCardsWithCounter(CounterType.DELAY)).containsEntry(cardId, 2);
    }

    @Test
    @DisplayName("Deep copy creates independent battlefield collections")
    void deepCopyIndependentBattlefields() {
        harness.addToBattlefield(player1, new GrizzlyBears());

        GameData copy = gd.simulationCopy();

        // Verify the copy has the creature
        assertThat(copy.playerBattlefields.get(player1.getId())).hasSize(
                gd.playerBattlefields.get(player1.getId()).size());

        // Modify the copy — original should be unaffected
        copy.playerBattlefields.get(player1.getId()).clear();
        assertThat(gd.playerBattlefields.get(player1.getId())).isNotEmpty();
    }

    @Test
    @DisplayName("Deep copy creates independent Permanent objects")
    void deepCopyIndependentPermanents() {
        harness.addToBattlefield(player1, new SerraAngel());

        GameData copy = gd.simulationCopy();

        // Modify the copy's permanent
        Permanent copyPerm = copy.playerBattlefields.get(player1.getId()).getFirst();
        copyPerm.tap();

        // Original should be unaffected
        Permanent origPerm = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(origPerm.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Deep copy keeps the exile link a token shares with the first token of its creation")
    void deepCopyKeepsSharedExileLink() {
        Permanent linked = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        UUID anchorId = UUID.randomUUID();
        linked.setLinkedExileSourceId(anchorId);

        GameData copy = gd.simulationCopy();

        assertThat(copy.playerBattlefields.get(player1.getId()).getFirst().getLinkedExileSourceId())
                .isEqualTo(anchorId);
    }

    @Test
    @DisplayName("Deep copy keeps a spell's trigger-created exile replacements in an independent list")
    void deepCopyKeepsTriggeredExileReplacements() {
        StackEntry spell = new StackEntry(StackEntryType.SORCERY_SPELL, new GrizzlyBears(),
                player1.getId(), "Spell", List.of());
        SpellExileReplacement replacement = new SpellExileReplacement(
                TriggeringSpellExile.DREAM_COUNTER, null, new SerraAngel(), 0);
        spell.getTriggeredExileReplacements().add(replacement);
        gd.stack.add(spell);

        GameData copy = gd.simulationCopy();
        copy.stack.getFirst().getTriggeredExileReplacements().clear();

        assertThat(spell.getTriggeredExileReplacements()).containsExactly(replacement);
        assertThat(gd.simulationCopy().stack.getFirst().getTriggeredExileReplacements()).containsExactly(replacement);
    }

    @Test
    @DisplayName("Deep copy and snapshots keep which alternative cost a permanent and a spell were cast for")
    void deepCopyKeepsAlternativeCostKind() {
        Permanent dashed = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        dashed.setAlternativeCost(AlternativeCostKind.DASH);
        StackEntry spell = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Spell", List.of());
        spell.setAlternativeCost(AlternativeCostKind.DASH);
        gd.stack.add(spell);

        GameData copy = gd.simulationCopy();

        assertThat(copy.playerBattlefields.get(player1.getId()).getFirst().isDashCostPaid()).isTrue();
        assertThat(copy.stack.getFirst().isDashCostPaid()).isTrue();
        assertThat(new Permanent(dashed).isDashCostPaid()).isTrue();
        dashed.setAlternateCost(true);
        assertThat(dashed.isDashCostPaid()).isTrue();
        dashed.setAlternateCost(false);
        assertThat(dashed.isAlternateCost()).isFalse();
    }

    @Test
    @DisplayName("Deep copy and snapshots keep that a permanent's spell was cast from another player's hand")
    void deepCopyKeepsCastFromAnotherPlayersHand() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        permanent.setCastFromZone(Zone.HAND);
        permanent.setCastFromAnotherPlayersHand(true);

        GameData copy = gd.simulationCopy();

        assertThat(copy.playerBattlefields.get(player1.getId()).getFirst().wasCastFrom(Zone.HAND)).isFalse();
        assertThat(new Permanent(permanent).wasCastFrom(Zone.HAND)).isFalse();
        permanent.setCastFromAnotherPlayersHand(false);
        assertThat(permanent.wasCastFrom(Zone.HAND)).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps that a permanent and a spell were cast for an alternative cost the card wasn't printed with")
    void deepCopyKeepsGrantedAlternativeCost() {
        Permanent blitzed = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        blitzed.setAlternativeCost(AlternativeCostKind.BLITZ);
        blitzed.setGrantedAlternativeCost(true);
        StackEntry spell = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Spell", List.of());
        spell.setAlternativeCost(AlternativeCostKind.BLITZ);
        spell.setGrantedAlternativeCost(true);
        gd.stack.add(spell);

        GameData copy = gd.simulationCopy();

        Permanent copiedPermanent = copy.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(copiedPermanent.isBlitzCostPaid()).isTrue();
        assertThat(copiedPermanent.isAlternateCost()).isFalse();
        assertThat(copy.stack.getFirst().isBlitzCostPaid()).isTrue();
        assertThat(copy.stack.getFirst().isAlternateCost()).isFalse();
        assertThat(new Permanent(blitzed).isGrantedAlternativeCost()).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps the opponent who chose a spell's mode")
    void deepCopyKeepsModeChooser() {
        StackEntry spell = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Spell", List.of());
        spell.setModeChooserId(player2.getId());
        gd.stack.add(spell);

        GameData copy = gd.simulationCopy();

        assertThat(copy.stack.getFirst().getModeChooserId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Deep copy keeps the card revealed for a spell's behold cost and the hand stay it was revealed in")
    void deepCopyKeepsBeheldHandCard() {
        StackEntry spell = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Spell", List.of());
        UUID beheldId = UUID.randomUUID();
        spell.setBeholdCardId(beheldId);
        spell.setBeholdCardHandEntryVersion(3);
        gd.stack.add(spell);

        GameData copy = gd.simulationCopy();

        assertThat(copy.stack.getFirst().getBeholdCardId()).isEqualTo(beheldId);
        assertThat(copy.stack.getFirst().getBeholdCardHandEntryVersion()).isEqualTo(3);
    }

    @Test
    @DisplayName("Deep copy keeps how many of its controller's upkeeps began since a permanent came under control")
    void deepCopyPreservesControllerUpkeepsSinceControlled() {
        Permanent origPerm = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        origPerm.markControllerUpkeepStarted();

        GameData copy = gd.simulationCopy();
        Permanent copyPerm = copy.playerBattlefields.get(player1.getId()).getFirst();
        copyPerm.markControllerUpkeepStarted();

        assertThat(copyPerm.getControllerUpkeepsSinceControlled()).isEqualTo(2);
        assertThat(origPerm.getControllerUpkeepsSinceControlled()).isEqualTo(1);
    }

    @Test
    @DisplayName("Deep copy keeps the copy effect each exile was made under")
    void deepCopyKeepsExileCopyScopes() {
        GrizzlyBears exiled = new GrizzlyBears();
        UUID sourceId = UUID.randomUUID();
        UUID scope = UUID.randomUUID();
        gd.exiledCards.add(new ExiledCardEntry(exiled, player2.getId(), sourceId, false, null, -1, -1, null, scope));

        GameData copy = gd.simulationCopy();

        assertThat(copy.findExiledCard(exiled.getId()).copyScopeId()).isEqualTo(scope);
    }

    @Test
    @DisplayName("Deep copy keeps the hidden id of a card exiled face down")
    void deepCopyKeepsFaceDownExileHiddenIds() {
        GrizzlyBears exiled = new GrizzlyBears();
        gd.exiledCards.add(new ExiledCardEntry(exiled, player2.getId(), null, true));
        UUID hiddenId = gd.findExiledCard(exiled.getId()).hiddenId();

        GameData copy = gd.simulationCopy();

        assertThat(copy.findExiledCard(exiled.getId()).hiddenId()).isEqualTo(hiddenId);
        assertThat(copy.cardIdOfHiddenExile(hiddenId)).isEqualTo(exiled.getId());
    }

    @Test
    @DisplayName("Deep copy keeps a permanent's linked choices, and the copy's changes stay its own")
    void deepCopyPreservesLinkedChoicesIndependently() {
        Permanent origPerm = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        UUID chosenId = UUID.randomUUID();
        origPerm.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, chosenId);

        GameData copy = gd.simulationCopy();
        Permanent copyPerm = copy.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(copyPerm.getLinkedChoice(LinkedChoice.CHOSEN_PERMANENT)).isEqualTo(chosenId);
        copyPerm.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, null);

        assertThat(copyPerm.getLinkedChoice(LinkedChoice.CHOSEN_PERMANENT)).isNull();
        assertThat(origPerm.getLinkedChoice(LinkedChoice.CHOSEN_PERMANENT)).isEqualTo(chosenId);
    }

    @Test
    @DisplayName("Deep copy keeps a permanent's chosen players, modes and digits, and the copy's changes stay its own")
    void deepCopyPreservesChosenPlayersModesAndDigitsIndependently() {
        Permanent origPerm = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        origPerm.recordAsEntersPlayerChoice(player1.getId(), List.of(player2.getId()));
        origPerm.addAsEntersModes(List.of("Khans"));
        origPerm.setChosenModeOfPlayer(player2.getId(), "Green anchor");
        origPerm.setChosenNumberDigits(List.of(0, 1, 2, 3, 4, 5, 6, 7, 8, 9));

        GameData copy = gd.simulationCopy();
        Permanent copyPerm = copy.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(copyPerm.getRememberedTargetPlayerId()).isEqualTo(player2.getId());
        assertThat(copyPerm.getAsEntersModes()).containsExactly("Khans");
        assertThat(copyPerm.getChosenModeByPlayer()).containsEntry(player2.getId(), "Green anchor");
        copyPerm.recordAsEntersPlayerChoice(player1.getId(), List.of(player1.getId()));
        copyPerm.addAsEntersModes(List.of("Dragons"));
        copyPerm.updateOwnChoices(choices -> choices.withDigitCrossed(0));

        assertThat(origPerm.getChosenPlayerIds()).containsExactly(player2.getId());
        assertThat(origPerm.getAsEntersModes()).containsExactly("Khans");
        assertThat(origPerm.getCrossedNumberDigitPositions()).isEmpty();
    }

    @Test
    @DisplayName("Deep copy keeps a permanent's chosen values of each scope, and the copy's changes stay its own")
    void deepCopyPreservesScopedChoicesIndependently() {
        Permanent origPerm = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        String gainLink = LinkedScope.gainLink(UUID.randomUUID());
        origPerm.setChosenColor(CardColor.BLUE);
        origPerm.updateChoices(gainLink, choices -> choices.withName("Island"));

        GameData copy = gd.simulationCopy();
        Permanent copyPerm = copy.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(copyPerm.getChosenColor()).isEqualTo(CardColor.BLUE);
        assertThat(copyPerm.choicesFor(gainLink).name()).isEqualTo("Island");
        copyPerm.setChosenColor(CardColor.RED);
        copyPerm.updateChoices(gainLink, choices -> choices.withName("Forest"));

        assertThat(origPerm.getChosenColor()).isEqualTo(CardColor.BLUE);
        assertThat(origPerm.choicesFor(gainLink).name()).isEqualTo("Island");
    }

    @Test
    @DisplayName("Deep copy keeps a permanent's granted abilities, and the copy's grants stay its own")
    void deepCopyPreservesGrantedAbilitiesIndependently() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Permanent origPerm = gd.playerBattlefields.get(player1.getId()).getFirst();
        PermanentGrants.abilityUntilEndOfTurn(gd, origPerm,
                new TriggeredAbility(Triggers.youLoseControlOfThis(), new DrawCardEffect(1)));
        PermanentGrants.ability(gd, origPerm,
                new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU), new DrawCardEffect(2)));

        GameData copy = gd.simulationCopy();
        Permanent copyPerm = copy.playerBattlefields.get(player1.getId()).getFirst();
        PermanentGrants.ability(copy, copyPerm,
                new TriggeredAbility(Triggers.upkeep(ActivePlayer.YOU), new DrawCardEffect(4)));

        assertThat(PermanentGrants.grantedTriggerEffects(copy, copyPerm, Triggers.youLoseControlOfThis()))
                .containsExactly(new DrawCardEffect(1));
        assertThat(PermanentGrants.grantedTriggerEffects(copy, copyPerm, Triggers.upkeep(ActivePlayer.YOU)))
                .containsExactly(new DrawCardEffect(2), new DrawCardEffect(4));
        assertThat(PermanentGrants.grantedTriggerEffects(gd, origPerm, Triggers.upkeep(ActivePlayer.YOU)))
                .containsExactly(new DrawCardEffect(2));
    }

    @Test
    @DisplayName("Deep copy keeps whether a triggering permanent had lost its printed abilities as it left")
    void deepCopyKeepsLastKnownLostPrintedAbilities() {
        Permanent dying = new Permanent(new GrizzlyBears());
        dying.setLastKnownLostPrintedAbilities(true);
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Death trigger", List.of());
        entry.setTriggeringPermanent(dying, new DepartedAttachments(List.of(), List.of(), java.util.Map.of()));
        gd.stack.add(entry);

        GameData copy = gd.simulationCopy();

        assertThat(copy.stack.getFirst().getTriggeringPermanentSnapshot().isLastKnownLostPrintedAbilities()).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps whether a triggering permanent was a token as it left")
    void deepCopyKeepsLastKnownToken() {
        Permanent dying = new Permanent(new GrizzlyBears());
        dying.setLastKnownToken(true);
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Death trigger", List.of());
        entry.setTriggeringPermanent(dying, new DepartedAttachments(List.of(), List.of(), java.util.Map.of()));
        gd.stack.add(entry);

        GameData copy = gd.simulationCopy();

        assertThat(copy.stack.getFirst().getTriggeringPermanentSnapshot().isLastKnownToken()).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps perpetual ability grants, and the copy's grants stay its own")
    void deepCopyPreservesPerpetualGrantsIndependently() {
        Card card = new GrizzlyBears();
        gd.grantPerpetualAbility(card.getId(),
                new TriggeredAbility(Triggers.youLoseControlOfThis(), new DrawCardEffect(1)));

        GameData copy = gd.simulationCopy();
        copy.grantPerpetualAbility(card.getId(),
                new TriggeredAbility(Triggers.youLoseControlOfThis(), new DrawCardEffect(2)));

        assertThat(copy.perpetualTriggerEffects(card.getId(), Triggers.youLoseControlOfThis(), Zone.BATTLEFIELD))
                .containsExactly(new DrawCardEffect(1), new DrawCardEffect(2));
        assertThat(gd.perpetualTriggerEffects(card.getId(), Triggers.youLoseControlOfThis(), Zone.BATTLEFIELD))
                .containsExactly(new DrawCardEffect(1));
    }

    @Test
    @DisplayName("Deep copy keeps perpetual keywords and P/T changes, and the copy's changes stay its own")
    void deepCopyPreservesPerpetualKeywordsAndPowerToughnessIndependently() {
        Card card = new GrizzlyBears();
        gd.grantPerpetualKeywords(card.getId(), Set.of(Keyword.HASTE));
        gd.perpetualCardPowerToughnessModifiers.put(card.getId(), new CardPowerToughnessModifier(1, 1));

        GameData copy = gd.simulationCopy();
        copy.grantPerpetualKeywords(card.getId(), Set.of(Keyword.FLYING));
        copy.perpetualCardPowerToughnessModifiers.merge(card.getId(), new CardPowerToughnessModifier(2, 2),
                (current, added) -> current.add(added.power(), added.toughness()));

        assertThat(copy.perpetualCardKeywords.get(card.getId()))
                .containsExactlyInAnyOrder(Keyword.HASTE, Keyword.FLYING);
        assertThat(gd.perpetualCardKeywords.get(card.getId())).containsExactly(Keyword.HASTE);
        assertThat(copy.perpetualCardPowerToughnessModifiers.get(card.getId()))
                .isEqualTo(new CardPowerToughnessModifier(3, 3));
        assertThat(gd.perpetualCardPowerToughnessModifiers.get(card.getId()))
                .isEqualTo(new CardPowerToughnessModifier(1, 1));
    }

    @Test
    @DisplayName("Deep copy keeps perpetual colours, mana costs and supertypes, and the copy's changes stay its own")
    void deepCopyPreservesPerpetualColorsManaCostsAndSupertypesIndependently() {
        Card card = new GrizzlyBears();
        gd.setPerpetualColors(card.getId(), List.of(CardColor.WHITE));
        gd.setPerpetualManaCost(card, "{5}");
        gd.grantPerpetualSupertypes(card.getId(), List.of(CardSupertype.SNOW));

        GameData copy = gd.simulationCopy();
        copy.setPerpetualColors(card.getId(), List.of(CardColor.BLUE));
        copy.setPerpetualManaCost(card, "{1}");
        copy.grantPerpetualSupertypes(card.getId(), List.of(CardSupertype.LEGENDARY));

        assertThat(copy.colorsOf(card)).containsExactly(CardColor.BLUE);
        assertThat(copy.manaValueOf(card)).isEqualTo(1);
        assertThat(copy.supertypesOf(card)).containsExactlyInAnyOrder(CardSupertype.SNOW, CardSupertype.LEGENDARY);
        assertThat(gd.colorsOf(card)).containsExactly(CardColor.WHITE);
        assertThat(gd.manaValueOf(card)).isEqualTo(5);
        assertThat(gd.supertypesOf(card)).containsExactly(CardSupertype.SNOW);
    }

    @Test
    @DisplayName("Deep copy keeps perpetual cast-cost changes in their one store, and the copy's changes stay its own")
    void deepCopyPreservesPerpetualCastCostChangesIndependently() {
        Card cheaper = new GrizzlyBears();
        Card dearer = new GrizzlyBears();
        PerpetualCardCastCostSupport.remember(gd, cheaper, 1);
        PerpetualCardCastCostSupport.rememberIncrease(gd, dearer, 2);

        GameData copy = gd.simulationCopy();
        PerpetualCardCastCostSupport.remember(copy, cheaper, 2);
        PerpetualCardCastCostSupport.remember(copy, dearer, 2);

        assertThat(PerpetualCardCastCostSupport.changeFor(copy, cheaper)).isEqualTo(-3);
        assertThat(copy.perpetualGenericCastCostIncreases).doesNotContainKey(dearer.getId());
        assertThat(PerpetualCardCastCostSupport.changeFor(gd, cheaper)).isEqualTo(-1);
        assertThat(PerpetualCardCastCostSupport.changeFor(gd, dearer)).isEqualTo(2);
    }

    @Test
    @DisplayName("Deep copy keeps the Ring in its one store, and the copy's temptations stay its own")
    void deepCopyPreservesTheRingIndependently() {
        UUID bearer = UUID.randomUUID();
        UUID otherBearer = UUID.randomUUID();
        gd.temptByRing(player1.getId());
        gd.setRingBearer(player1.getId(), bearer);

        GameData copy = gd.simulationCopy();
        copy.temptByRing(player1.getId());
        copy.setRingBearer(player1.getId(), otherBearer);
        copy.temptByRing(player2.getId());

        assertThat(copy.ringLevel(player1.getId())).isEqualTo(2);
        assertThat(copy.ringBearerId(player1.getId())).isEqualTo(otherBearer);
        assertThat(gd.ringLevel(player1.getId())).isEqualTo(1);
        assertThat(gd.ringBearerId(player1.getId())).isEqualTo(bearer);
        assertThat(gd.ringStates).doesNotContainKey(player2.getId());
    }

    @Test
    @DisplayName("Deep copy keeps perpetual alternative costs in their one store, and the copy's grants stay its own")
    void deepCopyPreservesPerpetualAlternateCastsIndependently() {
        Card card = new GrizzlyBears();
        GrantedAlternateCast evoke = new GrantedAlternateCast(new AlternateHandCast(List.of(
                new ExileCardsFromHandCastingCost(null, "a card"))), true);
        GrantedAlternateCast red = new GrantedAlternateCast(new AlternateHandCast(List.of(
                new ManaCastingCost("{R}"))), false);
        gd.grantPerpetualAlternateCast(card.getId(), evoke);

        GameData copy = gd.simulationCopy();
        copy.grantPerpetualAlternateCast(card.getId(), red);
        copy.grantPerpetualAlternateCast(card.getId(), evoke);

        assertThat(copy.perpetualAlternateCasts.get(card.getId())).containsExactly(evoke, red);
        assertThat(gd.perpetualAlternateCasts.get(card.getId())).containsExactly(evoke);
    }

    @Test
    @DisplayName("Deep copy keeps the face chosen for the card a resolving effect lets a player play")
    void deepCopyPreservesResolutionPlayFace() {
        gd.resolutionPlayFace = com.github.laxika.magicalvibes.model.SpellFace.BACK_FACE;

        GameData copy = gd.simulationCopy();

        assertThat(copy.resolutionPlayFace).isEqualTo(com.github.laxika.magicalvibes.model.SpellFace.BACK_FACE);
        copy.resolutionPlayFace = null;
        assertThat(gd.resolutionPlayFace).isEqualTo(com.github.laxika.magicalvibes.model.SpellFace.BACK_FACE);
    }

    @Test
    @DisplayName("Deep copy keeps the cards an activated ability on the stack exiled as its cost")
    void deepCopyPreservesActivatedAbilityExiledCards() {
        Card exiled = new Card();
        com.github.laxika.magicalvibes.model.StackEntry ability = new com.github.laxika.magicalvibes.model.StackEntry(
                com.github.laxika.magicalvibes.model.StackEntryType.ACTIVATED_ABILITY, new Card(),
                java.util.UUID.randomUUID(), "Ability", List.of());
        ability.setActivatedAbilityExiledCards(List.of(exiled));
        gd.stack.add(ability);

        GameData copy = gd.simulationCopy();

        assertThat(copy.stack.getFirst().getActivatedAbilityExiledCards()).hasSize(1);
        copy.stack.getFirst().setActivatedAbilityExiledCards(List.of());
        assertThat(gd.stack.getFirst().getActivatedAbilityExiledCards()).containsExactly(exiled);
    }

    @Test
    @DisplayName("Deep copy keeps the alternative cost announced for the cast in progress")
    void deepCopyPreservesAnnouncedAlternativeCost() {
        gd.announcedAlternativeCostId = "perpetual-1";

        GameData copy = gd.simulationCopy();
        copy.announcedAlternativeCostId = null;

        assertThat(gd.simulationCopy().announcedAlternativeCostId).isEqualTo("perpetual-1");
        assertThat(gd.announcedAlternativeCostId).isEqualTo("perpetual-1");
    }

    @Test
    @DisplayName("Deep copy keeps the library a cast in progress takes its card from")
    void deepCopyPreservesCastSource() {
        UUID casterId = UUID.randomUUID();
        UUID libraryOwnerId = UUID.randomUUID();
        gd.castSourcePlayerId = casterId;
        gd.castSource = new CastSource.LibraryTop(libraryOwnerId);

        GameData copy = gd.simulationCopy();
        copy.castSourcePlayerId = null;
        copy.castSource = null;

        GameData second = gd.simulationCopy();
        assertThat(second.castSourcePlayerId).isEqualTo(casterId);
        assertThat(second.castSource).isEqualTo(new CastSource.LibraryTop(libraryOwnerId));
        assertThat(second.castingSourceZone(casterId)).isEqualTo(Zone.LIBRARY);
        assertThat(gd.castSource).isEqualTo(new CastSource.LibraryTop(libraryOwnerId));
    }

    @Test
    @DisplayName("Deep copy keeps the exile entry a cast from exile in progress took out, and its position")
    void deepCopyPreservesExiledCastCard() {
        Card exiled = new Card();
        exiled.setName("Cast From Exile");
        UUID ownerId = UUID.randomUUID();
        gd.addToExile(ownerId, new Card());
        gd.addToExile(ownerId, exiled);
        ExiledCardEntry entry = gd.findExiledCard(exiled.getId());
        gd.takeOutExiledCastCard(entry);

        GameData copy = gd.simulationCopy();
        copy.putBackExiledCastCard();

        assertThat(copy.exiledCards.get(1)).isSameAs(entry);
        assertThat(gd.castSourceExiledEntry).isSameAs(entry);
        assertThat(gd.castSourceExiledIndex).isEqualTo(1);
        assertThat(gd.exiledCards).hasSize(1);
    }

    @Test
    @DisplayName("Deep copy keeps the library card a cast from a library in progress took out, and its position")
    void deepCopyPreservesLibraryCastCard() {
        Card cast = new Card();
        cast.setName("Cast From Library");
        UUID ownerId = UUID.randomUUID();
        gd.playerDecks.put(ownerId, new ArrayList<>(List.of(new Card(), cast, new Card())));
        gd.takeOutLibraryCastCard(ownerId, cast);

        GameData copy = gd.simulationCopy();
        copy.putBackLibraryCastCard();

        assertThat(copy.playerDecks.get(ownerId)).hasSize(3);
        assertThat(copy.playerDecks.get(ownerId).get(1).getId()).isEqualTo(cast.getId());
        assertThat(gd.castSourceLibraryCard).isSameAs(cast);
        assertThat(gd.castSourceLibraryIndex).isEqualTo(1);
        assertThat(gd.playerDecks.get(ownerId)).hasSize(2);
    }

    @Test
    @DisplayName("Deep copy keeps the graveyard card a cast from a graveyard in progress took out, and its position")
    void deepCopyPreservesGraveyardCastCard() {
        Card cast = new Card();
        cast.setName("Cast From Graveyard");
        UUID ownerId = UUID.randomUUID();
        gd.playerGraveyards.put(ownerId, new ArrayList<>(List.of(new Card(), cast, new Card())));
        gd.takeOutGraveyardCastCard(ownerId, cast);

        GameData copy = gd.simulationCopy();
        copy.putBackGraveyardCastCard();

        assertThat(copy.playerGraveyards.get(ownerId)).hasSize(3);
        assertThat(copy.playerGraveyards.get(ownerId).get(1).getId()).isEqualTo(cast.getId());
        assertThat(gd.castSourceGraveyardCard).isSameAs(cast);
        assertThat(gd.castSourceGraveyardIndex).isEqualTo(1);
        assertThat(gd.playerGraveyards.get(ownerId)).hasSize(2);
    }

    @Test
    @DisplayName("Deep copy keeps the graveyard targets a hand cast in progress chose before paying its costs")
    void deepCopyPreservesAnnouncedHandCastGraveyardTargets() {
        UUID chosenCardId = UUID.randomUUID();
        gd.announcedHandCastGraveyardTargets = new GameData.ChosenGraveyardTargets(List.of(), 0, null, null,
                List.of(chosenCardId), List.of(), false, Map.of(), List.of());

        GameData copy = gd.simulationCopy();

        assertThat(copy.announcedHandCastGraveyardTargets.targetCardIds()).containsExactly(chosenCardId);
    }

    @Test
    @DisplayName("Deep copy keeps the graveyard cast permission announced for the cast in progress")
    void deepCopyPreservesAnnouncedCastPermission() {
        gd.announcedCastPermissionId = "emblem";

        GameData copy = gd.simulationCopy();
        copy.announcedCastPermissionId = null;

        assertThat(gd.simulationCopy().announcedCastPermissionId).isEqualTo("emblem");
        assertThat(gd.announcedCastPermissionId).isEqualTo("emblem");
    }

    @Test
    @DisplayName("Deep copy keeps perpetually granted graveyard abilities, and the copy's grants stay its own")
    void deepCopyPreservesPerpetualGraveyardAbilityGrantsIndependently() {
        Card card = new GrizzlyBears();
        ActivatedAbility unearth = Card.unearthAbility("{5}").withZones(AbilityZones.GRAVEYARD);
        gd.grantPerpetualAbility(card.getId(), unearth);

        GameData copy = gd.simulationCopy();
        ActivatedAbility second = Card.unearthAbility("{2}").withZones(AbilityZones.GRAVEYARD);
        copy.grantPerpetualAbility(card.getId(), second);

        assertThat(copy.perpetualAbilities(card.getId())).containsExactly(unearth, second);
        assertThat(gd.perpetualAbilities(card.getId())).containsExactly(unearth);
    }

    @Test
    @DisplayName("Deep copy keeps pending rules events and known zones, emits nothing itself and carries no observer")
    void deepCopyPreservesPendingRulesEventsIndependently() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card drawn = gd.playerDecks.get(player1.getId()).getFirst();
        gd.drainRulesEvents();
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(gd, bears));

        GameData copy = gd.simulationCopy();

        assertThat(copy.rulesObserver).isNull();
        List<RulesEventBatch> pending = copy.rulesEvents.pending();
        assertThat(pending).hasSize(1);
        ZoneChangeEvent copied = (ZoneChangeEvent) pending.getFirst().events().getFirst();
        ZoneChangeEvent original = (ZoneChangeEvent) gd.rulesEvents.pending().getFirst().events().getFirst();
        assertThat(copied.to()).isEqualTo(Zone.HAND);
        assertThat(copied.permanent().getId()).isEqualTo(bears.getId());
        assertThat(copied.permanent()).isNotSameAs(original.permanent());

        copy.playerDecks.get(player1.getId()).removeFirst();
        copy.playerHands.get(player1.getId()).add(drawn);
        copy.drainRulesEvents();

        assertThat(copy.rulesEvents.pending()).isEmpty();
        assertThat(gd.rulesEvents.pending()).hasSize(1);
        assertThat(copy.rulesEvents.zoneOf(drawn.getId())).isEqualTo(Zone.HAND);
        assertThat(gd.rulesEvents.zoneOf(drawn.getId())).isEqualTo(Zone.LIBRARY);
    }

    @Test
    @DisplayName("Deep copy shares the turn history; what the copy records later stays out of the original")
    void deepCopySharesTurnHistory() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        gd.drainRulesEvents();

        GameData copy = gd.simulationCopy();

        assertThat(copy.turnHistory().events()).containsExactlyElementsOf(gd.turnHistory().events().toList());
        harness.inMutationScope(() -> harness.getPermanentRemovalService().removePermanentToHand(copy, copy
                .playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getId().equals(bears.getId())).findFirst().orElseThrow()));
        copy.drainRulesEvents();

        assertThat(copy.turnHistory().events(ZoneChangeEvent.class)).anyMatch(ZoneChangeEvent::leftBattlefield);
        assertThat(gd.turnHistory().events(ZoneChangeEvent.class)).noneMatch(ZoneChangeEvent::leftBattlefield);
    }

    @Test
    @DisplayName("Deep copy keeps the parts of the turn ended under sequential phases")
    void deepCopyKeepsEndedPartsOfTheTurn() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        gd.drainRulesEvents();
        gd.endTurnHistoryOf(gd.activePlayerId);

        GameData copy = gd.simulationCopy();

        assertThat(copy.turnHistory().isEmpty()).isTrue();
        assertThat(copy.wholeTurnHistory().events())
                .containsExactlyElementsOf(gd.wholeTurnHistory().events().toList())
                .isNotEmpty();
    }

    @Test
    @DisplayName("Deep copy preserves Card reference sharing")
    void deepCopySharesCardReferences() {
        harness.addToBattlefield(player1, new GrizzlyBears());

        GameData copy = gd.simulationCopy();

        Card origCard = gd.playerBattlefields.get(player1.getId()).getFirst().getCard();
        Card copyCard = copy.playerBattlefields.get(player1.getId()).getFirst().getCard();

        // Same Card object (not deep copied — immutable)
        assertThat(copyCard).isSameAs(origCard);
    }

    @Test
    @DisplayName("Deep copy preserves Permanent IDs (references stay valid)")
    void deepCopyPreservesPermanentIds() {
        harness.addToBattlefield(player1, new SerraAngel());

        GameData copy = gd.simulationCopy();

        Permanent origPerm = gd.playerBattlefields.get(player1.getId()).getFirst();
        Permanent copyPerm = copy.playerBattlefields.get(player1.getId()).getFirst();

        assertThat(copyPerm.getId()).isEqualTo(origPerm.getId());
    }

    @Test
    @DisplayName("Deep copy creates independent hand collections")
    void deepCopyIndependentHands() {
        GameData copy = gd.simulationCopy();

        int origHandSize = gd.playerHands.get(player1.getId()).size();
        copy.playerHands.get(player1.getId()).clear();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(origHandSize);
    }

    @Test
    @DisplayName("Deep copy preserves mana pool values independently")
    void deepCopyIndependentManaPools() {
        harness.addMana(player1, ManaColor.RED, 3);

        GameData copy = gd.simulationCopy();

        assertThat(copy.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(3);

        // Modify copy
        copy.playerManaPools.get(player1.getId()).add(ManaColor.RED);

        // Original unchanged
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(3);
    }

    @Test
    @DisplayName("Deep copy keeps how long each mana lasts, independently of the original")
    void deepCopyKeepsManaExpiry() {
        gd.playerManaPools.get(player1.getId()).addPersistentMana(ManaColor.GREEN, 2);
        gd.playerManaPools.get(player1.getId()).addManaUntilEndOfCombat(ManaColor.GREEN, 1);

        GameData copy = gd.simulationCopy();
        ManaPool copiedPool = copy.playerManaPools.get(player1.getId());

        assertThat(copiedPool.get(ManaColor.GREEN, ManaExpiry.END_OF_TURN)).isEqualTo(2);
        assertThat(copiedPool.get(ManaColor.GREEN, ManaExpiry.END_OF_COMBAT)).isEqualTo(1);

        copiedPool.clearPersistentMana();
        copiedPool.drainNonPersistent();

        assertThat(copiedPool.get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN, ManaExpiry.END_OF_TURN)).isEqualTo(2);
    }

    @Test
    @DisplayName("Deep copy keeps what produced each mana, independently of the original")
    void deepCopyKeepsManaProvenance() {
        gd.playerManaPools.get(player1.getId()).add(ManaColor.GREEN, 1,
                ManaProvenance.of(ManaSourceTrait.SNOW, ManaSourceTrait.TREASURE));

        GameData copy = gd.simulationCopy();
        ManaPool copiedPool = copy.playerManaPools.get(player1.getId());

        assertThat(copiedPool.getSourceMana(ManaSourceTrait.SNOW, ManaColor.GREEN)).isEqualTo(1);
        assertThat(copiedPool.getSourceManaTotal(ManaSourceTrait.TREASURE)).isEqualTo(1);

        copiedPool.remove(ManaColor.GREEN);

        assertThat(gd.playerManaPools.get(player1.getId()).getSourceMana(ManaSourceTrait.SNOW, ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getSourceManaTotal(ManaSourceTrait.TREASURE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Deep copy keeps each mana's restriction and riders, independently of the original")
    void deepCopyKeepsManaRestrictionsAndRiders() {
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.LegendarySpellsUncounterable().applyTo(pool, ManaColor.WHITE, 1);
        pool.add(ManaUnit.plain(ManaColor.RED).withRider(new ManaRider.Riot()), 1);

        GameData copy = gd.simulationCopy();
        ManaPool copiedPool = copy.playerManaPools.get(player1.getId());

        assertThat(copiedPool.getRestrictedMana(ManaRestriction.LegendarySpells.class::isInstance, ManaColor.WHITE)).isEqualTo(1);
        assertThat(copiedPool.getRiderManaTotal(new ManaRider.CantBeCountered(false))).isEqualTo(1);
        assertThat(copiedPool.getRiderMana(new ManaRider.Riot(), ManaColor.RED)).isEqualTo(1);

        copiedPool.remove(ManaColor.RED);
        copiedPool.clear();

        assertThat(pool.getRestrictedMana(ManaRestriction.LegendarySpells.class::isInstance, ManaColor.WHITE)).isEqualTo(1);
        assertThat(pool.getRiderMana(new ManaRider.Riot(), ManaColor.RED)).isEqualTo(1);
    }

    @Test
    @DisplayName("Deep copy keeps the unclaimed spent copy-rider mana and the rider mana kept for a spell, independently")
    void deepCopyKeepsSpentRiderMana() {
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        ManaRider copyRider = new ManaRider.Copy(ManaCopyRider.SPELL_OR_ABILITY);
        ManaRider riot = new ManaRider.Riot();
        Card spell = new Card();
        pool.add(ManaUnit.plain(ManaColor.BLUE).withRider(copyRider), 1);
        pool.add(ManaUnit.plain(ManaColor.RED).withRider(riot), 1);
        new ManaCost("{U}{R}").pay(pool, ManaSpendContext.spell(spell), 0);

        GameData copy = gd.simulationCopy();
        ManaPool copiedPool = copy.playerManaPools.get(player1.getId());

        assertThat(copiedPool.takeSpentCopyGrantingMana(ManaCopyRider.SPELL_OR_ABILITY)).isEqualTo(1);
        assertThat(copiedPool.takeSpentSpellRiderMana(spell.getId()).total()).isEqualTo(1);

        assertThat(pool.takeSpentCopyGrantingMana(ManaCopyRider.SPELL_OR_ABILITY)).isEqualTo(1);
        assertThat(pool.takeSpentSpellRiderMana(spell.getId()).total()).isEqualTo(1);
    }

    @Test
    @DisplayName("Deep copy keeps mana restricted by the cost's shape or kicker, independently")
    void deepCopyKeepsCostShapeRestrictedMana() {
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.XCosts().applyTo(pool, ManaColor.COLORLESS, 4);
        new ManaRestriction.KickedCosts().applyTo(pool, ManaColor.GREEN, 2);
        new ManaRestriction.CumulativeUpkeepCosts().applyTo(pool, ManaColor.BLUE, 1);

        GameData copy = gd.simulationCopy();
        ManaPool copiedPool = copy.playerManaPools.get(player1.getId());

        assertThat(copiedPool.getRestrictedMana(ManaRestriction.XCosts.class::isInstance, ManaColor.COLORLESS)).isEqualTo(4);
        assertThat(copiedPool.getRestrictedMana(ManaRestriction.KickedCosts.class::isInstance, ManaColor.GREEN)).isEqualTo(2);
        assertThat(copiedPool.getRestrictedMana(ManaRestriction.CumulativeUpkeepCosts.class::isInstance, ManaColor.BLUE)).isEqualTo(1);
        copiedPool.clear();

        assertThat(pool.getRestrictedMana(ManaRestriction.XCosts.class::isInstance, ManaColor.COLORLESS)).isEqualTo(4);
        assertThat(pool.getRestrictedMana(ManaRestriction.KickedCosts.class::isInstance, ManaColor.GREEN)).isEqualTo(2);
    }

    @Test
    @DisplayName("Deep copy keeps ability-restricted mana, independently")
    void deepCopyKeepsAbilityRestrictedMana() {
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        new ManaRestriction.LandAbilities().applyTo(pool, ManaColor.GREEN, 2);
        new ManaRestriction.Spells().applyTo(pool, ManaColor.RED, 1);

        GameData copy = gd.simulationCopy();
        ManaPool copiedPool = copy.playerManaPools.get(player1.getId());

        assertThat(copiedPool.getRestrictedMana(ManaRestriction.LandAbilities.class::isInstance, ManaColor.GREEN)).isEqualTo(2);
        assertThat(copiedPool.getRestrictedMana(ManaRestriction.Spells.class::isInstance, ManaColor.RED)).isEqualTo(1);
        copiedPool.clear();

        assertThat(pool.getRestrictedMana(ManaRestriction.LandAbilities.class::isInstance, ManaColor.GREEN)).isEqualTo(2);
    }

    @Test
    @DisplayName("Deep copy keeps the spending permissions of a cast in progress, independently")
    void deepCopyKeepsCastSpendPermissions() {
        gd.castSpendPermissions.put(player1.getId(), ManaSpendPermissions.snowManaAsAnyColor());

        GameData copy = gd.simulationCopy();

        assertThat(copy.castSpendPermissions).containsEntry(player1.getId(), ManaSpendPermissions.snowManaAsAnyColor());
        copy.castSpendPermissions.clear();

        assertThat(gd.castSpendPermissions).containsKey(player1.getId());
    }

    @Test
    @DisplayName("Deep copy preserves life totals independently")
    void deepCopyIndependentLifeTotals() {
        gd.playerLifeTotals.put(player1.getId(), 12);

        GameData copy = gd.simulationCopy();
        copy.playerLifeTotals.put(player1.getId(), 5);

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(12);
    }

    @Test
    @DisplayName("Deep copy preserves player ordering")
    void deepCopyPreservesPlayerOrder() {
        GameData copy = gd.simulationCopy();

        assertThat(copy.orderedPlayerIds).containsExactlyElementsOf(gd.orderedPlayerIds);
        assertThat(copy.playerIds).containsExactlyInAnyOrderElementsOf(gd.playerIds);
    }

    @Test
    @DisplayName("Deep copy preserves stack entries independently")
    void deepCopyIndependentStack() {
        // The stack is empty after setup, verify copy is also empty
        GameData copy = gd.simulationCopy();
        assertThat(copy.stack).isEmpty();
        assertThat(copy.stack).isNotSameAs(gd.stack);
    }

    @Test
    @DisplayName("Deep copy keeps the attachments recorded for a departed permanent on an entry and a delayed ability")
    void deepCopyKeepsRecordedAttachmentsOfDepartedPermanent() {
        UUID departedId = UUID.randomUUID();
        UUID equipmentId = UUID.randomUUID();
        DepartedAttachments attachments = new DepartedAttachments(List.of(), List.of(equipmentId));
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Block trigger", List.of());
        entry.rememberLastKnownPermanentAttachments(departedId, attachments);
        gd.stack.add(entry);
        gd.addDelayedAbility(
                com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility.atNextStep(
                        com.github.laxika.magicalvibes.model.trigger.Triggers.endOfCombat(), player1.getId(),
                        new SerraAngel(), null, departedId,
                        new com.github.laxika.magicalvibes.model.effect.DrawCardEffect(1))
                        .withReferents(com.github.laxika.magicalvibes.model.DelayedReferents
                                .permanents(List.of(departedId)).withPermanentAttachments(attachments)));

        GameData copy = gd.simulationCopy();

        assertThat(copy.stack.getFirst()).isNotSameAs(entry);
        assertThat(copy.stack.getFirst().lastKnownPermanentAttachments(departedId).equipmentPermanentIds())
                .containsExactly(equipmentId);
        assertThat(copy.temporaryGlobalTriggeredAbilities).singleElement()
                .satisfies(delayed -> assertThat(delayed.referents().permanentAttachments().equipmentPermanentIds())
                        .containsExactly(equipmentId));
    }

    @Test
    @DisplayName("Deep copy keeps the record of an ability the stack door parked for its target, independently")
    void deepCopyKeepsParkedTriggerRecord() {
        StackEntry record = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Block trigger", List.of());
        record.setParkedAtStackDoor(true);
        TestStackDoor.handOff(gd, record);
        gd.queueInteraction(new com.github.laxika.magicalvibes.model.PermanentChoiceContext.AttackTriggerTarget(
                new SerraAngel(), player1.getId(), List.of(), null, player1.getId(), null, null)
                .withTriggerRecord(record));

        GameData copy = gd.simulationCopy();
        StackEntry copied = copy.stackEntriesAndTriggerRecords().getFirst();

        assertThat(copied).isNotSameAs(record);
        assertThat(copied.isParkedAtStackDoor()).isTrue();
        copied.setParkedAtStackDoor(false);
        assertThat(record.isParkedAtStackDoor()).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps a \"when you next ...\" delayed ability, which triggers once, in a list of its own")
    void deepCopyKeepsNextDelayedAbilities() {
        TemporaryGlobalTriggeredAbility next = gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.nextThisTurn(player1.getId(),
                new SerraAngel(), RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn(
                        CardPredicateUtils.instantOrSorceryWithManaValueAtMost(2),
                        List.of(new CopyTriggeringSpellEffect())).delayedAbility(), null));

        GameData copy = gd.simulationCopy();
        assertThat(copy.temporaryGlobalTriggeredAbilities).singleElement()
                .satisfies(delayed -> assertThat(delayed.triggersOnce()).isTrue());
        copy.temporaryGlobalTriggeredAbilities.clear();

        assertThat(gd.temporaryGlobalTriggeredAbilities).containsExactly(next);
    }

    @Test
    @DisplayName("Deep copy keeps a boon's remaining uses, and using it in the copy leaves the original's")
    void deepCopyKeepsBoonUses() {
        TemporaryGlobalTriggeredAbility boon = gd.addDelayedAbility(TemporaryGlobalTriggeredAbility.boon(player1.getId(), new SerraAngel(),
                new TriggeredAbility(Triggers.youSacrificeOneOrMorePermanents(), new DrawCardEffect(1)), null, 2));

        GameData copy = gd.simulationCopy();
        copy.useDelayedAbility(copy.temporaryGlobalTriggeredAbilities.getFirst());

        assertThat(copy.temporaryGlobalTriggeredAbilities).singleElement()
                .satisfies(delayed -> assertThat(delayed.uses()).isEqualTo(1));
        assertThat(gd.temporaryGlobalTriggeredAbilities).containsExactly(boon);
        assertThat(boon.uses()).isEqualTo(2);
    }

    @Test
    @DisplayName("Deep copy keeps a parked record's mark of an ability a resolution made")
    void deepCopyKeepsMadeByResolutionMark() {
        StackEntry record = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Reflexive ability", List.of());
        record.setParkedAtStackDoor(true);
        record.setMadeByResolution(true);
        gd.queueInteraction(new com.github.laxika.magicalvibes.model.PermanentChoiceContext.AttackTriggerTarget(
                new SerraAngel(), player1.getId(), List.of(), null, player1.getId(), null, null)
                .withTriggerRecord(record));

        GameData copy = gd.simulationCopy();
        var copied = (com.github.laxika.magicalvibes.model.PermanentChoiceContext.AttackTriggerTarget)
                copy.pendingInteractions.getFirst();

        assertThat(copied.triggerRecord()).isNotSameAs(record);
        assertThat(copied.triggerRecord().isMadeByResolution()).isTrue();
        copied.triggerRecord().setMadeByResolution(false);
        assertThat(record.isMadeByResolution()).isTrue();
    }

    @Test
    @DisplayName("Deep copy gives a queued door choice its own record, with its planar source copied")
    void deepCopyGivesQueuedDoorChoiceItsOwnRecord() {
        StackEntry record = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Chaos trigger", List.of());
        record.setParkedAtStackDoor(true);
        record.setSourcePlanarObject(new com.github.laxika.magicalvibes.model.planar.PlanarObject(new SerraAngel(), 1));
        gd.queueInteraction(new com.github.laxika.magicalvibes.model.PermanentChoiceContext.AttackTriggerTarget(
                new SerraAngel(), player1.getId(), List.of(), null, player1.getId(), null, null)
                .withTriggerRecord(record));
        var original = (com.github.laxika.magicalvibes.model.PermanentChoiceContext.AttackTriggerTarget)
                gd.pendingInteractions.getFirst();

        GameData copy = gd.simulationCopy();
        var copied = (com.github.laxika.magicalvibes.model.PermanentChoiceContext.AttackTriggerTarget)
                copy.pendingInteractions.getFirst();

        assertThat(copied.triggerRecord()).isNotSameAs(original.triggerRecord());
        copied.triggerRecord().getSourcePlanarObject().getCounters()
                .put(com.github.laxika.magicalvibes.model.CounterType.CHARGE, 2);
        copied.triggerRecord().setParkedAtStackDoor(false);
        assertThat(original.triggerRecord().getSourcePlanarObject().getCounters()).isEmpty();
        assertThat(original.triggerRecord().isParkedAtStackDoor()).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps a triggered ability on the stack released by the stack door")
    void deepCopyKeepsTriggeredEntryReleasedToStack() {
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Attack trigger", List.of());
        gd.stack.add(entry);

        GameData copy = gd.simulationCopy();

        assertThat(copy.stack.getFirst()).isNotSameAs(entry);
        assertThat(copy.stack.getFirst().isReleasedToStack()).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps whether a gift was promised for a stack entry")
    void deepCopyKeepsPromisedGift() {
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Enters ability", List.of());
        entry.setGiftPromised(true);
        gd.stack.add(entry);

        GameData copy = gd.simulationCopy();

        assertThat(copy.stack.getFirst().isGiftPromised()).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps whether a parked ability's attacking source caused it, independently")
    void deepCopyKeepsTriggeredBySourceAttacking() {
        StackEntry record = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Attack trigger", List.of());
        record.setParkedAtStackDoor(true);
        record.setTriggeredBySourceAttacking(true);
        TestStackDoor.handOff(gd, record);
        gd.queueInteraction(new com.github.laxika.magicalvibes.model.PermanentChoiceContext.AttackTriggerTarget(
                new SerraAngel(), player1.getId(), List.of(), null, player1.getId(), null, null)
                .withTriggerRecord(record));

        GameData copy = gd.simulationCopy();
        StackEntry copied = copy.stackEntriesAndTriggerRecords().getFirst();

        assertThat(copied.isTriggeredBySourceAttacking()).isTrue();
        copied.setTriggeredBySourceAttacking(false);
        assertThat(record.isTriggeredBySourceAttacking()).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps the library searches a stack entry began, and one begun on the copy stays in the copy")
    void deepCopyKeepsBegunLibrarySearchesIndependently() {
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Resolving spell", List.of());
        UUID topCardId = UUID.randomUUID();
        entry.recordBegunLibrarySearch(new LibrarySearchScope(player1.getId(), player1.getId(), Set.of(topCardId)));
        gd.stack.add(entry);

        GameData copy = gd.simulationCopy();
        StackEntry copied = copy.stack.getFirst();
        copied.recordBegunLibrarySearch(new LibrarySearchScope(player1.getId(), player1.getId(), null));
        copied.recordBegunLibrarySearch(new LibrarySearchScope(player1.getId(), player2.getId(), Set.of()));

        assertThat(copy.stack.getFirst().getBegunLibrarySearches()).hasSize(2);
        assertThat(entry.getBegunLibrarySearches())
                .containsExactly(new LibrarySearchScope(player1.getId(), player1.getId(), Set.of(topCardId)));
    }

    @Test
    @DisplayName("Deep copy keeps a stack entry's step results, and a step recorded on the copy stays in the copy")
    void deepCopyKeepsStepResultsIndependently() {
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Resolving spell", List.of());
        UUID drawnCardId = UUID.randomUUID();
        entry.recordStep(StepKind.DRAW, StepOutcome.ofObjects(List.of(drawnCardId), List.of(player1.getId())));
        gd.stack.add(entry);

        GameData copy = gd.simulationCopy();
        StackEntry copied = copy.stack.getFirst();
        copied.recordStep(StepKind.DRAW, StepOutcome.NONE);
        copied.addToStep(StepKind.DEAL_DAMAGE, new StepOutcome(3, List.of(), List.of(player2.getId())));

        assertThat(entry.getResolutionResults().outcome(StepKind.DRAW).objectIds()).containsExactly(drawnCardId);
        assertThat(entry.getResolutionResults().outcome(StepKind.DEAL_DAMAGE)).isEqualTo(StepOutcome.NONE);
        assertThat(copied.getResolutionResults().outcome(StepKind.DEAL_DAMAGE).amount()).isEqualTo(3);
    }

    @Test
    @DisplayName("Deep copy keeps the entry counters granted to a spell, and a grant on the copy stays in the copy")
    void deepCopyKeepsSpellEntryCounterGrantsIndependently() {
        StackEntry spell = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Creature spell", List.of());
        spell.grantEntryCounters(CounterType.PLUS_ONE_PLUS_ONE, 2);
        spell.getGrantedEntryCounterAmounts().add(new StackEntry.EntryCounterAmount(
                CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1), player1.getId()));
        gd.stack.add(spell);

        GameData copy = gd.simulationCopy();
        StackEntry copied = copy.stack.getFirst();
        copied.grantEntryCounters(CounterType.PLUS_ONE_PLUS_ONE, 1);
        copied.getGrantedEntryCounterAmounts().clear();

        assertThat(spell.getGrantedEntryCounters()).containsEntry(CounterType.PLUS_ONE_PLUS_ONE, 2);
        assertThat(spell.getGrantedEntryCounterAmounts()).hasSize(1);
        assertThat(copied.getGrantedEntryCounters()).containsEntry(CounterType.PLUS_ONE_PLUS_ONE, 3);
    }

    @Test
    @DisplayName("The simulation copy of an ability keeps whether its targets may be shared")
    void deepCopyKeepsWhetherAnAbilitysTargetsMayBeShared() {
        StackEntry ability = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new GrizzlyBears(),
                player1.getId(), "Two target creatures", List.of(), 0);
        ability.setSharedTargetsAllowed(true);
        gd.stack.add(ability);

        assertThat(gd.simulationCopy().stack.getFirst().isSharedTargetsAllowed()).isTrue();
    }

    @Test
    @DisplayName("A permanent's copy keeps the counters it was instructed to enter with, independently of the original")
    void permanentCopyKeepsInstructedEntryCountersIndependently() {
        Permanent entering = new Permanent(new GrizzlyBears());
        entering.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, 2);

        Permanent copied = new Permanent(entering);
        copied.enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, 1);

        assertThat(entering.takeInstructedEntryCounters()).containsExactly(Map.entry(CounterType.PLUS_ONE_PLUS_ONE, 2));
        assertThat(copied.takeInstructedEntryCounters()).containsExactly(Map.entry(CounterType.PLUS_ONE_PLUS_ONE, 3));
    }

    @Test
    @DisplayName("A permanent's copy keeps who put it onto the battlefield")
    void permanentCopyKeepsWhoPutItOntoTheBattlefield() {
        Permanent entering = new Permanent(new GrizzlyBears());
        entering.setPutOntoBattlefieldBy(player2.getId());

        assertThat(new Permanent(entering).getPutOntoBattlefieldBy()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("Deep copy gives an open choice of what an entering creature attacks its own entering permanent")
    void deepCopyCopiesEntryAttackTargetEnteringPermanent() {
        Permanent entering = new Permanent(new GrizzlyBears());
        entering.enterAttacking(true);
        var side = new AttackTargetRestriction.Side(player2.getId(), true);
        entering.setEntryAttackSide(side);
        gd.interaction.beginInteraction(new PendingInteraction.PermanentChoice(player1.getId(), List.of(), List.of(),
                new PermanentChoiceContext.EntryAttackTarget(player1.getId(), new BattlefieldEntryRequest(
                        player1.getId(), entering, Set.of(), List.of(), 0, false, List.of())), ""));

        var copied = (PermanentChoiceContext.EntryAttackTarget)
                gd.simulationCopy().interaction.permanentChoiceContext();
        copied.entryRequest().permanent().setAttackTarget(player2.getId());

        assertThat(copied.entryRequest().permanent().getEntryAttackSide()).isEqualTo(side);
        assertThat(entering.getAttackTarget()).isNull();
    }

    @Test
    @DisplayName("Deep copy gives an open devour choice its own entering permanent")
    void deepCopyCopiesDevourChoiceEnteringPermanent() {
        Permanent entering = new Permanent(new GrizzlyBears());
        BattlefieldEntryRequest request = new BattlefieldEntryRequest(player1.getId(), entering, Set.of(), List.of(),
                0, false, List.of());
        gd.interaction.beginInteraction(new PendingInteraction.MultiPermanentChoice(player1.getId(), List.of(),
                List.of(), List.of(), 0, new MultiPermanentChoiceContext.DevourSacrifice(new Fixed(1),
                        player1.getId(), request), "Devour"));

        GameData copy = gd.simulationCopy();
        var copiedContext = (MultiPermanentChoiceContext.DevourSacrifice)
                copy.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).context();
        copiedContext.entryRequest().permanent().enterWithCounters(CounterType.PLUS_ONE_PLUS_ONE, 2);
        copiedContext.entryRequest().permanent().setDevourInstancesResolved(1);

        assertThat(copiedContext.entryRequest().permanent().getId()).isEqualTo(entering.getId());
        assertThat(entering.takeInstructedEntryCounters()).isEmpty();
        assertThat(entering.getDevourInstancesResolved()).isZero();
    }

    @Test
    @DisplayName("Deep copy gives a choice continuation's stored devour answer its own entering permanent")
    void deepCopyCopiesContinuationReplayEnteringPermanent() {
        Permanent entering = new Permanent(new GrizzlyBears());
        BattlefieldEntryRequest request = new BattlefieldEntryRequest(player1.getId(), entering, Set.of(), List.of(),
                0, false, List.of());
        var choice = new PendingInteraction.MultiPermanentChoice(player1.getId(), List.of(), List.of(), List.of(), 0,
                new MultiPermanentChoiceContext.DevourSacrifice(new Fixed(1), player1.getId(), request), "Devour");
        List<UUID> answer = List.of(UUID.randomUUID());
        gd.pendingDeathReplacementChoiceReplay = new GameData.ContinuationReplay(player1, choice, answer);

        GameData copy = gd.simulationCopy();
        var copiedReplay = (GameData.ContinuationReplay) copy.pendingDeathReplacementChoiceReplay;
        var copiedContext = (MultiPermanentChoiceContext.DevourSacrifice)
                ((PendingInteraction.MultiPermanentChoice) copiedReplay.carrier()).context();
        copiedContext.entryRequest().permanent().setDevourInstancesResolved(1);

        assertThat(copiedReplay.player()).isSameAs(player1);
        assertThat(copiedReplay.answer()).isEqualTo(answer);
        assertThat(copiedContext.entryRequest().permanent().getId()).isEqualTo(entering.getId());
        assertThat(entering.getDevourInstancesResolved()).isZero();
    }

    @Test
    @DisplayName("Deep copy keeps an open cast step's stopped cast, its answers and the modes already chosen")
    void deepCopyKeepsOpenCastStep() {
        Card card = new GrizzlyBears();
        com.github.laxika.magicalvibes.model.CastRequest request =
                com.github.laxika.magicalvibes.model.CastRequest.forCard(card.getId())
                        .openSteps(java.util.EnumSet.of(com.github.laxika.magicalvibes.model.CastStep.MODES,
                                com.github.laxika.magicalvibes.model.CastStep.TARGETS))
                        .build();
        GameData.SpellCastReplay cast = new GameData.SpellCastReplay(player1, request, card.getId(), null, null,
                null, null, null, false, null);
        gd.interaction.beginInteraction(new PendingInteraction.ColorChoice(player1.getId(), null, null,
                new com.github.laxika.magicalvibes.model.ChoiceContext.CastStepChoice(cast,
                        com.github.laxika.magicalvibes.model.CastStep.MODES, card,
                        java.util.Map.of("Second mode", 1), List.of(0)),
                List.of("Second mode"), "Choose modes, or Done."));

        GameData copy = gd.simulationCopy();
        var copied = (com.github.laxika.magicalvibes.model.ChoiceContext.CastStepChoice)
                copy.interaction.activeInteraction(PendingInteraction.ColorChoice.class).context();

        assertThat(copied.step()).isEqualTo(com.github.laxika.magicalvibes.model.CastStep.MODES);
        assertThat(copied.answers()).containsExactlyEntriesOf(java.util.Map.of("Second mode", 1));
        assertThat(copied.chosenModes()).containsExactly(0);
        assertThat(copied.cast().castCardId()).isEqualTo(card.getId());
        assertThat(copied.cast().request().openSteps()).containsExactlyInAnyOrder(
                com.github.laxika.magicalvibes.model.CastStep.MODES,
                com.github.laxika.magicalvibes.model.CastStep.TARGETS);
    }

    @Test
    @DisplayName("Deep copy keeps the last-known keywords of a triggering permanent")
    void deepCopyKeepsLastKnownKeywordsOfTriggeringPermanent() {
        Permanent dying = new Permanent(new GrizzlyBears());
        dying.setLastKnownKeywords(Set.of(Keyword.LIFELINK));
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Death trigger", List.of());
        entry.setTriggeringPermanent(dying, new DepartedAttachments(List.of(), List.of(), java.util.Map.of()));
        gd.stack.add(entry);

        GameData copy = gd.simulationCopy();

        assertThat(copy.stack.getFirst().getTriggeringPermanentSnapshot().getLastKnownKeywords())
                .containsExactly(Keyword.LIFELINK);
    }

    @Test
    @DisplayName("Deep copy keeps a stack entry's per-card exile stays of a one-or-more event, independently")
    void deepCopyKeepsEventCardExileStaysIndependently() {
        UUID cardId = UUID.randomUUID();
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Exile trigger", List.of());
        entry.getEventCardExileEntryVersions().put(cardId, 3L);
        gd.stack.add(entry);

        GameData copy = gd.simulationCopy();
        StackEntry copied = copy.stack.getFirst();
        assertThat(copied.getEventCardExileEntryVersions()).containsEntry(cardId, 3L);
        copied.getEventCardExileEntryVersions().put(cardId, 4L);

        assertThat(copied.getEventCardExileEntryVersions()).isNotSameAs(entry.getEventCardExileEntryVersions());
        assertThat(entry.getEventCardExileEntryVersions()).containsEntry(cardId, 3L);
    }

    @Test
    @DisplayName("Deep copy keeps a permanent flipped")
    void deepCopyKeepsFlippedStatus() {
        Card front = new GrizzlyBears();
        Card half = new Card();
        half.setName("Flipped half");
        front.setFlippedHalf(half);
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, front);
        permanent.setFlipped(true);

        Permanent copied = gd.simulationCopy().playerBattlefields.get(player1.getId()).getLast();

        assertThat(copied.isFlipped()).isTrue();
        assertThat(copied.getCard()).isSameAs(half);
    }

    @Test
    @DisplayName("Deep copy keeps which ability a stack entry is of, how often its source had transformed, and that it went on the stack during a resolution")
    void deepCopyKeepsAbilityKeyTransformationsAndPutDuringResolution() {
        gd.resolvingEntry = new StackEntry(StackEntryType.SORCERY_SPELL, new GrizzlyBears(), player1.getId(),
                "Resolving spell", List.of());
        StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, new GrizzlyBears(), player1.getId(),
                "Spell cast during the resolution", List.of());
        entry.setResolutionCountKey("activated:1:ability");
        entry.setSourceTransformationsAsCreated(2);
        gd.stack.add(entry);

        StackEntry copied = gd.simulationCopy().stack.getFirst();

        assertThat(copied.isPutDuringResolution()).isTrue();
        assertThat(copied.getResolutionCountKey()).isEqualTo("activated:1:ability");
        assertThat(copied.getSourceTransformationsAsCreated()).isEqualTo(2);
    }

    @Test
    @DisplayName("Deep copy keeps the graveyard and exile stays of the cards a stack entry targets")
    void deepCopyKeepsTheStaysOfTargetCards() {
        GrizzlyBears inGraveyard = new GrizzlyBears();
        GrizzlyBears inExile = new GrizzlyBears();
        gd.markGraveyardEntry(inGraveyard);
        gd.addToExile(player1.getId(), inExile);
        long graveyardStay = gd.graveyardEntryVersion(inGraveyard.getId());
        long exileStay = gd.exileEntryVersions.get(inExile.getId());
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Trigger", List.of());
        entry.setTargetId(inExile.getId());
        entry.setTargetCardIds(List.of(inGraveyard.getId()));
        gd.stack.add(entry);
        gd.markGraveyardExit(inGraveyard.getId());
        gd.markGraveyardEntry(inGraveyard);
        gd.removeFromExile(inExile.getId());
        gd.addToExile(player1.getId(), inExile);

        StackEntry copied = gd.simulationCopy().stack.getFirst();

        assertThat(copied.isTargetCardSameGraveyardObject(inGraveyard.getId(), graveyardStay)).isTrue();
        assertThat(copied.isTargetCardSameGraveyardObject(inGraveyard.getId(),
                gd.graveyardEntryVersion(inGraveyard.getId()))).isFalse();
        assertThat(copied.isSameExiledObject(inExile.getId(), exileStay)).isTrue();
        assertThat(copied.isSameExiledObject(inExile.getId(), gd.exileEntryVersions.get(inExile.getId()))).isFalse();
    }

    @Test
    @DisplayName("Deep copy keeps a stack entry's triggering permanent and attachments, independently")
    void deepCopyKeepsTriggeringPermanentIndependently() {
        Permanent dying = new Permanent(new GrizzlyBears());
        dying.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        UUID auraCardId = UUID.randomUUID();
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Death trigger", List.of());
        entry.setTriggeringPermanent(dying, new DepartedAttachments(List.of(auraCardId), List.of(),
                java.util.Map.of(auraCardId, player2.getId())));
        gd.stack.add(entry);

        GameData copy = gd.simulationCopy();
        StackEntry copied = copy.stack.getFirst();
        copied.getTriggeringPermanentSnapshot().setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 5);

        assertThat(copied.getTriggeringPermanentSnapshot()).isNotSameAs(entry.getTriggeringPermanentSnapshot());
        assertThat(copied.getTriggeringAttachments().auraCardIds()).containsExactly(auraCardId);
        assertThat(copied.getTriggeringAttachments().auraCountControlledBy(player2.getId())).isEqualTo(1);
        assertThat(entry.triggeringPermanentCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(2);
    }

    @Test
    @DisplayName("Deep copy preserves the aliasing between the may-targeting entry and the suspended resolution entry")
    void deepCopyPreservesMayTargetingAliasing() {
        // CR 603.5 resolution-time targeting: the chosen target is set through
        // resolvedMayTargetingEntry and resolution resumes through
        // pendingEffectResolutionEntry — both must reference the same object.
        StackEntry suspended = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Test trigger", List.of());
        gd.pendingEffectResolutionEntry = suspended;
        gd.resolvedMayTargetingEntry = suspended;

        GameData copy = gd.simulationCopy();

        assertThat(copy.pendingEffectResolutionEntry).isNotSameAs(suspended);
        assertThat(copy.resolvedMayTargetingEntry).isSameAs(copy.pendingEffectResolutionEntry);
    }

    @Test
    @DisplayName("Deep copy keeps distinct may-targeting and suspended resolution entries independent")
    void deepCopyKeepsDistinctResolutionEntriesIndependent() {
        gd.pendingEffectResolutionEntry = TestStackDoor.triggered(new GrizzlyBears(), player1.getId(), "Suspended", List.of());
        gd.resolvedMayTargetingEntry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Targeting", List.of());

        GameData copy = gd.simulationCopy();

        assertThat(copy.pendingEffectResolutionEntry).isNotSameAs(gd.pendingEffectResolutionEntry);
        assertThat(copy.resolvedMayTargetingEntry).isNotSameAs(gd.resolvedMayTargetingEntry);
        assertThat(copy.resolvedMayTargetingEntry).isNotSameAs(copy.pendingEffectResolutionEntry);
    }

    @Test
    @DisplayName("Deep copy keeps a parked resolution, its nested resolution, its set-aside flags and a parked spell's stack object linked")
    void deepCopyKeepsParkedResolutionsLinked() {
        // A sorcery that asked a question is parked, still on the stack, behind the nested resolution of the accepted
        // option, which is itself parked behind one more that waits for an answer.
        StackEntry spell = new StackEntry(
                StackEntryType.SORCERY_SPELL, new GrizzlyBears(), player1.getId(), "Parked spell", List.of());
        StackEntry firstNested = TestStackDoor.triggered(new GrizzlyBears(), player2.getId(), "First option", List.of());
        StackEntry secondNested = TestStackDoor.triggered(new SerraAngel(), player2.getId(), "Second option", List.of());
        gd.stack.add(spell);
        gd.parkedOuterResolutions.push(new GameData.ParkedResolution(spell, 2, firstNested, true, true));
        gd.parkedOuterResolutions.push(new GameData.ParkedResolution(firstNested, 1, secondNested));
        gd.pendingEffectResolutionEntry = secondNested;

        GameData copy = gd.simulationCopy();

        assertThat(copy.parkedOuterResolutions).hasSize(2);
        GameData.ParkedResolution inner = copy.parkedOuterResolutions.pop();
        GameData.ParkedResolution outer = copy.parkedOuterResolutions.pop();
        assertThat(inner.nested()).isSameAs(copy.pendingEffectResolutionEntry).isNotSameAs(secondNested);
        assertThat(inner.index()).isEqualTo(1);
        assertThat(inner.entry()).isSameAs(outer.nested()).isNotSameAs(firstNested);
        assertThat(outer.index()).isEqualTo(2);
        assertThat(outer.rerunsCurrentEffect()).isTrue();
        assertThat(outer.resolvingMayEffectFromStack()).isTrue();
        assertThat(inner.rerunsCurrentEffect()).isFalse();
        assertThat(inner.resolvingMayEffectFromStack()).isFalse();
        assertThat(outer.entry()).isSameAs(copy.stack.getLast()).isNotSameAs(spell);
        assertThat(gd.parkedOuterResolutions).hasSize(2);
    }

    @Test
    @DisplayName("Deep copy keeps a \"during that combat\" effect waiting for its combat phase independently")
    void deepCopyKeepsADuringThatCombatEffectIndependently() {
        FloatingContinuousEffect scheduled = gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Bumi, Unleashed",
                null, player1.getId(), OnlyMatchingCreaturesCanAttackThisCombatEffect.lands(), null,
                Duration.duringCombatPhase(2)));

        GameData copy = gd.simulationCopy();

        assertThat(copy.scheduledFloatingEffects).containsExactly(scheduled);
        assertThat(copy.floatingEffects).doesNotContain(scheduled);
        copy.replaceScheduledFloatingEffects(effect -> true, effect -> effect.withDuration(
                effect.duration().laterCombatPhase(1)));
        assertThat(copy.scheduledFloatingEffects).singleElement()
                .satisfies(effect -> assertThat(effect.duration().combatPhase()).isEqualTo(3));
        assertThat(gd.scheduledFloatingEffects).containsExactly(scheduled);
    }

    @Test
    @DisplayName("Deep copy preserves turn-scoped counters independently")
    void deepCopyPreservesTurnScopedCounters() {
        UUID p1 = player1.getId();
        LifeHistoryFixtures.lostLife(gd, p1, 6);
        FloatingCombatRules.skipNext(gd, p1, SkipKind.COMBAT_PHASE, 2);
        gd.lastClashWonByController.put(p1, true);
        gd.turnRecords.permanentTypesCastFromGraveyard.put(p1, new HashSet<>(Set.of(CardType.CREATURE)));
        gd.payLandDrop(p1);

        GameData copy = gd.simulationCopy();

        // These persist until cleanup, so a copy taken mid-turn must carry them.
        assertThat(LifeHistory.lifeLost(copy.turnHistory(), p1)).isEqualTo(6);
        assertThat(copy.skipNextCount(p1, SkipKind.COMBAT_PHASE)).isEqualTo(2);
        assertThat(copy.lastClashWonByController).containsEntry(p1, true);
        assertThat(copy.turnRecords.permanentTypesCastFromGraveyard.get(p1)).containsExactly(CardType.CREATURE);
        assertThat(copy.landDropsUsedThisTurn(p1)).isEqualTo(1);

        // Independent — simulating a turn must not write back into the real game.
        LifeHistoryFixtures.lostLife(copy, p1, 99);
        copy.turnRecords.permanentTypesCastFromGraveyard.get(p1).add(CardType.LAND);
        copy.payLandDrop(p1);
        assertThat(LifeHistory.lifeLost(gd.turnHistory(), p1)).isEqualTo(6);
        assertThat(gd.landDropsUsedThisTurn(p1)).isEqualTo(1);
        assertThat(gd.turnRecords.permanentTypesCastFromGraveyard.get(p1)).containsExactly(CardType.CREATURE);
    }

    @Test
    @DisplayName("Deep copy knows what happened this combat")
    void deepCopyKnowsWhatHappenedThisCombat() {
        UUID attackerId = UUID.randomUUID();
        gd.recordEarlierThisTurn(new AttackEvent(player1.getId(), List.of(attackerId),
                Map.of(attackerId, player2.getId()), List.of(), Map.of(attackerId, UUID.randomUUID()), Map.of()));

        GameData copy = gd.simulationCopy();

        // Aradesh, the Founder's intervening "if" reads it again as its ability resolves in the simulated combat.
        assertThat(CombatHistory.enlisted(copy.turnHistory(), attackerId)).isTrue();
        copy.recordEarlierThisTurn(new TurnEvent.StepEnded(TurnStep.END_OF_COMBAT, player1.getId()));
        assertThat(CombatHistory.enlisted(copy.turnHistory(), attackerId)).isFalse();
        assertThat(CombatHistory.enlisted(gd.turnHistory(), attackerId)).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps the snapshots of permanents leaving together, on copied permanents")
    void deepCopyKeepsSnapshotsOfPermanentsLeavingTogether() {
        Permanent leaving = new Permanent(new Card());
        UUID permanentId = leaving.getId();
        TriggeredAbility ability = new TriggeredAbility(Triggers.creatureDies(ObjectRelation.ANY),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE));
        gd.leavingTogether.put(permanentId,
                new DepartureSnapshot(leaving, UUID.randomUUID(), true, Map.of(), List.of(ability)));

        GameData copy = gd.simulationCopy();

        assertThat(copy.leavingTogether.get(permanentId).grantedZoneChangeAbilities()).containsExactly(ability);
        assertThat(copy.leavingTogether.get(permanentId).permanent()).isNotSameAs(leaving);
        copy.leavingTogether.clear();
        assertThat(gd.leavingTogether).containsKey(permanentId);
    }

    @Test
    @DisplayName("Deep copy keeps a paused entry batch's graveyard return riders, on copied permanents")
    void deepCopyKeepsAPausedEntryBatchsReturnRiders() {
        UUID playerId = UUID.randomUUID();
        Card card = new GrizzlyBears();
        Permanent prepared = new Permanent(card);
        GraveyardReturnRiders riders = GraveyardReturnRiders.of(ReturnCardFromGraveyardEffect.builder()
                .destination(GraveyardChoiceDestination.BATTLEFIELD).returnAll(true).grantHaste(true).build())
                .preparedWith(true);
        gd.pendingBattlefieldEntryBatch = new PermanentChoiceContext.AuraEntryBatchChoice(List.of(
                new BattlefieldEntryCard(playerId, playerId, card, Zone.GRAVEYARD, null)
                        .withPreparedPermanent(prepared, List.of())
                        .withReturnRiders(riders)), List.of(), false);

        GameData copy = gd.simulationCopy();

        BattlefieldEntryCard copied = copy.pendingBattlefieldEntryBatch.remaining().getFirst();
        assertThat(copied.returnRiders()).isEqualTo(riders);
        assertThat(copied.preparedPermanent()).isNotSameAs(prepared);
        assertThat(copied.preparedPermanent().getId()).isEqualTo(prepared.getId());
    }

    @Test
    @DisplayName("Deep copy keeps tokens that wait to enter, and the creation they go on with, on copied permanents")
    void deepCopyKeepsTokensWaitingToEnter() {
        UUID playerId = UUID.randomUUID();
        Permanent token = new Permanent(new GrizzlyBears());
        CreateTokenEffect blueprint = new CreateTokenEffect("Bear", 2, 2, CardColor.GREEN,
                List.of(CardSubtype.BEAR), Set.of(), Set.of());
        PendingTokenEntry waiting = PendingTokenEntry.of(new TokenCreationEvent(playerId, 1, Set.of(), blueprint, 2, 2,
                "LEA", List.of(), true), List.of(new BattlefieldEntryRequest(playerId, token, Set.of(), List.of(), 0,
                false, List.of())));
        gd.pendingBattlefieldEntryBatch = new PermanentChoiceContext.AuraEntryBatchChoice(List.of(), List.of(), false,
                List.of(), waiting);
        gd.answeredTokenEntry = waiting;

        GameData copy = gd.simulationCopy();

        for (PendingTokenEntry copied : List.of(copy.pendingBattlefieldEntryBatch.tokenEntry(),
                copy.answeredTokenEntry)) {
            assertThat(copied.event()).isEqualTo(waiting.event());
            assertThat(copied.tokenIds()).containsExactly(token.getId());
            assertThat(copied.entriesInOrder().getFirst().permanent()).isNotSameAs(token);
            assertThat(copied.entriesInOrder().getFirst().permanent().getId()).isEqualTo(token.getId());
        }
    }

    @Test
    @DisplayName("Deep copy preserves held simultaneous discard, exile and hand-put choices independently")
    void deepCopyPreservesHeldSimultaneousChoices() {
        UUID playerId = UUID.randomUUID();
        Card card = new GrizzlyBears();
        gd.deferredDiscardChooserId = playerId;
        gd.deferredDiscardSelections.add(new EachPlayerRummageState.SelectedDiscard(playerId, card.getId(), true));
        gd.pendingDiscards.add(new PendingDiscard(playerId, List.of(card), true, List.of(card.getId()), Map.of(),
                null, null));
        gd.stagedHandExiles.add(new StagedHandExile(playerId, card, null));
        gd.holdingHandBattlefieldPuts = true;
        gd.heldHandBattlefieldPuts.add(new BattlefieldEntryCard(playerId, playerId, card, Zone.HAND, null));

        GameData copy = gd.simulationCopy();

        assertThat(copy.deferredDiscardChooserId).isEqualTo(playerId);
        assertThat(copy.deferredDiscardSelections).containsExactlyElementsOf(gd.deferredDiscardSelections);
        assertThat(copy.pendingDiscards).containsExactlyElementsOf(gd.pendingDiscards);
        assertThat(copy.stagedHandExiles).containsExactlyElementsOf(gd.stagedHandExiles);
        assertThat(copy.holdingHandBattlefieldPuts).isTrue();
        assertThat(copy.heldHandBattlefieldPuts).containsExactlyElementsOf(gd.heldHandBattlefieldPuts);
        copy.deferredDiscardSelections.clear();
        copy.pendingDiscards.clear();
        copy.stagedHandExiles.clear();
        copy.heldHandBattlefieldPuts.clear();
        assertThat(gd.deferredDiscardSelections).hasSize(1);
        assertThat(gd.pendingDiscards).hasSize(1);
        assertThat(gd.stagedHandExiles).hasSize(1);
        assertThat(gd.heldHandBattlefieldPuts).hasSize(1);
    }

    @Test
    @DisplayName("Deep copy preserves spell-cast payment tracking independently")
    void deepCopyPreservesSpellCastPaymentTracking() {
        UUID cardId = UUID.randomUUID();
        gd.spellCastManaSpent.put(cardId, 5);
        gd.spellCastColorsSpent.put(cardId, EnumSet.of(ManaColor.RED, ManaColor.BLUE));
        EnumMap<ManaColor, Integer> spentByColor = new EnumMap<>(ManaColor.class);
        spentByColor.put(ManaColor.RED, 2);
        gd.spellCastManaSpentByColor.put(cardId, spentByColor);
        EnumMap<ManaColor, Integer> spentOnX = new EnumMap<>(ManaColor.class);
        spentOnX.put(ManaColor.GREEN, 2);
        gd.spellCastManaSpentOnX.put(cardId, spentOnX);

        GameData copy = gd.simulationCopy();

        assertThat(copy.spellCastManaSpent).containsEntry(cardId, 5);
        assertThat(copy.spellCastColorsSpent.get(cardId)).containsExactlyInAnyOrder(ManaColor.RED, ManaColor.BLUE);
        assertThat(copy.spellCastManaSpentByColor.get(cardId)).containsEntry(ManaColor.RED, 2);
        assertThat(copy.spellCastManaSpentOnX.get(cardId)).containsEntry(ManaColor.GREEN, 2);

        // Independent — the nested EnumSet/EnumMap are copied, not aliased.
        copy.spellCastColorsSpent.get(cardId).add(ManaColor.WHITE);
        copy.spellCastManaSpentByColor.get(cardId).put(ManaColor.RED, 7);
        copy.spellCastManaSpentOnX.get(cardId).put(ManaColor.GREEN, 7);
        assertThat(gd.spellCastColorsSpent.get(cardId)).containsExactlyInAnyOrder(ManaColor.RED, ManaColor.BLUE);
        assertThat(gd.spellCastManaSpentByColor.get(cardId)).containsEntry(ManaColor.RED, 2);
        assertThat(gd.spellCastManaSpentOnX.get(cardId)).containsEntry(ManaColor.GREEN, 2);
    }

    @Test
    @DisplayName("Deep copy preserves until-end-of-turn casting permissions independently")
    void deepCopyPreservesUntilEndOfTurnPermissions() {
        UUID cardId = UUID.randomUUID();
        gd.addFloatingEffect(FloatingContinuousEffect.onCard("Past in Flames", null, player1.getId(),
                GrantedCardAbilityEffect.of(GrantedCardAbilityEffect.Ability.FLASHBACK), cardId, Zone.GRAVEYARD,
                Duration.UNTIL_END_OF_TURN));
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Bosium Strip", null, player1.getId(),
                new MayCastTopInstantOrSorceryFromGraveyardUntilEndOfTurnEffect(), player1.getId(),
                Duration.UNTIL_END_OF_TURN));

        GameData copy = gd.simulationCopy();

        assertThat(copy.hasGrantedCardAbility(cardId, GrantedCardAbilityEffect.Ability.FLASHBACK)).isTrue();
        assertThat(copy.hasFloatingEffectOnPlayer(player1.getId(),
                MayCastTopInstantOrSorceryFromGraveyardUntilEndOfTurnEffect.class)).isTrue();

        copy.endFloatingEffectsOnCard(cardId);
        copy.floatingEffectsOnPlayer(player1.getId(), MayCastTopInstantOrSorceryFromGraveyardUntilEndOfTurnEffect.class)
                .forEach(copy::endFloatingEffect);
        assertThat(gd.hasGrantedCardAbility(cardId, GrantedCardAbilityEffect.Ability.FLASHBACK)).isTrue();
        assertThat(gd.hasFloatingEffectOnPlayer(player1.getId(),
                MayCastTopInstantOrSorceryFromGraveyardUntilEndOfTurnEffect.class)).isTrue();
    }

    @Test
    @DisplayName("Deep copy preserves next-spell flash grants independently")
    void deepCopyPreservesNextSpellFlashGrants() {
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Quicken", null, player1.getId(),
                new GrantFlashToNextMatchingSpellEffect(new CardTypePredicate(CardType.SORCERY)), player1.getId(),
                Duration.UNTIL_MATCHING_SPELL_CAST));

        GameData copy = gd.simulationCopy();

        assertThat(copy.floatingEffectsOnPlayer(player1.getId(), GrantFlashToNextMatchingSpellEffect.class))
                .hasSize(1);

        copy.floatingEffectsOnPlayer(player1.getId(), GrantFlashToNextMatchingSpellEffect.class)
                .forEach(copy::endFloatingEffect);
        assertThat(gd.floatingEffectsOnPlayer(player1.getId(), GrantFlashToNextMatchingSpellEffect.class))
                .hasSize(1);
    }

    @Test
    @DisplayName("Deep copy preserves next-creature-spell empowerments independently")
    void deepCopyPreservesNextCreatureSpellEmpowerments() {
        EmpowerNextCreatureSpellThisTurnEffect empowerment = new EmpowerNextCreatureSpellThisTurnEffect(true, 1);
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer("Savage Summoning", null, player1.getId(),
                empowerment, player1.getId(), Duration.UNTIL_MATCHING_SPELL_CAST));

        GameData copy = gd.simulationCopy();

        assertThat(copy.floatingPlayerEffects(player1.getId(), EmpowerNextCreatureSpellThisTurnEffect.class))
                .containsExactly(empowerment);

        copy.floatingEffectsOnPlayer(player1.getId(), EmpowerNextCreatureSpellThisTurnEffect.class)
                .forEach(copy::endFloatingEffect);
        assertThat(gd.floatingPlayerEffects(player1.getId(), EmpowerNextCreatureSpellThisTurnEffect.class))
                .containsExactly(empowerment);
    }

    @Test
    @DisplayName("Deep copy preserves a pending departure batch independently")
    void deepCopyPreservesPendingDepartureBatch() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new SerraAngel());
        Permanent bears = gd.playerBattlefields.get(player1.getId()).getFirst();
        Permanent angel = gd.playerBattlefields.get(player2.getId()).getFirst();
        Permanent bearsSnapshot = new Permanent(bears);
        bearsSnapshot.setLastKnownPower(2);
        bearsSnapshot.setLastKnownToughness(2);
        UUID ownerStackEntryId = UUID.randomUUID();
        MoveOutcome toHand = new MoveOutcome("0", GameText.plain("Return it to its owner's hand"),
                Destination.hand(), List.of());
        DepartureBatch batch = DepartureBatch.of(List.of(
                        new DepartureIntent(bears.getId(), DepartureCause.STATE_BASED_DESTROY),
                        new DepartureIntent(angel.getId(), DepartureCause.SACRIFICE,
                                new Destination.Graveyard(player1.getId()))))
                .withDestructionAnswer(bears.getId(), "INTRINSIC")
                .withStage(DepartureStage.CHOOSE)
                .withSnapshot(new DepartureSnapshot(bearsSnapshot, player1.getId(), true,
                        Map.of(Keyword.PERSIST, 0, Keyword.UNDYING, 0), List.of()))
                .withOutcome(bears.getId(), toHand)
                .awaitingAnswer(angel.getId())
                .ownedBy(ownerStackEntryId);
        gd.pendingDepartureBatch = batch;

        GameData copy = gd.simulationCopy();

        DepartureBatch copied = copy.pendingDepartureBatch;
        assertThat(copied).isNotNull().isNotSameAs(batch);
        assertThat(copied)
                .usingRecursiveComparison()
                .withEqualsForType((a, b) -> a.getId().equals(b.getId())
                        && Objects.equals(a.getLastKnownPower(), b.getLastKnownPower())
                        && Objects.equals(a.getLastKnownToughness(), b.getLastKnownToughness()), Permanent.class)
                .isEqualTo(batch);
        assertThat(copied.isAwaitingAnswer()).isTrue();
        assertThat(copied.ownerStackEntryId()).isEqualTo(ownerStackEntryId);
        Permanent copiedSnapshot = copied.snapshots().get(bears.getId()).permanent();
        assertThat(copiedSnapshot).isNotSameAs(bearsSnapshot);

        copiedSnapshot.setLastKnownPower(7);
        copy.pendingDepartureBatch = copied.withOutcome(angel.getId(), toHand)
                .withStage(DepartureStage.PERFORM);

        assertThat(gd.pendingDepartureBatch).isSameAs(batch);
        assertThat(batch.stage()).isEqualTo(DepartureStage.CHOOSE);
        assertThat(batch.awaitingAnswerIds()).containsExactly(angel.getId());
        assertThat(batch.outcomes()).containsOnlyKeys(bears.getId());
        assertThat(bearsSnapshot.getLastKnownPower()).isEqualTo(2);
    }

    @Test
    @DisplayName("Deep copy keeps the resolution that made a delayed move, so the copy's next resolution makes another")
    void deepCopyPreservesTheResolutionThatScheduledADelayedAction() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        gd.resolutionOrdinal = 7;
        DelayedPermanentActions.scheduleOwn(gd, player1.getId(), bears, new DelayedPermanentAction(
                bears.getId(), DelayedPermanentActionKind.EXILE_AT_END_STEP), ActivePlayer.ANY);

        GameData copy = gd.simulationCopy();

        assertThat(copy.resolutionOrdinal).isEqualTo(7);
        assertThat(DelayedPermanentMoves.abilities(copy)).singleElement()
                .satisfies(delayed -> assertThat(delayed.referents().madeByResolution()).isEqualTo(7));

        copy.resolutionOrdinal++;
        DelayedPermanentActions.scheduleOwn(copy, player1.getId(), bears, new DelayedPermanentAction(
                bears.getId(), DelayedPermanentActionKind.EXILE_AT_END_STEP), ActivePlayer.ANY);

        assertThat(gd.resolutionOrdinal).isEqualTo(7);
        assertThat(DelayedPermanentMoves.abilities(gd)).hasSize(1);
        assertThat(DelayedPermanentMoves.abilities(copy)).hasSize(2).last()
                .satisfies(delayed -> assertThat(delayed.referents().madeByResolution()).isEqualTo(8));
    }

    @Test
    @DisplayName("Deep copy gives an open choice of several permanents its own resolving stack entry")
    void deepCopyCopiesTheEntryOfAMultiPermanentChoice() {
        StackEntry resolving = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Tap ability", List.of());
        gd.interaction.beginInteraction(new PendingInteraction.MultiPermanentChoice(player1.getId(), List.of(),
                List.of(), List.of(), 1, new MultiPermanentChoiceContext.TapSubtypeBoost(null, resolving), "Tap"));

        var copied = (MultiPermanentChoiceContext.TapSubtypeBoost) gd.simulationCopy().interaction
                .activeInteraction(PendingInteraction.MultiPermanentChoice.class).context();
        copied.damageEntry().setXValue(3);

        assertThat(resolving.getXValue()).isZero();
    }

    @Test
    @DisplayName("Deep copy keeps the parked record of a target-player-then-graveyard-cards choice independently")
    void deepCopyKeepsTheRecordOfATargetPlayerGraveyardChoiceIndependently() {
        StackEntry record = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Enters ability", List.of());
        gd.interaction.beginInteraction(new PendingInteraction.PermanentChoice(player1.getId(), List.of(), List.of(),
                new PermanentChoiceContext.TargetPlayerGraveyardCardsTrigger(record.getCard(), player1.getId(), record,
                        com.github.laxika.magicalvibes.model.effect.ShuffleTargetCardsFromGraveyardIntoLibraryEffect
                                .fromTargetPlayersGraveyard(null, 0)), ""));

        GameData copy = gd.simulationCopy();
        var copied = (PermanentChoiceContext.TargetPlayerGraveyardCardsTrigger) copy.interaction.permanentChoiceContext();
        copied.record().setXValue(3);

        assertThat(copied.record()).isNotSameAs(record);
        assertThat(record.getXValue()).isZero();
    }

    @Test
    @DisplayName("Deep copy keeps the stays of Auras put into graveyards for not being attached")
    void deepCopyKeepsUnattachedAuraStaysIndependently() {
        java.util.UUID aura = java.util.UUID.randomUUID();
        gd.unattachedAuraGraveyardStays.put(aura, 4L);

        GameData copy = gd.simulationCopy();
        copy.unattachedAuraGraveyardStays.put(java.util.UUID.randomUUID(), 5L);

        assertThat(copy.unattachedAuraGraveyardStays).containsEntry(aura, 4L);
        assertThat(gd.unattachedAuraGraveyardStays).containsOnlyKeys(aura);
    }

    @Test
    @DisplayName("Deep copy keeps where an \"unless\" payment's payers stand, and answering on the copy leaves the original's")
    void deepCopyKeepsTheUnlessAnswerIndependently() {
        StackEntry entry = TestStackDoor.triggered(new SerraAngel(), player1.getId(), "Ward trigger", List.of());
        entry.setUnlessAnswer(com.github.laxika.magicalvibes.model.UnlessAnswer.asking(0,
                List.of(player1.getId(), player2.getId())).answered(true));
        gd.stack.add(entry);

        GameData copy = gd.simulationCopy();
        StackEntry copied = copy.stack.getFirst();

        assertThat(copied.unlessAnswer(0).anyPaid()).isTrue();
        assertThat(copied.unlessAnswer(0).remainingPayers()).containsExactly(player2.getId());
        copied.setUnlessAnswer(copied.unlessAnswer(0).answered(false));
        copied.clearUnlessAnswer(0);
        assertThat(copied.unlessAnswer(0)).isNull();
        assertThat(entry.unlessAnswer(0).remainingPayers()).containsExactly(player2.getId());
    }

    @Test
    @DisplayName("Deep copy keeps how a cast from hand waiting for its graveyard targets is finished")
    void deepCopyKeepsHandCastCompletion() {
        java.util.function.BiConsumer<GameData, StackEntry> completion = (game, spell) -> { };
        gd.graveyardTargetOperation.handCastCompletion = completion;

        assertThat(gd.simulationCopy().graveyardTargetOperation.handCastCompletion).isSameAs(completion);
    }

    @Test
    @DisplayName("Deep copy keeps the physical card and Adventure flag of a hand cast waiting for its graveyard targets")
    void deepCopyKeepsHandCastPhysicalCardAndAdventure() {
        Card physicalCard = new GrizzlyBears();
        gd.graveyardTargetOperation.physicalCard = physicalCard;
        gd.graveyardTargetOperation.castWithAdventure = true;

        GameData copy = gd.simulationCopy();

        assertThat(copy.graveyardTargetOperation.physicalCard).isSameAs(physicalCard);
        assertThat(copy.graveyardTargetOperation.castWithAdventure).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps every pending graveyard-target choice and resume field, in independent lists")
    void deepCopyKeepsPendingGraveyardTargetChoiceFields() {
        UUID cardId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        Permanent attacker = new Permanent(new GrizzlyBears());
        GraveyardTargetOperationState op = gd.graveyardTargetOperation;
        op.independentTargetGroupIndex = 1;
        op.independentTargetCardIds.add(cardId);
        op.independentTargetGroupSizes.add(2);
        op.spellXValueOverride = 3;
        op.chosenCreatureType = CardSubtype.ELF;
        op.totalManaValueCap = 4;
        op.onceEachTurnActionKey = "key";
        op.sourceAlternateCostAtTrigger = true;
        op.attackingPermanentSnapshots = List.of(attacker);
        op.attackedTargetId = otherId;
        op.chapterName = "Chapter II";
        op.resolutionTimeExileMatchingCardsResume =
                new GraveyardTargetOperationState.ExileMatchingCardsFromGraveyardAndLibraryContext(otherId, null);
        op.resolutionTimeExileOneOfEachCardTypeResume = true;
        op.resolutionTimeExileOneOfEachCardTypeChoiceMade = true;
        op.resolutionTimeExileOneOfEachCardTypeChosenCardIds = List.of(cardId);
        op.resolutionTimeWakeToSlaughterResume = true;
        op.wakeToSlaughterChosenCardId = cardId;
        op.resolutionTimeScroungeResume = true;
        op.scroungeChosenCardId = cardId;
        op.resolutionTimeDefendingPlayerChoosesCardFromGraveyardResume = true;
        op.defendingPlayerChoosesCardFromGraveyardChosenCardId = cardId;
        op.dawnbreakReclaimer = new GraveyardTargetOperationState.DawnbreakReclaimerContext(cardId, otherId, null,
                GraveyardTargetOperationState.DawnbreakReclaimerChoiceStage.CONTROLLER_CARD);

        GraveyardTargetOperationState copied = gd.simulationCopy().graveyardTargetOperation;

        assertThat(copied.independentTargetGroupIndex).isEqualTo(1);
        assertThat(copied.independentTargetCardIds).containsExactly(cardId);
        assertThat(copied.independentTargetGroupSizes).containsExactly(2);
        assertThat(copied.spellXValueOverride).isEqualTo(3);
        assertThat(copied.chosenCreatureType).isEqualTo(CardSubtype.ELF);
        assertThat(copied.totalManaValueCap).isEqualTo(4);
        assertThat(copied.onceEachTurnActionKey).isEqualTo("key");
        assertThat(copied.sourceAlternateCostAtTrigger).isTrue();
        assertThat(copied.attackingPermanentSnapshots).doesNotContain(attacker)
                .extracting(Permanent::getId).containsExactly(attacker.getId());
        assertThat(copied.attackedTargetId).isEqualTo(otherId);
        assertThat(copied.chapterName).isEqualTo("Chapter II");
        assertThat(copied.resolutionTimeExileMatchingCardsResume).isEqualTo(op.resolutionTimeExileMatchingCardsResume);
        assertThat(copied.resolutionTimeExileOneOfEachCardTypeResume).isTrue();
        assertThat(copied.resolutionTimeExileOneOfEachCardTypeChoiceMade).isTrue();
        assertThat(copied.resolutionTimeExileOneOfEachCardTypeChosenCardIds).containsExactly(cardId);
        assertThat(copied.resolutionTimeWakeToSlaughterResume).isTrue();
        assertThat(copied.wakeToSlaughterChosenCardId).isEqualTo(cardId);
        assertThat(copied.resolutionTimeScroungeResume).isTrue();
        assertThat(copied.scroungeChosenCardId).isEqualTo(cardId);
        assertThat(copied.resolutionTimeDefendingPlayerChoosesCardFromGraveyardResume).isTrue();
        assertThat(copied.defendingPlayerChoosesCardFromGraveyardChosenCardId).isEqualTo(cardId);
        assertThat(copied.dawnbreakReclaimer).isEqualTo(op.dawnbreakReclaimer);

        copied.independentTargetCardIds.add(otherId);
        copied.independentTargetGroupSizes.add(5);
        assertThat(op.independentTargetCardIds).containsExactly(cardId);
        assertThat(op.independentTargetGroupSizes).containsExactly(2);
    }

    @Test
    @DisplayName("Deep copy keeps whether a collect-evidence choice pays an \"unless\" ransom")
    void deepCopyKeepsCollectEvidenceAsResolutionCost() {
        gd.graveyardTargetOperation.collectEvidenceAsResolutionCost = true;

        assertThat(gd.simulationCopy().graveyardTargetOperation.collectEvidenceAsResolutionCost).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps the replacements applied to the draws made in an independent map")
    void deepCopyKeepsReplacementsAppliedToDrawsIndependent() {
        UUID cardId = UUID.randomUUID();
        gd.turnRecords.replacementsAppliedToDraw.put(cardId, java.util.Set.of());

        GameData copy = gd.simulationCopy();
        copy.turnRecords.replacementsAppliedToDraw.clear();

        assertThat(gd.turnRecords.replacementsAppliedToDraw).containsOnlyKeys(cardId);
        assertThat(gd.simulationCopy().turnRecords.replacementsAppliedToDraw).containsOnlyKeys(cardId);
    }

    @Test
    @DisplayName("Deep copy keeps a token entry paused for an answer, which then ends in the copy with the copy's tokens")
    void deepCopyKeepsAPausedSimultaneousTokenEntryIndependently() {
        Permanent token = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        StackEntry parked = new StackEntry(
                StackEntryType.SORCERY_SPELL, new GrizzlyBears(), player1.getId(), "Parked spell", List.of());
        gd.pendingEffectResolutionEntry = parked;
        gd.resolvingEntry = parked;
        gd.effectResolutionDepth = 1;
        gd.waitingForSubgame = true;
        List<GameData> notifiedGames = new ArrayList<>();
        gd.beginSimultaneousTokenEntry();
        gd.simultaneousTokenEntry.entered().add(token);
        gd.notifyTokensEntered(notifiedGames::add);
        gd.endSimultaneousTokenEntry();
        gd.resolvingEntry = null;
        gd.effectResolutionDepth = 0;
        gd.waitingForSubgame = false;

        GameData copy = gd.simulationCopy();

        assertThat(copy.simultaneousTokenEntry.entered()).singleElement()
                .isNotSameAs(token).extracting(Permanent::getId).isEqualTo(token.getId());
        copy.endSimultaneousTokenEntryPausedIn(copy.pendingEffectResolutionEntry);
        assertThat(copy.simultaneousTokenEntry).isNull();
        assertThat(notifiedGames).containsExactly(copy);
        assertThat(gd.simultaneousTokenEntry).isNotNull();
    }

    @Test
    @DisplayName("Deep copy keeps a token entry's tokens off the battlefield, and the copy puts back its own copies of them")
    void deepCopyKeepsASimultaneousTokenEntrysHiddenTokensIndependently() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent token = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        gd.beginSimultaneousTokenEntry();
        gd.simultaneousTokenEntry.entered().add(token);
        gd.hideSimultaneousTokenEntryTokens();

        GameData copy = gd.simulationCopy();
        copy.endSimultaneousTokenEntry();

        assertThat(copy.playerBattlefields.get(player1.getId())).extracting(Permanent::getId)
                .containsExactly(bears.getId(), token.getId());
        assertThat(copy.playerBattlefields.get(player1.getId()).get(1)).isNotSameAs(token);
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(bears);
        gd.endSimultaneousTokenEntry();
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(bears, token);
    }

    @Test
    @DisplayName("Deep copy keeps the mana spent on spells and permanents and the sunburst given to them")
    void deepCopyKeepsManaSpentAndGrantedSunburst() {
        com.github.laxika.magicalvibes.model.ManaSpentOnCast spent =
                new com.github.laxika.magicalvibes.model.ManaSpentOnCast(java.util.Map.of(
                        com.github.laxika.magicalvibes.model.ManaColor.BLUE, 2), 1, 0, 0, 0, 0);
        StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, new GrizzlyBears(),
                player1.getId(), "Spell", List.of());
        spell.setManaSpentOnCast(spent);
        spell.setGrantedSunburst(2);
        gd.stack.add(spell);
        Permanent permanent = new Permanent(new GrizzlyBears());
        permanent.setManaSpentOnCast(spent);
        permanent.setGrantedSunburst(1);
        gd.playerBattlefields.get(player1.getId()).add(permanent);

        GameData copy = gd.simulationCopy();

        assertThat(copy.stack.getFirst().getManaSpentOnCast()).isEqualTo(spent);
        assertThat(copy.stack.getFirst().getGrantedSunburst()).isEqualTo(2);
        Permanent copied = copy.playerBattlefields.get(player1.getId()).getLast();
        assertThat(copied.getManaSpentOnCast()).isEqualTo(spent);
        assertThat(copied.getGrantedSunburst()).isEqualTo(1);
    }

    @Test
    @DisplayName("Deep copy keeps which creatures took part in the first-strike damage step independently")
    void deepCopyKeepsFirstStrikeStepCreaturesIndependently() {
        UUID creatureId = UUID.randomUUID();
        gd.combatRecords.creaturesInFirstStrikeStep.add(creatureId);

        GameData copy = gd.simulationCopy();
        assertThat(copy.combatRecords.creaturesInFirstStrikeStep).containsExactly(creatureId);
        copy.combatRecords.creaturesInFirstStrikeStep.clear();

        assertThat(gd.combatRecords.creaturesInFirstStrikeStep).containsExactly(creatureId);
    }

    @Test
    @DisplayName("Deep copy keeps how far the turn's combat got and whether it had a declare blockers step")
    void deepCopyKeepsCombatStepProgress() {
        gd.reachCombatStep(TurnStep.DECLARE_BLOCKERS);
        gd.combatRecords.declareBlockersStep = true;

        GameData copy = gd.simulationCopy();
        assertThat(copy.turnRecords.furthestCombatSteps).containsValue(TurnStep.DECLARE_BLOCKERS);
        assertThat(copy.combatRecords.declareBlockersStep).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps which phases of the turn each player took independently")
    void deepCopyKeepsPhasesOfEachPlayer() {
        gd.activePlayerId = player1.getId();
        PhaseFixtures.begin(gd, StepTrigger.Moment.BEGINNING_OF_COMBAT);
        gd.activePlayerId = player2.getId();
        PhaseFixtures.begin(gd, StepTrigger.Moment.BEGINNING_OF_COMBAT);

        GameData copy = gd.simulationCopy();
        assertThat(copy.isFirstCombatPhase()).isTrue();
        assertThat(copy.combatPhasesThisTurn()).isEqualTo(2);
        PhaseFixtures.begin(copy, StepTrigger.Moment.BEGINNING_OF_COMBAT);

        assertThat(copy.isFirstCombatPhase()).isFalse();
        assertThat(gd.isFirstCombatPhase()).isTrue();
        assertThat(gd.combatPhasesThisTurn()).isEqualTo(2);
    }

    @Test
    @DisplayName("Deep copy keeps the creatures tapped for mana during the current declaration independently")
    void deepCopyKeepsDeclarationMana() {
        UUID creatureId = UUID.randomUUID();
        gd.combatRecords.tappedForManaDuringDeclaration.add(creatureId);
        gd.combatRecords.declarationCostsMana = true;

        GameData copy = gd.simulationCopy();
        assertThat(copy.combatRecords.tappedForManaDuringDeclaration).containsExactly(creatureId);
        assertThat(copy.combatRecords.declarationCostsMana).isTrue();
        copy.clearDeclarationMana();

        assertThat(gd.combatRecords.tappedForManaDuringDeclaration).containsExactly(creatureId);
    }

    @Test
    @DisplayName("Deep copy keeps whose phases are still to come in the Runed Terror sequence")
    void deepCopyKeepsSequentialPhases() {
        UUID otherId = UUID.randomUUID();
        gd.activePlayerId = UUID.randomUUID();
        gd.orderedPlayerIds.clear();
        gd.orderedPlayerIds.addAll(List.of(gd.activePlayerId, otherId));
        gd.takePhasesSequentially(TurnStep.POSTCOMBAT_MAIN);

        GameData copy = gd.simulationCopy();

        assertThat(copy.turnRecords.upcomingPhases.isSequential()).isTrue();
        assertThat(copy.turnRecords.upcomingPhases.phases()).extracting(UpcomingPhase::playerId)
                .containsExactly(otherId, gd.activePlayerId, otherId);
    }

    @Test
    @DisplayName("Deep copy keeps that players get priority in the current cleanup step")
    void deepCopyKeepsThatTheCleanupStepGivesPriority() {
        gd.turnRecords.cleanupStepGivesPriority = true;

        assertThat(gd.simulationCopy().turnRecords.cleanupStepGivesPriority).isTrue();
    }

    @Test
    @DisplayName("Deep copy keeps the phases still to come in the turn independently")
    void deepCopyKeepsUpcomingPhasesIndependently() {
        gd.currentStep = TurnStep.POSTCOMBAT_MAIN;
        PhaseFixtures.addCombatPhases(gd, 1);

        GameData copy = gd.simulationCopy();
        assertThat(PhaseFixtures.upcomingPhases(copy))
                .containsExactly(TurnStep.BEGINNING_OF_COMBAT, TurnStep.END_STEP);
        copy.turnRecords.upcomingPhases.enterNext(TurnStep.POSTCOMBAT_MAIN);

        assertThat(PhaseFixtures.upcomingPhases(gd)).hasSize(2);
        assertThat(gd.turnRecords.upcomingPhases.current()).isNull();
    }

    @Test
    @DisplayName("Deep copy keeps the timestamps of the cards in graveyards independently")
    void deepCopyKeepsGraveyardTimestampsIndependently() {
        Card card = new Card();
        gd.markGraveyardEntry(card);
        long timestamp = gd.graveyardTimestamp(card.getId());

        GameData copy = gd.simulationCopy();
        assertThat(copy.graveyardTimestamp(card.getId())).isEqualTo(timestamp).isPositive();
        copy.markGraveyardExit(card.getId());

        assertThat(copy.graveyardTimestamp(card.getId())).isZero();
        assertThat(gd.graveyardTimestamp(card.getId())).isEqualTo(timestamp);
    }

    @Test
    @DisplayName("Deep copy keeps a reversed turn order and the seats behind it, independently")
    void deepCopyKeepsReversedTurnOrder() {
        List<UUID> seats = gd.seatingOrder();
        gd.reverseTurnOrder();

        GameData copy = gd.simulationCopy();
        assertThat(copy.seatingOrder()).isEqualTo(seats);
        copy.reverseTurnOrder();

        assertThat(copy.orderedPlayerIds).isEqualTo(seats);
        assertThat(copy.seatingOrder()).isEqualTo(seats);
        assertThat(gd.orderedPlayerIds).isNotEqualTo(seats);
        assertThat(gd.seatingOrder()).isEqualTo(seats);
    }

    @Test
    @DisplayName("The owners of permanents that left the battlefield are copied")
    void deepCopyCopiesDepartedPermanentOwners() {
        UUID departedId = UUID.randomUUID();
        gd.turnRecords.departedPermanentOwnerIds.put(departedId, player1.getId());

        GameData copy = gd.simulationCopy();
        copy.turnRecords.departedPermanentOwnerIds.clear();

        assertThat(gd.turnRecords.departedPermanentOwnerIds).containsEntry(departedId, player1.getId());
        assertThat(gd.simulationCopy().turnRecords.departedPermanentOwnerIds).containsEntry(departedId, player1.getId());
    }

    @Test
    @DisplayName("A copy taken in the middle of a spell's choices finishes the spell as the live game does")
    void copyMidChoiceFinishesTheSpellAsTheLiveGame() {
        harness.setHand(player1, List.of(new StealTheShow()));
        harness.setHand(player2, List.of(new GrizzlyBears(), new SerraAngel()));
        harness.setLibrary(player2, List.of(new SerraAngel(), new GrizzlyBears(), new GrizzlyBears()));
        harness.addMana(player1, com.github.laxika.magicalvibes.model.ManaColor.RED, 3);
        harness.castModalSorceryWithModes(player1, 0, 1, 2, new int[]{0}, List.of(player2.getId()), null);
        harness.passBothPriorities();
        harness.handleXValueChosen(player2, 2);
        harness.handleCardChosen(player2, 0);

        GameData copy = gd.simulationCopy();
        harness.getGameService().handleInteractionAnswer(copy, player2, new InteractionAnswer.CardIndexChosen(0));

        assertThat(names(copy.playerHands.get(player2.getId()))).containsExactly("Serra Angel", "Grizzly Bears");
        assertThat(copy.stack).isEmpty();
        assertThat(copy.pendingEffectResolutionEntry).isNull();
        assertThat(copy.interaction.isAwaitingInput()).isFalse();
        assertThat(names(gd.playerHands.get(player2.getId()))).hasSize(1);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();

        harness.handleCardChosen(player2, 0);

        assertThat(names(copy.playerHands.get(player2.getId())))
                .isEqualTo(names(gd.playerHands.get(player2.getId())));
        assertThat(names(copy.playerGraveyards.get(player1.getId())))
                .isEqualTo(names(gd.playerGraveyards.get(player1.getId())));
        assertThat(copy.playerDecks.get(player2.getId())).hasSameSizeAs(gd.playerDecks.get(player2.getId()));
        assertThat(copy.currentStep).isEqualTo(gd.currentStep);
        assertThat(copy.priorityPassedBy).isEqualTo(gd.priorityPassedBy);
    }

    private static List<String> names(List<Card> cards) {
        return cards.stream().map(Card::getName).toList();
    }
}
