package com.github.laxika.magicalvibes.service.trigger.pipeline;

import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CopySpellOrAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.rules.SpellEvent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.trigger.AbilityTrigger;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetCollector;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.TriggeringSpellMatches;
import com.github.laxika.magicalvibes.model.filter.StackEntrySharesNameWithCardExiledWithSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.model.effect.CopyImprintedCardAndMayCastCopyEffect;
import com.github.laxika.magicalvibes.model.condition.ControllerTurn;

import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.SpellFilter;
import com.github.laxika.magicalvibes.model.trigger.SpellTrigger;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.filter.CardIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.ManaSpentToCast;
import com.github.laxika.magicalvibes.model.amount.SpellsCastBeforeTriggeringSpellThisTurn;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.amount.TriggeringSpellModeCount;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryAndOrGraveyardForCardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtTriggerTimeEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerReturnsCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.GivePoisonCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.TriggerCondition;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.CopyTriggeringSpellEffect;
import com.github.laxika.magicalvibes.model.effect.GrantAbilityToNextSpellThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.CopyControllerCastSpellEffect;
import com.github.laxika.magicalvibes.model.effect.CopyControllerActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.CascadeEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedControllerSpellCastTriggerEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttacking;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerOtherThanTriggeringPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.effect.ConditionContext;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueEqualsEventValuePredicate;

@ExtendWith(MockitoExtension.class)
class SpellTriggersTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private GameLogService gameLogService;

    @Mock
    private AmountEvaluationService amountEvaluationService;
    @Mock
    private ConditionEvaluationService conditionEvaluationService;

    @Mock
    private TargetLegalityService targetLegalityService;

    @Mock
    private com.github.laxika.magicalvibes.service.effect.GraveyardTargetingSupport graveyardTargetingSupport;
    @Mock
    private TriggerTargetCollector triggerTargetCollector;
    @Mock
    private TriggerIndex triggerIndex;

    @InjectMocks
    private SpellTriggers sut;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);

        // An ability without an event condition triggers on its event.
        lenient().when(conditionEvaluationService.eventConditionMet(any(), any(com.github.laxika.magicalvibes.model.trigger.TriggerOptions.class), any()))
                .thenAnswer(invocation -> invocation.<com.github.laxika.magicalvibes.model.trigger.TriggerOptions>
                        getArgument(1).eventCondition() == null);
        lenient().when(conditionEvaluationService.eventConditionMet(any(), any(com.github.laxika.magicalvibes.model.TriggeredAbility.class), any()))
                .thenAnswer(invocation -> invocation.<com.github.laxika.magicalvibes.model.TriggeredAbility>getArgument(1).options().eventCondition() == null);
        // The collector hands every ability to the stack door, which builds its entry.
        org.springframework.test.util.ReflectionTestUtils.setField(sut, "triggeredAbilityStackService",
                new com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService(conditionEvaluationService, gameQueryService, graveyardTargetingSupport, gameLogService, org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.ZoneChangeRequests.class), org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers.class), org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService.class), amountEvaluationService, predicateEvaluationService,
                        triggerTargetCollector));
    }

    // ===== Helpers =====

    private static Card createCard(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        return card;
    }

    private static Card createCard(String name, CardColor color) {
        Card card = createCard(name);
        card.setColor(color);
        return card;
    }

    private static Card createInstant(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.INSTANT);
        return card;
    }

    private static Permanent createPermanent(String name) {
        return new Permanent(createCard(name));
    }

    private SpellTriggers.SpellMatch match(Permanent perm, UUID controllerId, CardEffect effect) {
        return new SpellTriggers.SpellMatch(gd, perm, controllerId, perm != null ? perm.getCard() : null, null, null,
                null);
    }

    /** The ability of {@code trigger}, a filtered cast trigger, and {@code effects}, as the spell-cast collector judges it. */
    private static CastAbility castAbility(SpellTrigger trigger, CardEffect... effects) {
        return CastAbility.of(new TriggeredAbility(trigger, effects), trigger.filter());
    }

    /** A cast ability of {@code filter} and {@code effects}, with no intervening "if" or target filter of its own. */
    private static CastAbility authored(SpellFilter filter, List<CardEffect> effects) {
        return new CastAbility(filter, effects, null, null);
    }

    /** The match of {@code ability}'s source, its first effect the matched effect. */
    private SpellTriggers.SpellMatch match(Permanent perm, UUID controllerId, CastAbility ability) {
        return match(perm, controllerId, ability.effects().getFirst());
    }

    /** Every spell matches every spell filter the collector checks, as cast and in the turn's spell history. */
    private void everySpellMatches() {
        lenient().when(predicateEvaluationService.matchesCardPredicateForAbility(
                any(Card.class), any(), any(), eq(gd), any(UUID.class), any(), any()))
                .thenReturn(true);
        lenient().when(predicateEvaluationService.matchesCardPredicate(
                any(Card.class), any(), isNull(), eq(gd), any(UUID.class)))
                .thenReturn(true);
    }

    @Nested
    @DisplayName("a first-spell-each-turn cast trigger choosing another target player")
    class FirstSpellCastTrigger {

        /** The Lord of Pain's ability: "their first spell each turn", "choose another target player". */
        private CastAbility lordOfPainAbility() {
            SpellTrigger trigger = Triggers.playerCastsSpell().nthThisTurn(1);
            return new CastAbility(trigger.filter(),
                    List.of(DealDamageEffect.to(Subjects.targetPlayer(), new TargetSpellManaValue())),
                    null, new PlayerPredicateTargetFilter(new PlayerOtherThanTriggeringPlayerPredicate(),
                            "Target must be another player"));
        }

        @Test
        @DisplayName("tracks the first spell independently for each player, its target choice knowing the caster")
        void tracksEachPlayerIndependentlyAndCarriesTheCaster() {
            Permanent perm = createPermanent("The Lord of Pain");
            CastAbility ability = lordOfPainAbility();
            Card player1Spell = createCard("Player 1 Spell");
            Card player2Spell = createCard("Player 2 Spell");
            everySpellMatches();

            castEarlierThisTurn(gd, player1Id, player1Spell);
            boolean player1Result = sut.collectCastAbility(match(perm, player1Id, ability), ability,
                    new SpellEvent.Cast(player1Spell, player1Id, Zone.HAND, null), false);
            castEarlierThisTurn(gd, player2Id, player2Spell);
            boolean player2Result = sut.collectCastAbility(match(perm, player1Id, ability), ability,
                    new SpellEvent.Cast(player2Spell, player2Id, Zone.HAND, null), false);

            assertThat(player1Result).isTrue();
            assertThat(player2Result).isTrue();
            var pending = gd.pendingInteractions.stream()
                    .filter(PermanentChoiceContext.AttackTriggerTarget.class::isInstance)
                    .map(PermanentChoiceContext.AttackTriggerTarget.class::cast)
                    .toList();
            assertThat(pending).extracting(PermanentChoiceContext.AttackTriggerTarget::triggeringPlayerId)
                    .containsExactly(player1Id, player2Id);
            assertThat(pending).allSatisfy(queued -> assertThat(queued.triggerRecord().getTargetFilter())
                    .isEqualTo(ability.targetFilter()));
        }

        @Test
        @DisplayName("does not trigger for a player's later spell")
        void ignoresLaterSpell() {
            Permanent perm = createPermanent("The Lord of Pain");
            CastAbility ability = lordOfPainAbility();
            Card firstSpell = createCard("First Spell");
            Card secondSpell = createCard("Second Spell");
            everySpellMatches();

            castEarlierThisTurn(gd, player1Id, firstSpell);
            sut.collectCastAbility(match(perm, player1Id, ability), ability,
                    new SpellEvent.Cast(firstSpell, player1Id, Zone.HAND, null), false);
            castEarlierThisTurn(gd, player1Id, secondSpell);

            boolean result = sut.collectCastAbility(match(perm, player1Id, ability), ability,
                    new SpellEvent.Cast(secondSpell, player1Id, Zone.HAND, null), false);

            assertThat(result).isFalse();
            assertThat(gd.pendingInteractions).filteredOn(PermanentChoiceContext.AttackTriggerTarget.class::isInstance)
                    .hasSize(1);
        }
    }

    @Test
    @DisplayName("A \"when you next activate a loyalty ability\" delayed ability triggers on its controller's next one only")
    void delayedActivationAbilityTriggersOnTheNextMatchingActivationOnly() {
        Card maker = createCard("Jaya's Phoenix");
        TemporaryGlobalTriggeredAbility next = TemporaryGlobalTriggeredAbility.nextThisTurn(player1Id, maker,
                new TriggeredAbility(Triggers.youActivateAbility().withKind(AbilityTrigger.AbilityKind.LOYALTY),
                        CopySpellOrAbilityEffect.triggering()), null);
        gd.temporaryGlobalTriggeredAbilities.add(next);
        when(triggerIndex.delayedAbilities(gd))
                .thenAnswer(invocation -> List.copyOf(gd.temporaryGlobalTriggeredAbilities));
        Card walker = createCard("Chandra");
        ActivatedAbility loyalty = new ActivatedAbility(1, List.of(new DrawCardEffect(1)), "+1: Draw a card.");
        ActivatedAbility tap = new ActivatedAbility(true, null, List.of(new DrawCardEffect(1)), "{T}: Draw a card.");
        StackEntry loyaltyEntry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, walker, player1Id,
                "Chandra's ability", List.of(new DrawCardEffect(1)));

        sut.trigger(gd, new SpellEvent.Activated(player1Id, loyaltyEntry, tap, null, player1Id, false, 0, false));
        sut.trigger(gd, new SpellEvent.Activated(player2Id, loyaltyEntry, loyalty, null, player2Id, false, 0, false));
        assertThat(gd.stack).isEmpty();

        sut.trigger(gd, new SpellEvent.Activated(player1Id, loyaltyEntry, loyalty, null, player1Id, false, 0, false));
        sut.trigger(gd, new SpellEvent.Activated(player1Id, loyaltyEntry, loyalty, null, player1Id, false, 0, false));

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(maker);
            assertThat(entry.getControllerId()).isEqualTo(player1Id);
            assertThat(entry.getTriggeringActivatedAbility()).isSameAs(loyalty);
            assertThat(entry.isMadeByResolution()).isTrue();
        });
        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    @DisplayName("Each conspire and casualty cost paid is its own \"copy it\" ability of the spell (CR 702.78a, 702.153a)")
    void eachCopyCostPaidIsItsOwnAbilityOfTheSpell() {
        Card spell = createInstant("Barkshell Blessing");
        gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Barkshell Blessing", List.of()));

        sut.trigger(gd, new SpellEvent.Cast(spell, player1Id, Zone.HAND, null, false, false, 2, 1, 0, 0));

        List<StackEntry> abilities = gd.stack.subList(1, gd.stack.size());
        assertThat(abilities).hasSize(3).allSatisfy(entry -> {
            assertThat(entry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(entry.getCard()).isSameAs(spell);
            assertThat(entry.getControllerId()).isEqualTo(player1Id);
            assertThat(entry.getEffectsToResolve()).singleElement().isInstanceOf(CopyControllerCastSpellEffect.class);
        });
        assertThat(abilities).extracting(StackEntry::getDescription).containsExactly(
                "Copy Barkshell Blessing (Conspire)", "Copy Barkshell Blessing (Conspire)",
                "Copy Barkshell Blessing (Casualty)");
    }

    @Test
    @DisplayName("Each mana that copies the ability it is spent on makes one copy of the activated ability (CR 603.7a)")
    void eachManaThatCopiesAnAbilityMakesOneCopy() {
        Card source = createCard("Prodigal Sorcerer");
        ActivatedAbility ability = new ActivatedAbility(true, null, List.of(new DrawCardEffect(1)), "{T}: Draw a card.");
        StackEntry abilityEntry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, source, player1Id,
                "Prodigal Sorcerer's ability", List.of(new DrawCardEffect(1)));

        sut.trigger(gd, new SpellEvent.Activated(player1Id, abilityEntry, ability, null, player1Id, false, 0, false,
                2));

        assertThat(gd.stack).hasSize(2).allSatisfy(entry -> {
            assertThat(entry.getCard()).isSameAs(source);
            assertThat(entry.getEffectsToResolve()).singleElement()
                    .isInstanceOf(CopyControllerActivatedAbilityEffect.class);
        });
    }

    @Test
    @DisplayName("\"The next creature spell you cast this turn has cascade\" is the spell's cascade and is used up by it")
    void nextSpellKeywordGrantIsTheSpellsAbilityAndIsUsedUp() {
        everySpellMatches();
        Card maker = createCard("Sloppity Bilepiper");
        TemporaryGlobalTriggeredAbility next = TemporaryGlobalTriggeredAbility.nextThisTurn(player1Id, maker,
                GrantAbilityToNextSpellThisTurnEffect.cascade(new CardTypePredicate(CardType.CREATURE)).grantedAbility(), null);
        gd.temporaryGlobalTriggeredAbilities.add(next);
        when(triggerIndex.delayedAbilities(gd))
                .thenAnswer(invocation -> List.copyOf(gd.temporaryGlobalTriggeredAbilities));
        Card spell = createCard("Grizzly Bears");
        gd.stack.add(new StackEntry(StackEntryType.CREATURE_SPELL, spell, player1Id, "Grizzly Bears", List.of()));

        sut.trigger(gd, new SpellEvent.Cast(spell, player1Id, Zone.HAND, null));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getCard()).isSameAs(spell);
        assertThat(gd.stack.getLast().getEffectsToResolve()).singleElement().isInstanceOf(CascadeEffect.class);
        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    @DisplayName("A delayed ability's \"this creature\" filter reads its maker's source as it last existed once it has left")
    void delayedAbilityFilterReadsItsDepartedSourceAsItLastExisted() {
        everySpellMatches();
        Permanent loki = createPermanent("Loki Laufeyson");
        loki.setLastKnownPower(3);
        gd.departedPermanentSnapshots.put(loki.getCard().getId(), loki);
        TemporaryGlobalTriggeredAbility next = TemporaryGlobalTriggeredAbility.nextThisTurn(player1Id, loki.getCard(),
                RegisterDelayedControllerSpellCastTriggerEffect.nextThisTurn(null, List.of(new CopyTriggeringSpellEffect()))
                        .withStackEntryFilter(new StackEntryManaValueAtMostSourcePowerPredicate()).delayedAbility(),
                loki.getId());
        gd.temporaryGlobalTriggeredAbilities.add(next);
        when(triggerIndex.delayedAbilities(gd))
                .thenAnswer(invocation -> List.copyOf(gd.temporaryGlobalTriggeredAbilities));
        Card spell = createInstant("Lightning Bolt");
        gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Lightning Bolt", List.of()));
        when(targetLegalityService.matchesStackEntryPredicate(eq(gd), any(StackEntry.class),
                any(StackEntryManaValueAtMostSourcePowerPredicate.class), eq(player1Id), eq(loki), isNull(), eq(3), isNull()))
                .thenReturn(true);

        sut.trigger(gd, new SpellEvent.Cast(spell, player1Id, Zone.HAND, null));

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getCard()).isSameAs(loki.getCard());
        assertThat(gd.temporaryGlobalTriggeredAbilities).isEmpty();
    }

    @Test
    void referringToTheTriggeringSpellDoesNotMakeItADeclaredTarget() {
        Permanent source = createPermanent("Spell watcher");
        Card spell = createInstant("Triggering spell");
        var effect = authored(SpellFilter.ANY, List.of(BoostEffect.self(2, 2),
                new MayEffect(new com.github.laxika.magicalvibes.model.effect.ChooseNewTargetsForTargetSpellEffect(),
                        "Choose new targets?")));
        var context = new SpellEvent.Cast(spell, player1Id, Zone.HAND, null);
        when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spell), eq(null),
                eq(source.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(true);

        sut.collectCastAbility(match(source, player1Id, effect), effect, context, true);

        assertThat(gd.stack).hasSize(1);
        StackEntry triggeredAbility = gd.stack.getLast();
        assertThat(triggeredAbility.isNonTargeting()).isTrue();
        assertThat(triggeredAbility.getTriggeringCardId()).isEqualTo(spell.getId());
    }

    @Test
    void spellCastTriggerPreservesChosenX() {
        Permanent source = createPermanent("X source");
        Card spell = createInstant("X spell");
        StackEntry spellEntry = new StackEntry(StackEntryType.INSTANT_SPELL, spell,
                player1Id, "X spell", List.of(), 3, (UUID) null);
        gd.stack.add(spellEntry);
        var effect = authored(SpellFilter.ANY, List.of(new com.github.laxika.magicalvibes.model.effect.DrawCardEffect(new XValue())));
        when(predicateEvaluationService.matchesCardPredicateForAbility(spell, null,
                source.getOriginalCard().getId(), gd, player1Id, 3, null)).thenReturn(true);

        sut.collectCastAbility(match(source, player1Id, effect), effect,
                new SpellEvent.Cast(spell, player1Id, Zone.HAND, null), true);

        assertThat(gd.stack).hasSize(2);
        assertThat(gd.stack.getLast().getXValue()).isEqualTo(3);
    }

    @Test
    void secondSpellDamageRequestsATargetBeforeStacking() {
        Permanent perm = createPermanent("Second spell source");
        Card spell = createInstant("Spell");
        castEarlierThisTurn(gd, player1Id, spell);
        castEarlierThisTurn(gd, player1Id, spell);
        everySpellMatches();
        var effect = castAbility(Triggers.youCastSpell().nthThisTurn(2), DealDamageEffect.toAnyTarget(2));

        boolean result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                effect, new SpellEvent.Cast(spell, player1Id, Zone.HAND, null), true);

        assertThat(result).isTrue();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.peekPendingInteraction(PermanentChoiceContext.AttackTriggerTarget.class))
                .isNotNull();
    }

    @Nested
    @DisplayName("A cast trigger for the caster's first spell of the game — judged by every cast reader")
    class FirstSpellOfTheGame {

        private final DrawCardEffect draw = new DrawCardEffect(1);

        /** {@code caster}'s cast of {@code spell}, on the stack: their first spell of the game when {@code first}. */
        private SpellEvent.Cast cast(Card spell, UUID caster, boolean first) {
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, spell, caster, spell.getName(), List.of()));
            return new SpellEvent.Cast(spell, caster, Zone.HAND, null, false, first, 0, 0, 0, 0);
        }

        /** "Whenever you cast your first spell of the game, draw a card", functioning in {@code zones}. */
        private TriggeredAbility firstSpellAbility(AbilityZones zones) {
            return new TriggeredAbility(new TriggerCondition(Triggers.youCastSpell().firstThisGame(), zones), draw);
        }

        /** Casts a later spell, then the caster's first, and asserts only the first put the ability on the stack. */
        private void triggersOnTheFirstSpellOnly(Card source) {
            sut.trigger(gd, cast(createInstant("Later Spell"), player1Id, false));
            assertThat(gd.stack).hasSize(1);

            sut.trigger(gd, cast(createInstant("First Spell"), player1Id, true));
            assertThat(gd.stack).hasSize(3);
            assertThat(gd.stack.getLast().getCard()).isSameAs(source);
            assertThat(gd.stack.getLast().getEffectsToResolve()).containsExactly(draw);
        }

        @Test
        @DisplayName("A permanent's ability triggers on the caster's first spell of the game only")
        void permanentAbility() {
            Permanent perm = createPermanent("Chancellor Watcher");
            CastAbility ability = castAbility(Triggers.opponentCastsSpell().firstThisGame(), draw);
            everySpellMatches();

            boolean later = sut.collectCastAbility(match(perm, player1Id, ability), ability,
                    cast(createInstant("Later Spell"), player2Id, false), false);
            boolean first = sut.collectCastAbility(match(perm, player1Id, ability), ability,
                    cast(createInstant("First Spell"), player2Id, true), false);

            assertThat(later).isFalse();
            assertThat(first).isTrue();
            assertThat(gd.stack).hasSize(3);
            assertThat(gd.stack.getLast().getCard()).isSameAs(perm.getCard());
        }

        @Test
        @DisplayName("A delayed ability triggers on the caster's first spell of the game only")
        void delayedAbility() {
            Card source = createCard("Chancellor of the Annex");
            gd.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.forTheRestOfTheGame(player1Id,
                    source, new TriggeredAbility(Triggers.youCastSpell().firstThisGame(), draw)));
            when(triggerIndex.delayedAbilities(gd))
                    .thenAnswer(invocation -> List.copyOf(gd.temporaryGlobalTriggeredAbilities));
            everySpellMatches();

            triggersOnTheFirstSpellOnly(source);
        }

        @Test
        @DisplayName("A graveyard card's ability triggers on the caster's first spell of the game only")
        void graveyardAbility() {
            Card card = createCard("Graveyard Watcher");
            gd.playerGraveyards.put(player1Id, new ArrayList<>(List.of(card)));
            when(triggerIndex.graveyardAbilities(gd, card)).thenReturn(List.of(firstSpellAbility(AbilityZones.GRAVEYARD)));
            everySpellMatches();

            triggersOnTheFirstSpellOnly(card);
        }

        @Test
        @DisplayName("A hand card's ability triggers on the caster's first spell of the game only")
        void handAbility() {
            Card card = createCard("Hand Watcher");
            gd.playerHands.put(player1Id, new ArrayList<>(List.of(card)));
            when(triggerIndex.cardAbilities(gd, card)).thenReturn(List.of(firstSpellAbility(AbilityZones.HAND)));
            everySpellMatches();

            triggersOnTheFirstSpellOnly(card);
        }

        @Test
        @DisplayName("A command-zone card's ability triggers on the caster's first spell of the game only")
        void commandZoneAbility() {
            Card card = createCard("Command Zone Watcher");
            gd.playerCommandZones.put(player1Id, new ArrayList<>(List.of(card)));
            when(triggerIndex.cardAbilities(gd, card)).thenReturn(List.of(firstSpellAbility(AbilityZones.COMMAND)));
            everySpellMatches();

            triggersOnTheFirstSpellOnly(card);
        }
    }

    @Nested
    @DisplayName("A graveyard, hand or command-zone cast ability's spell filter — judged as any cast ability's")
    class ZoneCastFilter {

        private final DrawCardEffect draw = new DrawCardEffect(1);

        /** {@code player1}'s cast of {@code spell} from {@code castZone}, on the stack. */
        private SpellEvent.Cast cast(Card spell, Zone castZone) {
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, spell.getName(), List.of()));
            return new SpellEvent.Cast(spell, player1Id, castZone, null);
        }

        /** "{@code trigger}, draw a card", functioning in {@code zones}. */
        private TriggeredAbility ability(SpellTrigger trigger, AbilityZones zones) {
            return new TriggeredAbility(new TriggerCondition(trigger, zones), draw);
        }

        private Card inGraveyard(SpellTrigger trigger) {
            Card card = createCard("Graveyard Watcher");
            gd.playerGraveyards.put(player1Id, new ArrayList<>(List.of(card)));
            when(triggerIndex.graveyardAbilities(gd, card)).thenReturn(List.of(ability(trigger, AbilityZones.GRAVEYARD)));
            return card;
        }

        private Card inHand(SpellTrigger trigger) {
            Card card = createCard("Hand Watcher");
            gd.playerHands.put(player1Id, new ArrayList<>(List.of(card)));
            when(triggerIndex.cardAbilities(gd, card)).thenReturn(List.of(ability(trigger, AbilityZones.HAND)));
            return card;
        }

        private Card inCommandZone(SpellTrigger trigger) {
            Card card = createCard("Command Zone Watcher");
            gd.playerCommandZones.put(player1Id, new ArrayList<>(List.of(card)));
            when(triggerIndex.cardAbilities(gd, card)).thenReturn(List.of(ability(trigger, AbilityZones.COMMAND)));
            return card;
        }

        /** Records {@code spell} as {@code player1}'s cast this turn from {@code castZone}. */
        private void recordCast(Card spell, Zone castZone) {
            castEarlierThisTurn(gd, player1Id, spell, castZone);
        }

        /** Asserts the last cast put {@code source}'s ability on the stack above its spell. */
        private void assertTriggeredFrom(Card source) {
            assertThat(gd.stack.getLast().getCard()).isSameAs(source);
            assertThat(gd.stack.getLast().getEffectsToResolve()).containsExactly(draw);
        }

        @Test
        @DisplayName("A graveyard card's \"during an opponent's turn\" ability triggers only during an opponent's turn")
        void graveyardAbilityJudgesTheTurn() {
            Card card = inGraveyard(Triggers.youCastSpell().anySpell().duringOpponentsTurn());
            everySpellMatches();

            gd.activePlayerId = player1Id;
            sut.trigger(gd, cast(createInstant("Own Turn Spell"), Zone.HAND));
            assertThat(gd.stack).hasSize(1);

            gd.activePlayerId = player2Id;
            sut.trigger(gd, cast(createInstant("Opponent Turn Spell"), Zone.HAND));
            assertThat(gd.stack).hasSize(3);
            assertTriggeredFrom(card);
        }

        @Test
        @DisplayName("A graveyard card's \"second spell each turn\" ability counts only the casts from the zone it names")
        void graveyardAbilityCountsCastsFromItsZone() {
            Card card = inGraveyard(Triggers.youCastSpell().anySpell().castFrom(Zone.GRAVEYARD).nthThisTurn(2));
            everySpellMatches();
            Card handSpell = createInstant("Hand Spell");
            Card firstFlashback = createInstant("First Flashback");
            Card secondFlashback = createInstant("Second Flashback");
            recordCast(handSpell, Zone.HAND);
            recordCast(firstFlashback, Zone.GRAVEYARD);
            sut.trigger(gd, cast(firstFlashback, Zone.GRAVEYARD));
            assertThat(gd.stack).hasSize(1);

            recordCast(secondFlashback, Zone.GRAVEYARD);
            sut.trigger(gd, cast(secondFlashback, Zone.GRAVEYARD));
            assertThat(gd.stack).hasSize(3);
            assertTriggeredFrom(card);
        }

        @Test
        @DisplayName("A hand card's \"from anywhere other than your hand\" ability doesn't trigger on a spell cast from the hand")
        void handAbilityJudgesTheCastZone() {
            Card card = inHand(Triggers.youCastSpell().anySpell().notCastFrom(Zone.HAND));
            everySpellMatches();

            sut.trigger(gd, cast(createInstant("Hand Spell"), Zone.HAND));
            assertThat(gd.stack).hasSize(1);

            sut.trigger(gd, cast(createInstant("Flashback Spell"), Zone.GRAVEYARD));
            assertThat(gd.stack).hasSize(3);
            assertTriggeredFrom(card);
        }

        @Test
        @DisplayName("A command-zone card's \"during combat\" ability triggers only on a spell cast during combat")
        void commandZoneAbilityJudgesCombat() {
            Card card = inCommandZone(Triggers.youCastSpell().anySpell().duringCombat());
            everySpellMatches();

            gd.currentStep = TurnStep.PRECOMBAT_MAIN;
            sut.trigger(gd, cast(createInstant("Main Phase Spell"), Zone.HAND));
            assertThat(gd.stack).hasSize(1);

            gd.currentStep = TurnStep.DECLARE_BLOCKERS;
            sut.trigger(gd, cast(createInstant("Combat Spell"), Zone.HAND));
            assertThat(gd.stack).hasSize(3);
            assertTriggeredFrom(card);
        }

        @Test
        @DisplayName("A graveyard card's \"once for each time it was kicked\" ability fails loudly instead of triggering once")
        void graveyardAbilityRejectsEachKick() {
            inGraveyard(Triggers.youCastSpell().anySpell().eachKick());

            assertThatThrownBy(() -> sut.trigger(gd, cast(createInstant("Kicked Spell"), Zone.HAND)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Graveyard Watcher");
        }

        @Test
        @DisplayName("A hand card's ability given to the spell fails loudly instead of triggering as the card's own")
        void handAbilityRejectsGrantedToTheSpell() {
            inHand(Triggers.youCastSpell().anySpell().grantedToTheSpell());

            assertThatThrownBy(() -> sut.trigger(gd, cast(createInstant("Granted Spell"), Zone.HAND)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Hand Watcher");
        }
    }

    @Nested
    @DisplayName("ON_CONTROLLER_CASTS_SPELL — a cast trigger's event condition")
    class CastEventCondition {

        private CastAbility whileAttacking() {
            return CastAbility.of(new TriggeredAbility(Triggers.youCastSpell().anySpell(),
                    TriggerOptions.DEFAULT.withEventCondition(new SourceIsAttacking()),
                    new CopyTriggeringSpellEffect()), SpellFilter.ANY);
        }

        @Test
        @DisplayName("triggers when the event condition holds as the spell is cast, and doesn't check it again")
        void triggersWhileEventConditionHolds() {
            Permanent perm = createPermanent("Fire Lord Azula");
            Card spellCard = createInstant("Life Gain");
            StackEntry spellOnStack = new StackEntry(spellCard, player1Id);
            gd.stack.add(spellOnStack);
            everySpellMatches();
            when(conditionEvaluationService.isMet(eq(gd), eq(new SourceIsAttacking()), any())).thenReturn(true);
            CastAbility ability = whileAttacking();

            boolean result = sut.collectCastAbility(match(perm, player1Id, ability.effects().getFirst()), ability,
                    new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null), true);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(2);
            StackEntry trigger = gd.stack.getLast();
            assertThat(trigger.getEffectsToResolve()).containsExactly(new CopyTriggeringSpellEffect());
            assertThat(trigger.getTriggeringCardId()).isEqualTo(spellCard.getId());
            assertThat(trigger.getTriggeringSpellSnapshot().getCard()).isSameAs(spellCard);
        }

        @Test
        @DisplayName("does not trigger when the event condition is false as the spell is cast")
        void doesNotTriggerWhenEventConditionFails() {
            Permanent perm = createPermanent("Fire Lord Azula");
            Card spellCard = createInstant("Life Gain");
            gd.stack.add(new StackEntry(spellCard, player1Id));
            everySpellMatches();
            when(conditionEvaluationService.isMet(eq(gd), eq(new SourceIsAttacking()), any())).thenReturn(false);
            CastAbility ability = whileAttacking();

            boolean result = sut.collectCastAbility(match(perm, player1Id, ability.effects().getFirst()), ability,
                    new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null), true);

            assertThat(result).isFalse();
            assertThat(gd.stack).hasSize(1);
        }
    }

    @Nested
    @DisplayName("ON_ANY_PLAYER_CASTS_SPELL — a filtered cast trigger")
    class AnyPlayerSpellCastTrigger {

        @Test
        @DisplayName("puts triggered ability on stack when spell matches filter")
        void putsTriggeredAbilityOnStack() {
            Permanent perm = createPermanent("Shrine of Burning Rage");
            var innerEffect = PutCountersEffect.onSelf(CounterType.PLUS_ZERO_PLUS_ONE);
            var effect = authored(SpellFilter.ANY, List.of(innerEffect));
            Card spellCard = createCard("Lightning Bolt", CardColor.RED);
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(true);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    ctx, false);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(1);
            var stackEntry = gd.stack.getLast();
            assertThat(stackEntry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(stackEntry.getDescription()).contains("Shrine of Burning Rage");
            assertThat(stackEntry.getControllerId()).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("caster-relative turn gate ignores spells cast by the active player")
        void casterRelativeTurnGateUsesCastingPlayer() {
            Permanent perm = createPermanent("Vision");
            var effect = authored(SpellFilter.ANY.withTurn(SpellFilter.Turn.NOT_CASTERS),
                    List.of(BoostEffect.self(1, 1)));
            Card spellCard = createInstant("Opt");
            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any()))
                    .thenReturn(true);

            gd.activePlayerId = player1Id;
            boolean activeCasterResult = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null), false);

            assertThat(activeCasterResult).isFalse();
            assertThat(gd.stack).isEmpty();

            boolean nonActiveCasterResult = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null), false);

            assertThat(nonActiveCasterResult).isTrue();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("returns false when spell does not match filter")
        void returnsFalseWhenFilterDoesNotMatch() {
            Permanent perm = createPermanent("Shrine of Burning Rage");
            CardPredicate filter = new CardNamedPredicate("Test Filter");
            var innerEffect = PutCountersEffect.onSelf(CounterType.PLUS_ZERO_PLUS_ONE);
            var effect = authored(SpellFilter.ANY.withSpell(filter), List.of(innerEffect));
            Card spellCard = createCard("Grizzly Bears", CardColor.GREEN);
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(filter),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(false);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    ctx, false);

            assertThat(result).isFalse();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("binds a spell target to the spell that caused the trigger")
        void bindsSpellTargetToTriggeringSpell() {
            Permanent perm = createPermanent("Presence of the Master");
            var effect = authored(SpellFilter.ANY, List.of(new CounterSpellEffect()));
            Card spellCard = createCard("Angelic Chorus");
            StackEntry spellOnStack = new StackEntry(spellCard, player2Id);
            gd.stack.add(spellOnStack);
            var ctx = new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any()))
                    .thenReturn(true);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    ctx, false);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(2);
            StackEntry triggerEntry = gd.stack.getLast();
            assertThat(triggerEntry.getTargetId()).isEqualTo(spellCard.getId());
            assertThat(triggerEntry.getTargetZone()).isEqualTo(Zone.STACK);
        }

        @Test
        @DisplayName("uses self-targeting stack entry when resolved effect is self-targeting")
        void selfTargetingStackEntry() {
            Permanent perm = createPermanent("Some Permanent");
            var innerEffect = BoostEffect.self(1, 1);
            var effect = authored(SpellFilter.ANY, List.of(innerEffect));
            Card spellCard = createCard("Lightning Bolt", CardColor.RED);
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(true);

            sut.collectCastAbility(match(perm, player1Id, effect), effect, ctx, false);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getSourcePermanentId()).isEqualTo(perm.getId());
            assertThat(gd.stack.getLast().getTargetId()).isEqualTo(player1Id);
            assertThat(gd.stack.getLast().isNonTargeting()).isTrue();
        }

        @Test
        @DisplayName("an Aura's ability names the caster and keeps the Aura as it was, attachment included")
        void attachedSelfTargetingStackEntry() {
            Permanent aura = createPermanent("Predatory Hunger");
            Permanent host = createPermanent("Enchanted Creature");
            aura.setAttachedTo(host.getId());
            var innerEffect = new PutCountersEffect(Subjects.attached(), CounterType.PLUS_ONE_PLUS_ONE, 1);
            var effect = authored(SpellFilter.ANY, List.of(innerEffect));
            Card spellCard = createCard("Grizzly Bears");
            var ctx = new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(aura.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(true);

            sut.collectCastAbility(match(aura, player1Id, effect), effect, ctx, false);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getTargetId()).isEqualTo(player2Id);
            assertThat(gd.stack.getLast().isNonTargeting()).isTrue();
            assertThat(gd.stack.getLast().getSourcePermanentId()).isEqualTo(aura.getId());
            assertThat(gd.stack.getLast().getSourcePermanentSnapshot().getAttachedTo()).isEqualTo(host.getId());
        }

        @Test
        @DisplayName("an ability reading the mana spent keeps the spell, its mana spent recorded, as its triggering spell")
        void manaSpentAmountReadsTheTriggeringSpell() {
            Permanent perm = createPermanent("Aberrant Manawurm");
            var innerEffect = BoostEffect.self(new ManaSpentToCast(), new Fixed(0));
            var effect = authored(SpellFilter.ANY, List.of(innerEffect));
            Card spellCard = createCard("Lightning Bolt", CardColor.RED);
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);
            StackEntry spellOnStack = new StackEntry(spellCard, player1Id);
            spellOnStack.setManaSpentToCast(3);
            gd.stack.add(spellOnStack);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(true);

            sut.collectCastAbility(match(perm, player1Id, effect), effect, ctx, false);

            assertThat(gd.stack).hasSize(2);
            assertThat(gd.stack.getLast().getXValue()).isZero();
            assertThat(gd.stack.getLast().getTriggeringSpellSnapshot().getManaSpentToCast()).isEqualTo(3);
        }

        @Test
        @DisplayName("snapshots triggering spell mana value for EventValue counter amounts")
        void snapshotsTriggeringSpellManaValueForEventValueCounterAmounts() {
            Permanent perm = createPermanent("Chrome Host Seedshark");
            var innerEffect = new CreateXTokenWithXCountersEffect(
                    CreateTokenEffect.whiteSpirit(1), new EventValue(), CounterType.PLUS_ONE_PLUS_ONE);
            var effect = authored(SpellFilter.ANY, List.of(innerEffect));
            Card spellCard = createInstant("Divination");
            spellCard.setManaCost("{2}{U}");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(true);
            sut.collectCastAbility(match(perm, player1Id, effect), effect, ctx, true);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEventValue()).isEqualTo(3);
        }

        @Test
        @DisplayName("puts an optional trigger on the stack, its choice made as it resolves (CR 603.5)")
        void putsOptionalTriggerOnStackWhenMayEffect() {
            Permanent perm = createPermanent("Angel's Feather");
            var innerEffect = PutCountersEffect.onSelf(CounterType.PLUS_ZERO_PLUS_ONE);
            var mayEffect = new MayEffect(innerEffect, "Gain 1 life?");
            Card spellCard = createCard("Lightning Bolt", CardColor.RED);
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);
            everySpellMatches();
            CastAbility ability = castAbility(Triggers.playerCastsSpell().anySpell(), mayEffect);

            boolean result = sut.collectCastAbility(match(perm, player1Id, mayEffect), ability, ctx, false);

            assertThat(result).isTrue();
            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.getEffectsToResolve())
                    .containsExactly(new MayEffect(innerEffect, "Gain 1 life?")));
        }

        @Test
        @DisplayName("an optional trigger whose effect reads the mana spent also goes on the stack, asked as it resolves")
        void optionalManaSpentTriggerGoesOnStack() {
            Permanent perm = createPermanent("Uncover the Moon-Letters");
            var draw = new DrawCardEffect(new ManaSpentToCast());
            var mayEffect = new MayEffect(draw, "Draw cards?");
            Card spellCard = createInstant("Dark Ritual");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);
            StackEntry spellOnStack = new StackEntry(spellCard, player1Id);
            spellOnStack.setManaSpentToCast(3);
            gd.stack.add(spellOnStack);
            everySpellMatches();
            CastAbility ability = castAbility(Triggers.playerCastsSpell().anySpell(), mayEffect);

            boolean result = sut.collectCastAbility(match(perm, player1Id, mayEffect), ability, ctx, false);

            assertThat(result).isTrue();
            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.stack.getLast()).satisfies(entry -> {
                assertThat(entry.getEffectsToResolve()).containsExactly(new MayEffect(draw, "Draw cards?"));
                assertThat(entry.getTriggeringSpellSnapshot().getManaSpentToCast()).isEqualTo(3);
            });
        }

        @Test
        @DisplayName("a targeting trigger takes its target filter from the target group its effect is bound to")
        void targetFilterComesFromTheBoundTargetGroup() {
            Card source = createCard("Necklace of Girion");
            source.target(TargetFilters.creature(), 0, 1)
                    .addTrigger(Triggers.enters(ObjectRelation.THIS), new DrawCardEffect(1));
            source.target(TargetFilters.creatureYouControl())
                    .addTrigger(Triggers.youCastSpell().anySpell(), BoostEffect.target(1, 1));
            Permanent perm = new Permanent(source);
            TriggeredAbility ability = source.getTriggeredAbilities().get(1);
            CastAbility effect = CastAbility.of(ability, SpellFilter.ANY);
            Card spellCard = createCard("Grizzly Bears", CardColor.GREEN);
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(true);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()), effect, ctx,
                    true);

            // The ability's own group takes one target, so it is not the card's "up to one" group-by-group choice.
            assertThat(result).isTrue();
            assertThat(gd.pendingInteractions).singleElement()
                    .isInstanceOfSatisfying(PermanentChoiceContext.AttackTriggerTarget.class, queued ->
                            assertThat(queued.effects()).containsExactly(BoostEffect.target(1, 1)));
        }

        @Test
        @DisplayName("a \"you may pay\" targeting trigger queues the target choice with the payment as written")
        void targetingTriggerWithManaCostKeepsItsMayPayMana() {
            Permanent perm = createPermanent("Malachite Talisman");
            var innerEffect = new UntapPermanentsEffect(Subjects.target());
            var pay = UnlessPaysEffect.youMayPay("{3}", innerEffect);
            var ability = new CastAbility(SpellFilter.ANY, List.of(pay), null, TargetFilters.permanent());
            Card spellCard = createCard("Grizzly Bears", CardColor.GREEN);
            var ctx = new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(true);

            boolean result = sut.collectCastAbility(match(perm, player1Id, pay), ability, ctx, false);

            assertThat(result).isTrue();
            assertThat(gd.stack).isEmpty();
            assertThat(gd.pendingInteractions).filteredOn(PermanentChoiceContext.AttackTriggerTarget.class::isInstance).hasSize(1);
            var queued = (PermanentChoiceContext.AttackTriggerTarget) gd.pendingInteractions.getFirst();
            assertThat(queued.controllerId()).isEqualTo(player1Id);
            assertThat(queued.effects()).containsExactly(pay);
        }
    }

    @Test
    @DisplayName("A same-name graveyard trigger goes on the stack as written, the caster its non-targeting player")
    void sameNameGraveyardTriggerGoesOnTheStackAsWritten() {
        Permanent perm = createPermanent("Aven Shrine");
        CardEffect gainLife = new GainLifeEffect(
                new CardsInGraveyard(new CardSharesNameWithTriggeringSpellPredicate(), CountScope.ANY_PLAYER),
                Subjects.triggeringPlayer());
        CastAbility ability = castAbility(Triggers.playerCastsSpell().anySpell(), gainLife);
        Card spellCard = createInstant("Grizzly Bears");
        gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, spellCard, player2Id, "Grizzly Bears",
                new ArrayList<>()));
        everySpellMatches();

        boolean result = sut.collectCastAbility(match(perm, player1Id, gainLife), ability,
                new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null), false);

        assertThat(result).isTrue();
        assertThat(gd.stack).hasSize(2);
        StackEntry entry = gd.stack.getLast();
        assertThat(entry.getTargetId()).isEqualTo(player2Id);
        assertThat(entry.isNonTargeting()).isTrue();
        assertThat(entry.getTriggeringCardId()).isEqualTo(spellCard.getId());
        assertThat(entry.getTriggeringSpellSnapshot().getCard()).isEqualTo(spellCard);
        assertThat(entry.getEffectsToResolve()).containsExactly(gainLife);
    }

    @Test
    @DisplayName("A same-name graveyard return trigger goes on the stack as written, recording the triggering spell")
    void sameNameGraveyardReturnTriggerGoesOnTheStackAsWritten() {
        Permanent perm = createPermanent("Bloodbond March");
        CardEffect returnCards = new EachPlayerReturnsCardsFromGraveyardToBattlefieldEffect(
                Integer.MAX_VALUE, new CardSharesNameWithTriggeringSpellPredicate());
        CastAbility ability = castAbility(
                Triggers.playerCastsSpell().withFilter(new CardTypePredicate(CardType.CREATURE)), returnCards);
        Card spellCard = createCard("Grizzly Bears");
        gd.stack.add(new StackEntry(StackEntryType.CREATURE_SPELL, spellCard, player2Id, "Grizzly Bears",
                new ArrayList<>()));
        everySpellMatches();

        boolean result = sut.collectCastAbility(match(perm, player1Id, returnCards), ability,
                new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null), false);

        assertThat(result).isTrue();
        assertThat(gd.stack).hasSize(2);
        StackEntry entry = gd.stack.getLast();
        assertThat(entry.getSourcePermanentId()).isEqualTo(perm.getId());
        assertThat(entry.isNonTargeting()).isTrue();
        assertThat(entry.getTriggeringCardId()).isEqualTo(spellCard.getId());
        assertThat(entry.getTriggeringSpellSnapshot().getCard()).isEqualTo(spellCard);
        assertThat(entry.getEffectsToResolve()).containsExactly(returnCards);
    }

    @Test
    @DisplayName("A filtered poison trigger asks for its target player as it triggers")
    void filteredPoisonTriggerQueuesItsPlayerTarget() {
        Permanent perm = createPermanent("Hand of the Praetors");
        CardEffect poison = new GivePoisonCountersEffect(1, Subjects.targetPlayer());
        // "Target player": the ability declares its target, beside the caster its event names.
        CastAbility ability = new CastAbility(Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.CREATURE)).filter(),
                List.of(poison), null, new PlayerPredicateTargetFilter(
                        new com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate(
                                com.github.laxika.magicalvibes.model.filter.PlayerRelation.ANY),
                        "Target must be a player"));
        Card spellCard = createCard("Plague Stinger");
        gd.stack.add(new StackEntry(StackEntryType.CREATURE_SPELL, spellCard, player1Id, "Plague Stinger",
                new ArrayList<>()));
        everySpellMatches();

        boolean result = sut.collectCastAbility(match(perm, player1Id, poison), ability,
                new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null), false);

        assertThat(result).isTrue();
        PermanentChoiceContext.AttackTriggerTarget queued =
                gd.peekPendingInteraction(PermanentChoiceContext.AttackTriggerTarget.class);
        assertThat(queued.effects()).containsExactly(poison);
    }

    @Test
    @DisplayName("A same-name counter-unless trigger goes on the stack as written, aimed at the spell without targeting it")
    void sameNameCounterUnlessTriggerGoesOnTheStackAsWritten() {
        Permanent perm = createPermanent("Cephalid Shrine");
        CardEffect counter = UnlessPaysEffect.counterUnlessPays(
                new CardsInGraveyard(new CardSharesNameWithTriggeringSpellPredicate(), CountScope.ANY_PLAYER));
        CastAbility ability = castAbility(Triggers.playerCastsSpell().anySpell(), counter);
        Card spellCard = createInstant("Grizzly Bears");
        gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, spellCard, player2Id, "Grizzly Bears",
                new ArrayList<>()));
        everySpellMatches();

        boolean result = sut.collectCastAbility(match(perm, player1Id, counter), ability,
                new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null), false);

        assertThat(result).isTrue();
        assertThat(gd.stack).hasSize(2);
        StackEntry entry = gd.stack.getLast();
        assertThat(entry.getTargetId()).isEqualTo(spellCard.getId());
        assertThat(entry.isNonTargeting()).isTrue();
        assertThat(entry.getTriggeringSpellSnapshot().getCard()).isEqualTo(spellCard);
        assertThat(entry.getEffectsToResolve()).containsExactly(counter);
    }

    @Nested
    @DisplayName("ON_CONTROLLER_CASTS_SPELL — a filtered cast trigger")
    class ControllerSpellCastTrigger {

        @Test
        @DisplayName("puts triggered ability on stack when spell matches filter (non-targeting)")
        void putsTriggeredAbilityOnStack() {
            Permanent perm = createPermanent("Cabal Paladin");
            var innerEffect = PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE);
            var effect = authored(SpellFilter.ANY, List.of(innerEffect));
            Card spellCard = createInstant("Lightning Bolt");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(true);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    ctx, true);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(gd.stack.getLast().getControllerId()).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("fires only on the Nth spell matching its filter")
        void firesOnlyOnNthMatchingSpell() {
            Permanent perm = createPermanent("Vengevine");
            CardPredicate filter = new CardTypePredicate(CardType.CREATURE);
            var innerEffect = PutCountersEffect.onSelf(CounterType.PLUS_ZERO_PLUS_ONE);
            var effect = authored(SpellFilter.ANY.withSpell(filter).withNthThisTurn(2), List.of(innerEffect));
            Card noncreatureSpell = createInstant("Spellbook");
            Card firstCreatureSpell = createCard("Grizzly Bears");
            Card secondCreatureSpell = createCard("Llanowar Elves");
            castEarlierThisTurn(gd, player1Id, noncreatureSpell);
            castEarlierThisTurn(gd, player1Id, firstCreatureSpell);
            castEarlierThisTurn(gd, player1Id, secondCreatureSpell);
            var ctx = new SpellEvent.Cast(secondCreatureSpell, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(
                    any(Card.class), eq(filter), any(), eq(gd), eq(player1Id), any(), any()))
                    .thenAnswer(invocation -> invocation.getArgument(0, Card.class).hasType(CardType.CREATURE));

            when(predicateEvaluationService.matchesCardPredicate(
                    any(Card.class), eq(filter), isNull(), eq(gd), eq(player1Id)))
                    .thenAnswer(invocation -> invocation.getArgument(0, Card.class).hasType(CardType.CREATURE));

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    ctx, true);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("fires on the second and every later matching spell during the controller's turn")
        void firesOnSecondAndLaterMatchingSpells() {
            Permanent perm = createPermanent("Geralf, the Fleshwright");
            var innerEffect = PutCountersEffect.onSelf(CounterType.PLUS_ZERO_PLUS_ONE);
            var effect = authored(SpellFilter.ANY.withNthOrLaterThisTurn(2).withTurn(SpellFilter.Turn.YOURS), List.of(innerEffect));
            Card firstSpell = createInstant("Opt");
            Card secondSpell = createInstant("Consider");
            Card thirdSpell = createInstant("Brainstorm");
            gd.activePlayerId = player1Id;

            when(predicateEvaluationService.matchesCardPredicateForAbility(any(Card.class), eq(null), any(),
                    eq(gd), eq(player1Id), any(), any())).thenReturn(true);

            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), isNull(), isNull(),
                    eq(gd), eq(player1Id))).thenReturn(true);

            castEarlierThisTurn(gd, player1Id, firstSpell);
            assertThat(sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    new SpellEvent.Cast(firstSpell, player1Id, Zone.HAND, null), true)).isFalse();

            castEarlierThisTurn(gd, player1Id, secondSpell);
            assertThat(sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    new SpellEvent.Cast(secondSpell, player1Id, Zone.HAND, null), true)).isTrue();

            castEarlierThisTurn(gd, player1Id, thirdSpell);
            assertThat(sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    new SpellEvent.Cast(thirdSpell, player1Id, Zone.HAND, null), true)).isTrue();
            assertThat(gd.stack).hasSize(2);
        }

        @Test
        @DisplayName("does not fire the own-turn minimum spell trigger during an opponent's turn")
        void doesNotFireDuringOpponentsTurn() {
            Permanent perm = createPermanent("Geralf, the Fleshwright");
            var innerEffect = PutCountersEffect.onSelf(CounterType.PLUS_ZERO_PLUS_ONE);
            var effect = authored(SpellFilter.ANY.withNthOrLaterThisTurn(2).withTurn(SpellFilter.Turn.YOURS), List.of(innerEffect));
            Card firstSpell = createInstant("Opt");
            Card secondSpell = createInstant("Consider");
            gd.activePlayerId = player2Id;
            castEarlierThisTurn(gd, player1Id, firstSpell);
            castEarlierThisTurn(gd, player1Id, secondSpell);

            assertThat(sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    new SpellEvent.Cast(secondSpell, player1Id, Zone.HAND, null), true)).isFalse();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("judges a spell cast as an Adventure by the Adventure's characteristics with its card's owner")
        void judgesAdventureSpellWithItsCardsOwner() {
            Permanent perm = createPermanent("Vaan, Street Thief");
            var effect = authored(SpellFilter.ANY, List.of(PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)));
            Card adventurer = createCard("Bonecrusher Giant");
            adventurer.setOwnerId(player2Id);
            adventurer.setBackFaceCard(createInstant("Stomp"));
            StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, adventurer, player1Id, "Stomp", List.of());
            spell.setCastWithAdventure(true);
            gd.stack.add(spell);
            var ctx = new SpellEvent.Cast(adventurer, player1Id, Zone.EXILE, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(
                    argThat(card -> card != null && "Stomp".equals(card.getName())
                            && player2Id.equals(card.getOwnerId()) && adventurer.getId().equals(card.getId())),
                    eq(null), eq(perm.getOriginalCard().getId()), any(), eq(player1Id), any(), any()))
                    .thenReturn(true);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect, ctx, true);

            assertThat(result).isTrue();
        }

        @Test
        @DisplayName("queues targeting triggered ability for its target choice")
        void putsTargetingTriggeredAbilityIntoPendingQueue() {
            Permanent perm = createPermanent("Guttersnipe");
            var innerEffect = DealDamageEffect.toAnyTarget(2);
            var effect = authored(SpellFilter.ANY, List.of(innerEffect));
            Card spellCard = createInstant("Lightning Bolt");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(true);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    ctx, true);

            assertThat(result).isTrue();
            assertThat(gd.stack).isEmpty();
            assertThat(gd.pendingInteractions).filteredOn(PermanentChoiceContext.AttackTriggerTarget.class::isInstance).hasSize(1);
        }

        @Test
        @DisplayName("puts a modal triggered ability on the stack, its mode announced there")
        void queuesModalTriggeredAbility() {
            Permanent perm = createPermanent("Kykar, Zephyr Awakener");
            var modal = new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("First mode", PutCountersEffect.onSelf(CounterType.PLUS_ZERO_PLUS_ONE)),
                    new ChooseOneEffect.ChooseOneOption("Second mode", new CreateTokenEffect("Spirit", 1, 1,
                            CardColor.WHITE, List.of(CardSubtype.SPIRIT), Set.of(), Set.of()))
            ));
            var effect = authored(SpellFilter.ANY, List.of(modal));
            Card spellCard = createInstant("Opt");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any()))
                    .thenReturn(true);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    ctx, true);

            // Its modes can be announced on the stack (CR 603.3c), where the stacked-mode choice asks for them.
            assertThat(result).isTrue();
            assertThat(gd.pendingInteractions)
                    .noneMatch(PermanentChoiceContext.TriggeredModalTrigger.class::isInstance);
            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getEffectsToResolve()).containsExactly(modal);
                assertThat(entry.getTriggeringCardId()).isEqualTo(spellCard.getId());
            });
        }

        @Test
        @DisplayName("queues a turn-scoped modal cast ability whose restriction the mode choice reads")
        void queuesTurnScopedModalSpellCastTrigger() {
            Permanent perm = createPermanent("The Vision");
            var modal = ChooseOneEffect.notYetChosenThisTurn(List.of(
                    new ChooseOneEffect.ChooseOneOption("First mode", PutCountersEffect.onSelf(CounterType.PLUS_ZERO_PLUS_ONE)),
                    new ChooseOneEffect.ChooseOneOption("Second mode", new CreateTokenEffect("Spirit", 1, 1,
                            CardColor.WHITE, List.of(CardSubtype.SPIRIT), Set.of(), Set.of()))));
            var effect = authored(SpellFilter.ANY, List.of(modal));
            Card spellCard = createInstant("Opt");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(null),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any()))
                    .thenReturn(true);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    ctx, true);

            assertThat(result).isTrue();
            assertThat(gd.stack).isEmpty();
            var pending = gd.pendingInteractions.stream()
                    .filter(PermanentChoiceContext.TriggeredModalTrigger.class::isInstance)
                    .map(PermanentChoiceContext.TriggeredModalTrigger.class::cast)
                    .findFirst()
                    .orElseThrow();
            assertThat(pending.effect()).isEqualTo(modal);
            assertThat(pending.modesResetEachTurn()).isTrue();
            assertThat(pending.consumeModes()).isFalse();
            assertThat(pending.triggerRecord().getTriggeringCardId()).isEqualTo(spellCard.getId());
        }

        @Test
        @DisplayName("queues an \"up to X\" modal cast ability with X read from the triggering spell")
        void queuesUpToXModalWithMaximumFromTriggeringSpell() {
            Permanent perm = createPermanent("Riku of Many Paths");
            var modal = new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("First mode", PutCountersEffect.onSelf(CounterType.PLUS_ZERO_PLUS_ONE)),
                    new ChooseOneEffect.ChooseOneOption("Second mode", PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)),
                    new ChooseOneEffect.ChooseOneOption("Third mode", new CreateTokenEffect("Spirit", 1, 1,
                            CardColor.WHITE, List.of(CardSubtype.SPIRIT), Set.of(), Set.of()))), true, 0, 3);
            var effect = authored(SpellFilter.ANY,
                    List.of(new ChooseOneAtTriggerTimeEffect(modal, new TriggeringSpellModeCount())));
            Card spellCard = createInstant("Opt");
            StackEntry spellOnStack = new StackEntry(spellCard, player1Id);
            spellOnStack.setModalModeCount(2);
            gd.stack.add(spellOnStack);
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);
            everySpellMatches();
            when(amountEvaluationService.evaluate(eq(gd), eq(new TriggeringSpellModeCount()),
                    argThat(amount -> amount.stackEntry() != null
                            && spellCard.getId().equals(amount.stackEntry().getTriggeringCardId())
                            && amount.stackEntry().getTriggeringSpellSnapshot() != null
                            && Integer.valueOf(2).equals(
                                    amount.stackEntry().getTriggeringSpellSnapshot().getModalModeCount()))))
                    .thenReturn(2);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect, ctx, true);

            assertThat(result).isTrue();
            var pending = gd.pendingInteractions.stream()
                    .filter(PermanentChoiceContext.TriggeredModalTrigger.class::isInstance)
                    .map(PermanentChoiceContext.TriggeredModalTrigger.class::cast)
                    .findFirst()
                    .orElseThrow();
            // The card's modal goes to the choice as written; the X the event set rides on the choice.
            assertThat(pending.effect()).isEqualTo(modal);
            assertThat(pending.modeCount())
                    .isEqualTo(new PermanentChoiceContext.TriggeredModalTrigger.ModeCount(0, 2));
            assertThat(pending.triggerRecord().getTriggeringCardId()).isEqualTo(spellCard.getId());
        }

        @Test
        @DisplayName("queues no mode choice for an \"up to X\" modal cast ability whose X is 0")
        void upToZeroModalQueuesNoModeChoice() {
            Permanent perm = createPermanent("Riku of Many Paths");
            var modal = new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption("First mode", PutCountersEffect.onSelf(CounterType.PLUS_ZERO_PLUS_ONE)),
                    new ChooseOneEffect.ChooseOneOption("Second mode", PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE))),
                    true, 0, 2);
            var effect = authored(SpellFilter.ANY,
                    List.of(new ChooseOneAtTriggerTimeEffect(modal, new TriggeringSpellModeCount())));
            Card spellCard = createInstant("Opt");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);
            everySpellMatches();
            when(amountEvaluationService.evaluate(eq(gd), eq(new TriggeringSpellModeCount()), any())).thenReturn(0);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect, ctx, true);

            assertThat(result).isTrue();
            assertThat(gd.stack).isEmpty();
            assertThat(gd.pendingInteractions)
                    .noneMatch(PermanentChoiceContext.TriggeredModalTrigger.class::isInstance);
        }

        @Test
        @DisplayName("returns false when spell does not match filter")
        void returnsFalseWhenFilterDoesNotMatch() {
            Permanent perm = createPermanent("Guttersnipe");
            CardPredicate filter = new CardNamedPredicate("Test Filter");
            var innerEffect = DealDamageEffect.toAnyTarget(2);
            var effect = authored(SpellFilter.ANY.withSpell(filter), List.of(innerEffect));
            Card spellCard = createCard("Grizzly Bears");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            when(predicateEvaluationService.matchesCardPredicateForAbility(eq(spellCard), eq(filter),
                    eq(perm.getOriginalCard().getId()), any(), any(), any(), any())).thenReturn(false);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect), effect,
                    ctx, true);

            assertThat(result).isFalse();
        }
    }

    @Nested
    @DisplayName("Whenever [a player] copies a spell — collectCopyAbility")
    class SpellCopyAbility {

        private boolean collectCopy(Permanent perm, SpellFilter filter, StackEntry copiedSpell, UUID copyingPlayerId,
                                    CardEffect... effects) {
            return sut.collectCopyAbility(match(perm, player1Id, effects[0]),
                    new TriggeredAbility(Triggers.youCopySpell(), effects), filter,
                    new SpellEvent.Copied(copiedSpell, copyingPlayerId));
        }

        private StackEntry copyOf(Card spellCard, UUID controllerId) {
            StackEntry copiedSpell = new StackEntry(spellCard, controllerId);
            copiedSpell.setCopy(true);
            return copiedSpell;
        }

        @Test
        @DisplayName("puts triggered ability on stack for a matching copied spell")
        void putsTriggeredAbilityOnStack() {
            Permanent perm = createPermanent("Clever Lumimancer");

            boolean result = collectCopy(perm, SpellFilter.ANY, copyOf(createInstant("Lightning Bolt"), player1Id),
                    player1Id, BoostEffect.self(2, 2));

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getSourcePermanentId()).isEqualTo(perm.getId());
            assertThat(gd.stack.getLast().getTargetId()).isEqualTo(player1Id);
            assertThat(gd.stack.getLast().isNonTargeting()).isTrue();
        }

        @Test
        @DisplayName("filters copied spells by the source Aura's enchanted player")
        void filtersCopiedSpellsByEnchantedPlayer() {
            Permanent perm = createPermanent("Curse of Shaken Faith");
            perm.setAttachedTo(player2Id);
            StackEntry copiedSpell = copyOf(createInstant("Lightning Bolt"), player1Id);
            when(predicateEvaluationService.matchesStackEntryPredicate(
                    eq(copiedSpell), any(), eq(player2Id))).thenReturn(false);

            boolean result = collectCopy(perm,
                    SpellFilter.ANY.withStackEntry(new StackEntryControlledByEnchantedPlayerPredicate()),
                    copiedSpell, player1Id, BoostEffect.self(2, 2));

            assertThat(result).isFalse();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("a copied permanent spell triggers it too")
        void copiedPermanentSpellTriggersIt() {
            Permanent perm = createPermanent("Curse of Shaken Faith");
            perm.setAttachedTo(player1Id);
            StackEntry copiedSpell = copyOf(createCard("Grizzly Bears"), player1Id);
            when(predicateEvaluationService.matchesStackEntryPredicate(
                    eq(copiedSpell), any(), eq(player1Id))).thenReturn(true);

            boolean result = collectCopy(perm,
                    SpellFilter.ANY.withStackEntry(new StackEntryControlledByEnchantedPlayerPredicate()),
                    copiedSpell, player1Id, BoostEffect.self(2, 2));

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("queues target selection from the target group a targeted copy ability's effect is bound to")
        void queuesTargetSelectionForTargetedCopiedSpell() {
            Card source = createCard("Symmetry Sage");
            var setPower = SetBasePowerToughnessEffect.powerOnly(2);
            source.target(TargetFilters.creatureYouControl()).addTrigger(Triggers.youCopySpell().anySpell(), setPower);
            Permanent perm = new Permanent(source);

            StackEntry copiedSpell = copyOf(createInstant("Lightning Bolt"), player1Id);

            boolean result = collectCopy(perm, SpellFilter.ANY, copiedSpell, player1Id, setPower);

            assertThat(result).isTrue();
            assertThat(gd.peekPendingInteraction(PermanentChoiceContext.AttackTriggerTarget.class))
                    .satisfies(queued -> {
                        assertThat(queued.effects()).containsExactly(setPower);
                        assertThat(queued.triggerRecord().getTriggeringCardId())
                                .isEqualTo(copiedSpell.getCard().getId());
                    });
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("queues graveyard target selection for a copied spell trigger")
        void queuesGraveyardTargetSelectionForCopiedSpell() {
            Permanent perm = createPermanent("Extus, Oriq Overlord");
            var returnCreature = ReturnCardFromGraveyardEffect.builder()
                    .destination(GraveyardChoiceDestination.HAND)
                    .targetGraveyard(true)
                    .build();

            boolean result = collectCopy(perm, SpellFilter.ANY, copyOf(createInstant("Lightning Bolt"), player1Id),
                    player1Id, returnCreature);

            assertThat(result).isTrue();
            assertThat(gd.hasPendingInteraction(PermanentChoiceContext.SpellGraveyardTargetTrigger.class)).isTrue();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("puts the ability on the stack with the copier as \"that player\" and the copy as the triggering spell")
        void putsTriggeredAbilityOnStackForOpponentCopy() {
            Permanent perm = createPermanent("Mage Hunter");
            StackEntry copiedSpell = copyOf(createInstant("Lightning Bolt"), player2Id);

            boolean result = collectCopy(perm, SpellFilter.ANY, copiedSpell,
                    player2Id, new LoseLifeEffect(1, Subjects.triggeringPlayer()));

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getLast().getTargetId()).isEqualTo(player2Id);
            assertThat(gd.stack.getLast().isNonTargeting()).isTrue();
            assertThat(gd.stack.getLast().getTriggeringCardId()).isEqualTo(copiedSpell.getCard().getId());
            assertThat(gd.stack.getLast().getTriggeringSpellSnapshot().getCard()).isSameAs(copiedSpell.getCard());
        }
    }

    @Nested
    @DisplayName("ON_CONTROLLER_CASTS_SPELL — a boost of the attached creature")
    class ControllerBoostEquippedOnSpellCast {

        @Test
        @DisplayName("puts triggered ability on stack carrying the source permanent id")
        void putsTriggeredAbilityOnStack() {
            Permanent perm = createPermanent("Leering Emblem");
            var effect = BoostEffect.of(Subjects.attached(), new Fixed(2), new Fixed(2));
            Card spellCard = createInstant("Lightning Bolt");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            everySpellMatches();
            boolean result = sut.collectCastAbility(match(perm, player1Id, effect),
                    castAbility(Triggers.youCastSpell().anySpell(), effect), ctx, false);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(1);
            var stackEntry = gd.stack.getLast();
            assertThat(stackEntry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(stackEntry.getControllerId()).isEqualTo(player1Id);
            assertThat(stackEntry.getSourcePermanentId()).isEqualTo(perm.getId());
            assertThat(stackEntry.getEffectsToResolve()).containsExactly(effect);
        }
    }

    @Nested
    @DisplayName("A cast ability's entry — the triggering spell")
    class TriggeringSpell {

        @Test
        @DisplayName("carries a copy of the spell as it is on the stack, its effect put on the stack unchanged")
        void entryCarriesTheTriggeringSpell() {
            Permanent perm = createPermanent("Izzet Steam Maze");
            var copy = new CopyTriggeringSpellEffect();
            var effect = castAbility(Triggers.playerCastsSpell().anySpell(), copy);
            Card spellCard = createInstant("Lightning Bolt");
            StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, spellCard, player2Id,
                    spellCard.getName(), List.of(), 0, player1Id, java.util.Map.of());
            gd.stack.add(spell);
            var ctx = new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null);
            everySpellMatches();

            boolean result = sut.collectCastAbility(match(perm, player1Id, copy), effect, ctx, true);

            assertThat(result).isTrue();
            StackEntry entry = gd.stack.getLast();
            assertThat(entry.getEffectsToResolve()).containsExactly(copy);
            assertThat(entry.getTriggeringCardId()).isEqualTo(spellCard.getId());
            assertThat(entry.getTriggeringSpellSnapshot()).isNotSameAs(spell);
            assertThat(entry.getTriggeringSpellSnapshot().getCard()).isSameAs(spellCard);
            assertThat(entry.getTriggeringSpellSnapshot().getControllerId()).isEqualTo(player2Id);
            assertThat(entry.getTriggeringSpellSnapshot().getTargetId()).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("chooses a graveyard target restricted by the spell's mana value with no X: the record has it")
        void graveyardTargetChoiceReadsTheSpellsManaValueFromTheRecord() {
            Permanent perm = createPermanent("Krile Baldesion");
            ReturnCardFromGraveyardEffect returnEffect = ReturnCardFromGraveyardEffect.builder()
                    .destination(GraveyardChoiceDestination.HAND)
                    .filter(new CardAllOfPredicate(List.of(
                            new CardTypePredicate(CardType.CREATURE), new CardManaValueEqualsEventValuePredicate())))
                    .targetGraveyard(true)
                    .build();
            var effect = castAbility(Triggers.youCastSpell().anySpell(), returnEffect);
            Card spellCard = createInstant("Divination");
            spellCard.setManaCost("{2}{U}");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);
            everySpellMatches();

            boolean result = sut.collectCastAbility(match(perm, player1Id, returnEffect), effect, ctx, true);

            assertThat(result).isTrue();
            var choice = gd.peekPendingInteraction(PermanentChoiceContext.SpellGraveyardTargetTrigger.class);
            assertThat(choice).isNotNull();
            assertThat(choice.xValue()).isZero();
            assertThat(gd.queuedTriggerRecord(choice).getXValue()).isZero();
            assertThat(gd.queuedTriggerRecord(choice).getEventValue()).isEqualTo(3);
            assertThat(choice.effects()).containsExactly(returnEffect);
        }
    }

    @Nested
    @DisplayName("ON_CONTROLLER_CASTS_SPELL — same-name artifact search")
    class ControllerSameNameArtifactSearch {

        @Test
        @DisplayName("puts the ability on the stack with its may unchanged and the spell as its triggering card (CR 603.5)")
        void searchReadsTheTriggeringSpellAsItResolves() {
            Permanent perm = createPermanent("Mishra, Artificer Prodigy");
            var may = new MayEffect(SearchLibraryAndOrGraveyardForCardToBattlefieldEffect.inZones(
                    new CardSharesNameWithTriggeringSpellPredicate(), Zone.GRAVEYARD, Zone.HAND, Zone.LIBRARY),
                    "Search for a copy?");
            var ability = castAbility(Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.ARTIFACT)),
                    may);
            Card spellCard = createCard("Spellbook");
            spellCard.setType(CardType.ARTIFACT);
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);
            everySpellMatches();

            boolean result = sut.collectCastAbility(match(perm, player1Id, may), ability, ctx, true);

            assertThat(result).isTrue();
            assertThat(gd.pendingMayAbilities).isEmpty();
            assertThat(gd.stack).hasSize(1);
            StackEntry entry = gd.stack.getFirst();
            assertThat(entry.getTriggeringCardId()).isEqualTo(spellCard.getId());
            assertThat(entry.getEffectsToResolve()).containsExactly(may);
        }
    }

    @Nested
    @DisplayName("a spell cast from another player's hand")
    class CastFromAnotherPlayersHand {

        private SpellEvent.Cast castFromAnotherPlayersHand(Card spellCard) {
            return new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null, false, false, 0, 0, 0, 0, null, true);
        }

        @Test
        @DisplayName("isn't cast from its caster's hand")
        void doesNotMatchFromYourHand() {
            Permanent perm = createPermanent("Hand watcher");
            var effect = castAbility(Triggers.youCastSpell().castFrom(Zone.HAND), BoostEffect.self(1, 1));
            everySpellMatches();

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, castFromAnotherPlayersHand(createInstant("Borrowed spell")), true);

            assertThat(result).isFalse();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("is cast from anywhere other than its caster's hand")
        void matchesFromAnywhereOtherThanYourHand() {
            Permanent perm = createPermanent("Elsewhere watcher");
            var effect = castAbility(Triggers.youCastSpell().notCastFrom(Zone.HAND), BoostEffect.self(1, 1));
            everySpellMatches();

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, castFromAnotherPlayersHand(createInstant("Borrowed spell")), true);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(1);
        }

        @Test
        @DisplayName("a spell cast from its caster's own hand still matches \"from your hand\"")
        void ownHandCastMatchesFromYourHand() {
            Permanent perm = createPermanent("Hand watcher");
            var effect = castAbility(Triggers.youCastSpell().castFrom(Zone.HAND), BoostEffect.self(1, 1));
            everySpellMatches();

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, new SpellEvent.Cast(createInstant("Own spell"), player1Id, Zone.HAND, null), true);

            assertThat(result).isTrue();
        }
    }

    @Nested
    @DisplayName("ON_CONTROLLER_CASTS_SPELL — a spell cast from your graveyard")
    class ControllerCastFromGraveyard {

        @Test
        @DisplayName("returns false when spell was cast from hand")
        void returnsFalseWhenCastFromHand() {
            Permanent perm = createPermanent("Snapcaster Mage");
            var innerEffect = BoostEffect.self(1, 1);
            var effect = castAbility(Triggers.youCastSpell().castFrom(Zone.GRAVEYARD), innerEffect);
            Card spellCard = createInstant("Lightning Bolt");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, ctx, true);

            assertThat(result).isFalse();
        }

        @Test
        @DisplayName("puts triggered ability on stack when cast from graveyard with non-targeting effects")
        void putsOnStackWhenNoTargetingNeeded() {
            Permanent perm = createPermanent("Some Card");
            var innerEffect = BoostEffect.self(1, 1);
            var effect = castAbility(Triggers.youCastSpell().castFrom(Zone.GRAVEYARD), innerEffect);
            Card spellCard = createInstant("Lightning Bolt");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.GRAVEYARD, null);
            everySpellMatches();

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, ctx, true);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(1);
            var stackEntry = gd.stack.getLast();
            assertThat(stackEntry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(stackEntry.getEffectsToResolve()).containsExactly(innerEffect);
        }

        @Test
        @DisplayName("adds to pending target triggers when effect needs targeting")
        void addsToPendingTargetTriggersWhenTargeting() {
            Permanent perm = createPermanent("Some Card");
            var innerEffect = DealDamageEffect.toAnyTarget(3);
            var effect = castAbility(Triggers.youCastSpell().castFrom(Zone.GRAVEYARD), innerEffect);
            Card spellCard = createInstant("Lightning Bolt");
            var ctx = new SpellEvent.Cast(spellCard, player1Id, Zone.GRAVEYARD, null);
            everySpellMatches();

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, ctx, true);

            assertThat(result).isTrue();
            assertThat(gd.stack).isEmpty();
            assertThat(gd.pendingInteractions).filteredOn(PermanentChoiceContext.AttackTriggerTarget.class::isInstance).hasSize(1);
        }
    }

    @Nested
    @DisplayName("ON_OPPONENT_CASTS_SPELL — damage equal to the triggering spell's mana value")
    class ManaValueDamage {

        @Test
        @DisplayName("queues the effect as written, its target choice carrying the spell and its mana value")
        void queuesTheEffectAsWrittenWithTheSpellsManaValue() {
            Permanent perm = createPermanent("Kaervek the Merciless");
            Card spellCard = createCard("Grizzly Bears");
            spellCard.setManaCost("{1}{G}");
            gd.stack.add(new StackEntry(
                    StackEntryType.CREATURE_SPELL, spellCard, player2Id, spellCard.getName(), List.of(), 0));
            everySpellMatches();
            var damage = DealDamageEffect.toAnyTarget(new TargetSpellManaValue());

            boolean result = sut.collectCastAbility(match(perm, player1Id, damage),
                    castAbility(Triggers.opponentCastsSpell().anySpell(), damage),
                    new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null), true);

            assertThat(result).isTrue();
            var queued = gd.peekPendingInteraction(PermanentChoiceContext.AttackTriggerTarget.class);
            assertThat(queued.effects()).containsExactly(damage);
            assertThat(queued.eventValue()).isEqualTo(2);
            assertThat(queued.triggerRecord().getTriggeringCardId()).isEqualTo(spellCard.getId());
        }
    }

    @Nested
    @DisplayName("ON_CONTROLLER_CASTS_SPELL — a target restricted by the spell's mana value")
    class TargetRestrictedBySpellManaValue {

        @Test
        @DisplayName("queues the target choice with the triggering spell's full mana value as its X")
        void queuesTheSpellsManaValueAsX() {
            Permanent perm = createPermanent("Skyfire Kirin");
            Card spellCard = createCard("Test Spell");
            spellCard.setManaCost("{X}{1}{R}");
            gd.stack.add(new StackEntry(
                    StackEntryType.CREATURE_SPELL, spellCard, player1Id, spellCard.getName(), List.of(), 2));
            everySpellMatches();
            var targetFilter = new PermanentPredicateTargetFilter(new PermanentAllOfPredicate(List.of(
                    new PermanentIsCreaturePredicate(), new PermanentManaValueEqualsXPredicate())),
                    "Target must be a creature with that spell's mana value");
            var gainControl = new GainControlOfTargetEffect(Duration.UNTIL_END_OF_TURN);
            var ability = new CastAbility(SpellFilter.ANY, List.of(new MayEffect(gainControl, "Gain control?")), null,
                    targetFilter);

            boolean result = sut.collectCastAbility(match(perm, player1Id, gainControl), ability,
                    new SpellEvent.Cast(spellCard, player1Id, Zone.HAND, null), true);

            assertThat(result).isTrue();
            var queued = gd.peekPendingInteraction(PermanentChoiceContext.AttackTriggerTarget.class);
            assertThat(queued.triggerRecord().getTargetFilter()).isEqualTo(targetFilter);
            assertThat(queued.xValue()).isEqualTo(4);
            assertThat(queued.effects()).containsExactly(new MayEffect(gainControl, "Gain control?"));
        }
    }

    @Nested
    @DisplayName("ON_OPPONENT_CASTS_SPELL — counter unless pays (UnlessPaysEffect)")
    class OpponentCounterUnlessPays {

        @Test
        @DisplayName("puts triggered ability on stack targeting the spell on the stack")
        void putsTriggeredAbilityOnStack() {
            Permanent perm = createPermanent("Chalice of the Void");
            var effect = UnlessPaysEffect.counterUnlessPays(2);
            Card spellCard = createCard("Grizzly Bears");
            var ctx = new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null);
            gd.stack.add(new StackEntry(StackEntryType.CREATURE_SPELL, spellCard, player2Id, "Grizzly Bears",
                    new ArrayList<>()));

            everySpellMatches();
            boolean result = sut.collectCastAbility(match(perm, player1Id, effect),
                    castAbility(Triggers.opponentCastsSpell().anySpell(), effect), ctx, false);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(2);
            var stackEntry = gd.stack.getLast();
            assertThat(stackEntry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(stackEntry.getDescription()).contains("Chalice of the Void");
            assertThat(stackEntry.getControllerId()).isEqualTo(player1Id);
            assertThat(stackEntry.getTargetId()).isEqualTo(spellCard.getId());
            assertThat(stackEntry.getTargetZone()).isEqualTo(Zone.STACK);
        }

        @Test
        @DisplayName("stack entry includes the counter-unless-pays effect")
        void stackEntryIncludesEffect() {
            Permanent perm = createPermanent("Chalice of the Void");
            var effect = UnlessPaysEffect.counterUnlessPays(2);
            Card spellCard = createCard("Grizzly Bears");
            var ctx = new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null);

            everySpellMatches();
            sut.collectCastAbility(match(perm, player1Id, effect),
                    castAbility(Triggers.opponentCastsSpell().anySpell(), effect), ctx, false);

            assertThat(gd.stack.getLast().getEffectsToResolve()).containsExactly(effect);
        }
    }

    @Nested
    @DisplayName("ON_OPPONENT_CASTS_SPELL — RevealTopCardCreatureToBattlefieldOrMayBottomEffect")
    class OpponentRevealTopCard {

        @Test
        @DisplayName("puts triggered ability on stack")
        void putsTriggeredAbilityOnStack() {
            Permanent perm = createPermanent("Lurking Predators");
            var effect = new RevealTopCardOfLibraryEffect(Subjects.you());
            Card spellCard = createCard("Grizzly Bears");
            var ctx = new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null);

            everySpellMatches();
            boolean result = sut.collectCastAbility(match(perm, player1Id, effect),
                    castAbility(Triggers.opponentCastsSpell().anySpell(), effect), ctx, false);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(1);
            var stackEntry = gd.stack.getLast();
            assertThat(stackEntry.getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(stackEntry.getDescription()).contains("Lurking Predators");
            assertThat(stackEntry.getControllerId()).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("stack entry includes the effect")
        void stackEntryIncludesEffect() {
            Permanent perm = createPermanent("Lurking Predators");
            var effect = new RevealTopCardOfLibraryEffect(Subjects.you());
            Card spellCard = createCard("Grizzly Bears");
            var ctx = new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null);

            everySpellMatches();
            sut.collectCastAbility(match(perm, player1Id, effect),
                    castAbility(Triggers.opponentCastsSpell().anySpell(), effect), ctx, false);

            assertThat(gd.stack.getLast().getEffectsToResolve()).containsExactly(effect);
        }
    }

    @Test
    @DisplayName("A \"that player\" punisher cast trigger goes on the stack as written, the caster its non-targeting player")
    void thatPlayerPunisherTriggerGoesOnTheStackAsWritten() {
        Permanent perm = createPermanent("Painful Quandary");
        CardEffect loseLife = UnlessPaysEffect.unlessPays(Subjects.triggeringPlayer(),
                new DiscardCardTypeCost(null, null), new LoseLifeEffect(5, Subjects.triggeringPlayer()));
        CastAbility ability = castAbility(Triggers.opponentCastsSpell().anySpell(), loseLife);
        Card spellCard = createInstant("Grizzly Bears");
        gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, spellCard, player2Id, "Grizzly Bears",
                new ArrayList<>()));
        everySpellMatches();

        boolean result = sut.collectCastAbility(match(perm, player1Id, loseLife), ability,
                new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null), false);

        assertThat(result).isTrue();
        assertThat(gd.stack).hasSize(2);
        StackEntry entry = gd.stack.getLast();
        assertThat(entry.getControllerId()).isEqualTo(player1Id);
        assertThat(entry.getTargetId()).isEqualTo(player2Id);
        assertThat(entry.isNonTargeting()).isTrue();
        assertThat(entry.getTriggeringCardId()).isEqualTo(spellCard.getId());
        assertThat(entry.getEffectsToResolve()).containsExactly(loseLife);
    }

    @Test
    @DisplayName("A filtered \"unless that player pays\" cast trigger doesn't trigger for a spell its filter refuses")
    void filteredUnlessPaysTriggerSkipsUnmatchedSpell() {
        Permanent perm = createPermanent("Isolation Cell");
        CardEffect loseLife = UnlessPaysEffect.unlessPays(Subjects.triggeringPlayer(), "{2}",
                new LoseLifeEffect(2, Subjects.triggeringPlayer()));
        CardPredicate creature = new CardNamedPredicate("Test Filter");
        CastAbility ability = castAbility(Triggers.opponentCastsSpell().withFilter(creature), loseLife);
        Card spellCard = createInstant("Shock");
        gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, spellCard, player2Id, "Shock",
                new ArrayList<>()));

        boolean result = sut.collectCastAbility(match(perm, player1Id, loseLife), ability,
                new SpellEvent.Cast(spellCard, player2Id, Zone.HAND, null), false);

        assertThat(result).isFalse();
        assertThat(gd.stack).hasSize(1);
    }

    @Nested
    @DisplayName("a cast trigger counting the spells cast before the triggering spell")
    class CastTriggerRecordsTriggeringSpellCastIndex {

        @Test
        @DisplayName("keeps the triggering spell's place among its caster's spells cast this turn")
        void keepsTheTriggeringSpellsPlaceAmongItsCastersSpells() {
            Permanent perm = createPermanent("Thousand-Year Storm");
            var ability = castAbility(Triggers.youCastSpell().anySpell(), new CopyTriggeringSpellEffect()
                    .withCopies(new SpellsCastBeforeTriggeringSpellThisTurn(null)));
            Card currentSpell = createInstant("Current Spell");
            castEarlierThisTurn(gd, player1Id, currentSpell);
            castEarlierThisTurn(gd, player1Id, createInstant("Prior Instant"));
            castEarlierThisTurn(gd, player2Id, createInstant("Opponent Instant"));
            castEarlierThisTurn(gd, player1Id, currentSpell);
            gd.stack.add(new StackEntry(currentSpell, player1Id));
            everySpellMatches();

            boolean result = sut.collectCastAbility(match(perm, player1Id, ability), ability,
                    new SpellEvent.Cast(currentSpell, player1Id, Zone.HAND, null), false);

            assertThat(result).isTrue();
            assertThat(gd.stack).hasSize(2);
            // The card's latest casting, the one that triggered the ability.
            assertThat(gd.stack.getLast().getTriggeringSpellCastIndex()).isEqualTo(2);
        }
    }

    @Nested
    @DisplayName("ON_ANY_PLAYER_CASTS_SPELL — a player's first multicolored spell each turn")
    class FirstMulticoloredSpellCastTrigger {

        @Test
        @DisplayName("tracks the first multicolored spell independently for each player")
        void tracksEachPlayerIndependently() {
            Permanent perm = createPermanent("Zenith Chronicler");
            var effect = castAbility(Triggers.playerCastsSpell().withFilter(new CardIsMulticoloredPredicate()).nthThisTurn(1),
                    BoostEffect.self(1, 1));
            Card player1Spell = createCard("Player 1 Spell");
            player1Spell.setColors(List.of(CardColor.RED, CardColor.BLUE));
            Card player2Spell = createCard("Player 2 Spell");
            player2Spell.setColors(List.of(CardColor.GREEN, CardColor.WHITE));
            everySpellMatches();

            castEarlierThisTurn(gd, player1Id, player1Spell);
            boolean player1Result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, new SpellEvent.Cast(player1Spell, player1Id, Zone.HAND, null), true);

            castEarlierThisTurn(gd, player2Id, player2Spell);
            boolean player2Result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, new SpellEvent.Cast(player2Spell, player2Id, Zone.HAND, null), true);

            assertThat(player1Result).isTrue();
            assertThat(player2Result).isTrue();
            assertThat(gd.stack).hasSize(2);
        }

        @Test
        @DisplayName("does not trigger for a player's later multicolored spell")
        void ignoresLaterMulticoloredSpell() {
            Permanent perm = createPermanent("Zenith Chronicler");
            var effect = castAbility(Triggers.playerCastsSpell().withFilter(new CardIsMulticoloredPredicate()).nthThisTurn(1),
                    BoostEffect.self(1, 1));
            Card firstSpell = createCard("First Spell");
            firstSpell.setColors(List.of(CardColor.RED, CardColor.BLUE));
            Card secondSpell = createCard("Second Spell");
            secondSpell.setColors(List.of(CardColor.GREEN, CardColor.WHITE));
            everySpellMatches();

            castEarlierThisTurn(gd, player1Id, firstSpell);
            sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, new SpellEvent.Cast(firstSpell, player1Id, Zone.HAND, null), true);
            castEarlierThisTurn(gd, player1Id, secondSpell);

            boolean result = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, new SpellEvent.Cast(secondSpell, player1Id, Zone.HAND, null), true);

            assertThat(result).isFalse();
            assertThat(gd.stack).hasSize(1);
        }
    }

    @Nested
    @DisplayName("a card-advantage ability and an intervening \"if\" on the triggering spell")
    class TriggeringSpellAbilities {

        @Test
        @DisplayName("a card-advantage ability goes on the stack as written, recording the spell that resolved")
        void cardAdvantageAbilityGoesOnTheStackAsWritten() {
            Permanent perm = createPermanent("Toofer, Keeper of the Full Grip");
            CardEffect loseLife = new LoseLifeEffect(2, Subjects.eachOpponent());
            TriggeredAbility ability = new TriggeredAbility(Triggers.yourSpellCausesYouToGainCardAdvantage(), loseLife);
            Card spellCard = createInstant("Divination");
            StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, spellCard, player1Id, "Divination",
                    new ArrayList<>());

            boolean result = sut.collectCardAdvantageAbility(match(perm, player1Id, loseLife), ability,
                    new SpellEvent.CardAdvantage(spell));

            assertThat(result).isTrue();
            StackEntry entry = gd.stack.getLast();
            assertThat(entry.getSourcePermanentId()).isEqualTo(perm.getId());
            assertThat(entry.getControllerId()).isEqualTo(player1Id);
            assertThat(entry.isNonTargeting()).isTrue();
            assertThat(entry.getTriggeringCardId()).isEqualTo(spellCard.getId());
            assertThat(entry.getTriggeringSpellSnapshot().getCard()).isEqualTo(spellCard);
            assertThat(entry.getEffectsToResolve()).containsExactly(loseLife);
        }

        @Test
        @DisplayName("a card-advantage ability's intervening \"if\" is judged by the stack door")
        void cardAdvantageAbilityInterveningIfIsJudged() {
            Permanent perm = createPermanent("Toofer, Keeper of the Full Grip");
            CardEffect loseLife = new LoseLifeEffect(2, Subjects.eachOpponent());
            TriggeredAbility ability = new TriggeredAbility(Triggers.yourSpellCausesYouToGainCardAdvantage(),
                    TriggerOptions.DEFAULT.withInterveningIf(new ControllerTurn()), loseLife);
            StackEntry spell = new StackEntry(StackEntryType.INSTANT_SPELL, createInstant("Divination"), player1Id,
                    "Divination", new ArrayList<>());

            when(conditionEvaluationService.isMet(eq(gd), eq(new ControllerTurn()), any())).thenReturn(false);

            assertThat(sut.collectCardAdvantageAbility(match(perm, player1Id, loseLife), ability,
                    new SpellEvent.CardAdvantage(spell))).isFalse();
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("an intervening \"if\" on the triggering spell is judged on the spell as it triggers")
        void interveningIfOnTheTriggeringSpellIsJudgedAsItTriggers() {
            Permanent perm = createPermanent("Spellweaver Helix");
            CardEffect copy = new MayEffect(CopyImprintedCardAndMayCastCopyEffect.otherExiledCard(), "Copy it?");
            StackEntryPredicate sharesName = new StackEntrySharesNameWithCardExiledWithSourcePredicate();
            SpellTrigger trigger = Triggers.playerCastsSpell().anySpell();
            CastAbility ability = CastAbility.of(new TriggeredAbility(trigger,
                    TriggerOptions.DEFAULT.withInterveningIf(new TriggeringSpellMatches(sharesName)), copy),
                    trigger.filter());
            Card matching = createInstant("Fabricate");
            Card other = createInstant("Annul");
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, matching, player2Id, "Fabricate",
                    new ArrayList<>()));
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, other, player2Id, "Annul", new ArrayList<>()));
            everySpellMatches();
            // The stack door judges the intervening "if" on the context's triggering spell.
            when(conditionEvaluationService.isMet(eq(gd), eq(new TriggeringSpellMatches(sharesName)),
                    any(ConditionContext.class)))
                    .thenAnswer(call -> call.<ConditionContext>getArgument(2).triggeringSpell().getCard() == matching);

            boolean matched = sut.collectCastAbility(match(perm, player1Id, copy), ability,
                    new SpellEvent.Cast(matching, player2Id, Zone.HAND, null), false);
            boolean unmatched = sut.collectCastAbility(match(perm, player1Id, copy), ability,
                    new SpellEvent.Cast(other, player2Id, Zone.HAND, null), false);

            assertThat(matched).isTrue();
            assertThat(unmatched).isFalse();
            assertThat(gd.stack).hasSize(3);
            StackEntry entry = gd.stack.getLast();
            assertThat(entry.getTriggeringCardId()).isEqualTo(matching.getId());
            assertThat(entry.getSourcePermanentSnapshot()).isNotNull();
            assertThat(entry.getEffectsToResolve())
                    .containsExactly(new ConditionalEffect(new TriggeringSpellMatches(sharesName), copy));
        }
    }

    @Nested
    @DisplayName("ON_ANY_PLAYER_CASTS_SPELL — the first noncreature spell of a turn")
    class FirstNoncreatureSpellCastTrigger {

        @Test
        @DisplayName("tracks the first noncreature spell globally across all players")
        void tracksFirstNoncreatureSpellGlobally() {
            Permanent perm = createPermanent("Nullstone Gargoyle");
            var effect = castAbility(Triggers.playerCastsSpell()
                            .withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE)))
                            .nthThisTurn(1)
                            .countingEveryPlayersSpells(),
                    new CounterSpellEffect());
            Card creatureSpell = createCard("Creature Spell");
            Card firstNoncreatureSpell = createInstant("First Noncreature Spell");
            Card laterNoncreatureSpell = createInstant("Later Noncreature Spell");
            when(predicateEvaluationService.matchesCardPredicateForAbility(
                    any(Card.class), any(), any(), eq(gd), any(UUID.class), any(), any()))
                    .thenAnswer(call -> !call.<Card>getArgument(0).hasType(CardType.CREATURE));
            when(predicateEvaluationService.matchesCardPredicate(any(Card.class), any(), isNull(), eq(gd),
                    any(UUID.class)))
                    .thenAnswer(call -> !call.<Card>getArgument(0).hasType(CardType.CREATURE));

            castEarlierThisTurn(gd, player1Id, creatureSpell);
            boolean creatureResult = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, new SpellEvent.Cast(creatureSpell, player1Id, Zone.HAND, null), true);

            castEarlierThisTurn(gd, player2Id, firstNoncreatureSpell);
            boolean firstResult = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, new SpellEvent.Cast(firstNoncreatureSpell, player2Id, Zone.HAND, null), true);

            castEarlierThisTurn(gd, player1Id, laterNoncreatureSpell);
            boolean laterResult = sut.collectCastAbility(match(perm, player1Id, effect.effects().getFirst()),
                    effect, new SpellEvent.Cast(laterNoncreatureSpell, player1Id, Zone.HAND, null), true);

            assertThat(creatureResult).isFalse();
            assertThat(firstResult).isTrue();
            assertThat(laterResult).isFalse();
            assertThat(gd.stack).hasSize(1);
        }
    }
}
