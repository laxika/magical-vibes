package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.testutil.SpentMana;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicate;
import com.github.laxika.magicalvibes.model.CardPowerToughnessModifier;
import com.github.laxika.magicalvibes.model.effect.CombatDamageResolutionEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePowerOrToughnessEqualsPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYouPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryCardTypeInPredicate;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryColoredManaSpentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryControlledByEnchantedPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasOneTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryHasTypeShowingOnSourceTrackerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsFirstSpellOfKindThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsMulticoloredPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryIsSingleTargetPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaSpentLessThanManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueAtMostControllerGraveyardCountPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourceChosenNumberPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPowerOrToughnessAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntrySubtypeInPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsOpponentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsSourcePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYouOrCreatureYouControlPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTargetsYourPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentFinisher;
import com.github.laxika.magicalvibes.service.battlefield.StaticAbilitiesInForceWiring;
import com.github.laxika.magicalvibes.service.effect.LayerSystemService;
import com.github.laxika.magicalvibes.service.effect.StaticEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** How {@link PredicateEvaluationService} judges a spell or ability on the stack by a stack entry predicate. */
@ExtendWith(MockitoExtension.class)
class StackEntryPredicateEvaluatorTest {

    @Mock
    private StaticEffectHandlerRegistry staticEffectRegistry;

    private GameQueryService gqs;
    private PredicateEvaluationService evaluator;

    private GameData gd;
    private UUID player1Id;
    private UUID player2Id;

    @BeforeEach
    void setUp() {
        gqs = new GameQueryService(staticEffectRegistry);
        evaluator = new PredicateEvaluationService(gqs);
        ReflectionTestUtils.setField(gqs, "predicateEvaluationService", evaluator);
        LayerSystemService layerSystemService = new LayerSystemService();
        ReflectionTestUtils.setField(layerSystemService, "predicateEvaluationService", evaluator);
        ReflectionTestUtils.setField(layerSystemService, "staticEffectRegistry", staticEffectRegistry);
        ReflectionTestUtils.setField(layerSystemService, "gameQueryService", gqs);
        ReflectionTestUtils.setField(gqs, "layerSystemService", layerSystemService);
        StaticAbilitiesInForceWiring.wire(gqs, layerSystemService, null);
        SubjectResolutionService subjectResolutionService = new SubjectResolutionService(gqs, evaluator, null);
        ReflectionTestUtils.setField(layerSystemService, "subjectResolutionService", subjectResolutionService);
        ReflectionTestUtils.setField(gqs, "subjectResolutionService", subjectResolutionService);
        ReflectionTestUtils.setField(gqs, "permanentFinisher", new PermanentFinisher(gqs, layerSystemService,
                staticEffectRegistry, null, evaluator, subjectResolutionService));

        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gd.orderedPlayerIds.add(player1Id);
        gd.orderedPlayerIds.add(player2Id);
        gd.playerIds.add(player1Id);
        gd.playerIds.add(player2Id);
        gd.playerIdToName.put(player1Id, "Player1");
        gd.playerIdToName.put(player2Id, "Player2");
        gd.playerBattlefields.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerBattlefields.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerHands.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerGraveyards.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player1Id, Collections.synchronizedList(new ArrayList<>()));
        gd.playerDecks.put(player2Id, Collections.synchronizedList(new ArrayList<>()));
    }

    private static Card createCreature(String name, CardColor color) {
        Card card = createCard(name, CardType.CREATURE, "{1}", color);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private static Card createTargetingSpell(String name, CardColor color) {
        Card card = createCard(name, CardType.INSTANT, "{R}", color);
        card.addSpellEffect(DealDamageEffect.toAnyTarget(2));
        return card;
    }

    private static Card createCard(String name, CardType type, String manaCost, CardColor color) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        card.setManaCost(manaCost);
        card.setColor(color);
        card.setColors(color == null ? List.of() : List.of(color));
        return card;
    }

    private Permanent addPermanent(UUID playerId, Card card) {
        Permanent permanent = new Permanent(card);
        gd.playerBattlefields.get(playerId).add(permanent);
        return permanent;
    }

    @Test
    @DisplayName("matches StackEntryControlledByEnchantedPlayerPredicate against the source attachment")
    void matchesControlledByEnchantedPlayerPredicate() {
        Permanent source = new Permanent(createCreature("Curse", CardColor.BLACK));
        source.setAttachedTo(player2Id);
        StackEntry entry = new StackEntry(createCreature("Bear", CardColor.GREEN), player2Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryControlledByEnchantedPlayerPredicate(), player1Id, source))
                .isTrue();
        StackEntry opponentEntry = new StackEntry(createCreature("Bear", CardColor.GREEN), player1Id);
        assertThat(evaluator.matchesStackEntryPredicate(gd, opponentEntry,
                new StackEntryControlledByEnchantedPlayerPredicate(), player1Id, source))
                .isFalse();
    }

    @Test
    @DisplayName("matches StackEntryIsFirstSpellOfKindThisTurnPredicate only for its caster's first spell of a kind")
    void matchesFirstSpellOfKindPredicate() {
        var instant = new CardTypePredicate(CardType.INSTANT);
        var sorcery = new CardTypePredicate(CardType.SORCERY);
        var firstOfKind = new StackEntryIsFirstSpellOfKindThisTurnPredicate(List.of(instant, sorcery));
        Card firstInstant = createTargetingSpell("Shock", CardColor.RED);
        Card secondInstant = createTargetingSpell("Spark", CardColor.RED);
        Card firstSorcery = createTargetingSpell("Lava Axe", CardColor.RED);
        firstSorcery.setType(CardType.SORCERY);
        Card creature = createCreature("Bear", CardColor.GREEN);

        castEarlierThisTurn(gd, player1Id, firstInstant);
        assertThat(evaluator.matchesStackEntryPredicate(gd, new StackEntry(firstInstant, player1Id), firstOfKind,
                player1Id, null)).isTrue();
        castEarlierThisTurn(gd, player1Id, secondInstant);
        assertThat(evaluator.matchesStackEntryPredicate(gd, new StackEntry(secondInstant, player1Id), firstOfKind,
                player1Id, null)).isFalse();
        // The first sorcery is a first spell of a kind after two instants.
        castEarlierThisTurn(gd, player1Id, firstSorcery);
        assertThat(evaluator.matchesStackEntryPredicate(gd, new StackEntry(firstSorcery, player1Id), firstOfKind,
                player1Id, null)).isTrue();
        // A copy of a card is cast (CR 707.12), a copy put on the stack isn't (CR 707.10).
        StackEntry sorceryCopy = new StackEntry(firstSorcery, player1Id);
        sorceryCopy.setCopy(true);
        assertThat(evaluator.matchesStackEntryPredicate(gd, sorceryCopy, firstOfKind, player1Id, null)).isFalse();
        sorceryCopy.setCastCopy(true);
        assertThat(evaluator.matchesStackEntryPredicate(gd, sorceryCopy, firstOfKind, player1Id, null)).isTrue();
        // A spell of none of the kinds never matches.
        castEarlierThisTurn(gd, player1Id, creature);
        assertThat(evaluator.matchesStackEntryPredicate(gd, new StackEntry(creature, player1Id), firstOfKind,
                player1Id, null)).isFalse();
    }

    @Test
    @DisplayName("matches StackEntryHasTypeShowingOnSourceTrackerPredicate for a tracked type without a counter")
    void matchesTypeShowingOnSourceTrackerPredicate() {
        Permanent source = new Permanent(createCreature("Bucket List", CardColor.BLUE));
        var showing = new StackEntryHasTypeShowingOnSourceTrackerPredicate(
                Set.of(CardType.ARTIFACT, CardType.CREATURE));
        StackEntry creatureSpell = new StackEntry(createCreature("Bear", CardColor.GREEN), player1Id);
        Card instant = createTargetingSpell("Shock", CardColor.RED);
        StackEntry instantSpell = new StackEntry(instant, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, creatureSpell, showing, player1Id, source)).isTrue();
        assertThat(evaluator.matchesStackEntryPredicate(gd, instantSpell, showing, player1Id, source)).isFalse();
        assertThat(evaluator.matchesStackEntryPredicate(gd, creatureSpell, showing, player1Id, null)).isFalse();

        source.setTrackedSpellCardTypesSourceCardId(source.getCard().getId());
        source.getTrackedSpellCardTypes().add(CardType.CREATURE);
        assertThat(evaluator.matchesStackEntryPredicate(gd, creatureSpell, showing, player1Id, source)).isFalse();

        // A tracker list kept for another card is empty for this one.
        source.setTrackedSpellCardTypesSourceCardId(UUID.randomUUID());
        assertThat(evaluator.matchesStackEntryPredicate(gd, creatureSpell, showing, player1Id, source)).isTrue();
    }

    @Test
    @DisplayName("matches StackEntryTypeInPredicate")
    void matchesTypeInPredicate() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTypeInPredicate(Set.of(StackEntryType.CREATURE_SPELL)), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("rejects StackEntryTypeInPredicate when not matching")
    void rejectsTypeInPredicateWhenNotMatching() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL)), player2Id))
                .isFalse();
    }

    @Test
    @DisplayName("matches StackEntryColorInPredicate")
    void matchesColorInPredicate() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryColorInPredicate(Set.of(CardColor.GREEN)), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("rejects StackEntryColorInPredicate when not matching")
    void rejectsColorInPredicateWhenNotMatching() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryColorInPredicate(Set.of(CardColor.RED)), player2Id))
                .isFalse();
    }

    @Test
    @DisplayName("StackEntryTargetsOpponentPredicate matches a spell targeting an opponent of the evaluator")
    void targetsOpponentPredicateMatchesOpponentTarget() {
        Card card = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1Id, "Bolt",
                card.getCastingCostsAndSpellEffects(), 0, player2Id, Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsOpponentPredicate(), player1Id)).isTrue();
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsOpponentPredicate(), player2Id)).isFalse();
    }

    @Test
    @DisplayName("StackEntryTargetsOpponentPredicate does not match a spell targeting a permanent")
    void targetsOpponentPredicateRejectsPermanentTarget() {
        Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
        Card card = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1Id, "Bolt",
                card.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsOpponentPredicate(), player1Id)).isFalse();
    }

    @Test
    @DisplayName("matches StackEntryIsSingleTargetPredicate with single target")
    void matchesSingleTargetPredicate() {
        Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
        Card card = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1Id, "Bolt",
                card.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryIsSingleTargetPredicate(), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("StackEntryHasOneTargetPredicate matches one target chosen once")
    void hasOneTargetPredicateMatchesOneTarget() {
        Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
        Card card = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1Id, "Bolt",
                card.getCastingCostsAndSpellEffects(), 0, target.getId(), Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry, new StackEntryHasOneTargetPredicate(), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("StackEntryHasOneTargetPredicate rejects a spell naming the same creature in two targets")
    void hasOneTargetPredicateRejectsTheSameTargetTwice() {
        Permanent target = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
        Card card = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, card, player1Id, "Bolt",
                card.getCastingCostsAndSpellEffects(), 0, List.of(target.getId(), target.getId()));

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry, new StackEntryIsSingleTargetPredicate(), player2Id))
                .isTrue();
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry, new StackEntryHasOneTargetPredicate(), player2Id))
                .isFalse();
    }

    @Test
    @DisplayName("rejects StackEntryIsSingleTargetPredicate when no target")
    void rejectsSingleTargetPredicateWhenNoTarget() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryIsSingleTargetPredicate(), player2Id))
                .isFalse();
    }

    @Test
    @DisplayName("StackEntryHasTargetPredicate always returns true")
    void hasTargetPredicateAlwaysReturnsTrue() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryHasTargetPredicate(), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("matches StackEntryManaValuePredicate")
    void matchesManaValuePredicate() {
        Card card = createCreature("Bear", CardColor.GREEN);
        card.setManaCost("{1}{G}"); // mana value 2
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryManaValuePredicate(2), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("rejects StackEntryManaValuePredicate when not matching")
    void rejectsManaValuePredicateWhenNotMatching() {
        Card card = createCreature("Bear", CardColor.GREEN);
        card.setManaCost("{1}{G}"); // mana value 2
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryManaValuePredicate(3), player2Id))
                .isFalse();
    }

    @Test
    @DisplayName("matches StackEntryManaSpentLessThanManaValuePredicate only when mana spent is lower")
    void matchesManaSpentLessThanManaValuePredicate() {
        Card card = createCreature("Bear", CardColor.GREEN);
        card.setManaCost("{2}{G}");
        StackEntry entry = new StackEntry(card, player1Id);

        entry.setManaSpentOnCast(SpentMana.of(ManaColor.COLORLESS, 2));
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryManaSpentLessThanManaValuePredicate(), player2Id))
                .isTrue();

        entry.setManaSpentOnCast(SpentMana.of(ManaColor.COLORLESS, 3));
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryManaSpentLessThanManaValuePredicate(), player2Id))
                .isFalse();
    }

    @Test
    @DisplayName("matches StackEntryColoredManaSpentPredicate only when colored mana was spent to cast the spell")
    void matchesColoredManaSpentPredicate() {
        Card card = createCreature("Golem", CardColor.GREEN);
        card.setManaCost("{2}");
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryColoredManaSpentPredicate(), player2Id))
                .isFalse();

        entry.setManaSpentOnCast(SpentMana.of(ManaColor.RED, 1));
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryColoredManaSpentPredicate(), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("matches StackEntryMaxManaValuePredicate at and below the limit")
    void matchesMaxManaValuePredicate() {
        Card card = createCreature("Spider", CardColor.GREEN);
        card.setManaCost("{3}{G}"); // mana value 4
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryMaxManaValuePredicate(4), player2Id))
                .isTrue();
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryMaxManaValuePredicate(5), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("rejects StackEntryMaxManaValuePredicate above the limit")
    void rejectsMaxManaValuePredicateAboveLimit() {
        Card card = createCreature("Angel", CardColor.WHITE);
        card.setManaCost("{3}{W}{W}"); // mana value 5
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryMaxManaValuePredicate(4), player2Id))
                .isFalse();
    }

    @Test
    @DisplayName("Mana value equal to the source's counters counts every X symbol")
    void sourceCounterPredicateCountsEveryXSymbol() {
        Permanent source = addPermanent(player1Id, createCreature("Source", CardColor.GREEN));
        source.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.CHARGE, 4);
        Card spell = createCreature("Double X", CardColor.GREEN);
        spell.setManaCost("{X}{X}");
        StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, spell, player2Id,
                "Double X", List.of(), 2);
        var predicate = new com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsSourceCountersPredicate(
                com.github.laxika.magicalvibes.model.CounterType.CHARGE);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry, predicate, player1Id, source)).isTrue();
        source.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.CHARGE, 2);
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry, predicate, player1Id, source)).isFalse();
        Card noCostSpell = createCreature("No mana cost", CardColor.GREEN);
        noCostSpell.setManaCost(null);
        StackEntry noCostEntry = new StackEntry(StackEntryType.CREATURE_SPELL, noCostSpell, player2Id,
                "No mana cost", List.of(), 0);
        source.setCounterCount(com.github.laxika.magicalvibes.model.CounterType.CHARGE, 0);
        assertThat(evaluator.matchesStackEntryPredicate(gd, noCostEntry, predicate, player1Id, source)).isTrue();
    }

    @Test
    @DisplayName("matches a spell whose mana value equals the source power")
    void matchesManaValueEqualToSourcePower() {
        Permanent source = addPermanent(player1Id, createCreature("Source", CardColor.GREEN));
        Card card = createCreature("Matching creature", CardColor.GREEN);
        card.setManaCost("{2}");
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryManaValueEqualsSourcePowerPredicate(), player1Id, source))
                .isTrue();
    }

    @Test
    @DisplayName("includes the chosen X when matching the source power")
    void includesChosenXWhenMatchingSourcePower() {
        Permanent source = addPermanent(player1Id, createCreature("Source", CardColor.GREEN));
        Card card = createCreature("X creature", CardColor.GREEN);
        card.setManaCost("{1}{X}");
        StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, card, player1Id,
                "X creature", List.of(), 1);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryManaValueEqualsSourcePowerPredicate(), player1Id, source))
                .isTrue();
    }

    @Test
    @DisplayName("matches a spell's mana value, power, or toughness against the source chosen number")
    void matchesManaValuePowerOrToughnessAgainstSourceChosenNumber() {
        Permanent source = new Permanent(createCreature("Source", CardColor.BLUE));
        source.setChosenNumber(4);

        Card powerMatchingCard = createCreature("Power match", CardColor.GREEN);
        powerMatchingCard.setManaCost("{2}");
        powerMatchingCard.setPower(4);
        powerMatchingCard.setToughness(3);
        StackEntry powerMatchingEntry = new StackEntry(powerMatchingCard, player2Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, powerMatchingEntry,
                new StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate(),
                player1Id, source)).isTrue();

        Card toughnessMatchingCard = createCreature("Toughness match", CardColor.GREEN);
        toughnessMatchingCard.setManaCost("{2}");
        toughnessMatchingCard.setPower(3);
        toughnessMatchingCard.setToughness(4);
        StackEntry toughnessMatchingEntry = new StackEntry(toughnessMatchingCard, player2Id);
        assertThat(evaluator.matchesStackEntryPredicate(gd, toughnessMatchingEntry,
                new StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate(),
                player1Id, source)).isTrue();

        Card nonmatchingCard = createCreature("No match", CardColor.GREEN);
        nonmatchingCard.setManaCost("{2}");
        nonmatchingCard.setPower(3);
        nonmatchingCard.setToughness(3);
        StackEntry nonmatchingEntry = new StackEntry(nonmatchingCard, player2Id);
        assertThat(evaluator.matchesStackEntryPredicate(gd, nonmatchingEntry,
                new StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate(),
                player1Id, source)).isFalse();

        Card xCard = createCreature("X spell", CardColor.BLUE);
        xCard.setManaCost("{X}{U}");
        StackEntry xEntry = new StackEntry(StackEntryType.CREATURE_SPELL, xCard, player2Id,
                "X spell", List.of(), 3);

        assertThat(evaluator.matchesStackEntryPredicate(gd, xEntry,
                new StackEntryManaValuePowerOrToughnessEqualsSourceChosenNumberPredicate(),
                player1Id, source)).isTrue();
    }

    @Test
    @DisplayName("A gained ability reads only the number chosen for its own linked abilities")
    void gainedAbilityReadsOnlyTheNumberChosenForIt() {
        Permanent source = new Permanent(createCreature("Source", CardColor.BLUE));
        source.setChosenNumber(4);
        String gainLink = LinkedScope.gainLink(UUID.randomUUID());
        source.updateChoices(gainLink, choices -> choices.withNumber(2));
        Card four = createCreature("Four", CardColor.GREEN);
        four.setManaCost("{4}");
        Card two = createCreature("Two", CardColor.GREEN);
        two.setManaCost("{2}");
        StackEntryManaValueEqualsSourceChosenNumberPredicate predicate =
                new StackEntryManaValueEqualsSourceChosenNumberPredicate();

        assertThat(evaluator.matchesStackEntryPredicate(gd, new StackEntry(four, player2Id), predicate, player1Id,
                source, null, null)).isTrue();
        assertThat(evaluator.matchesStackEntryPredicate(gd, new StackEntry(four, player2Id), predicate, player1Id,
                source, null, gainLink)).isFalse();
        assertThat(evaluator.matchesStackEntryPredicate(gd, new StackEntry(two, player2Id), predicate, player1Id,
                source, null, gainLink)).isTrue();
        assertThat(evaluator.matchesStackEntryPredicate(gd, new StackEntry(four, player2Id), predicate, player1Id,
                source, null, LinkedScope.gainLink(UUID.randomUUID()))).isFalse();
    }

    @Test
    @DisplayName("matches a spell with power or toughness at most a fixed number")
    void matchesPowerOrToughnessAtMost() {
        Card powerMatchingCard = createCreature("Power match", CardColor.GREEN);
        powerMatchingCard.setPower(2);
        powerMatchingCard.setToughness(4);
        StackEntry powerMatchingEntry = new StackEntry(powerMatchingCard, player2Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, powerMatchingEntry,
                new StackEntryPowerOrToughnessAtMostPredicate(2), player1Id)).isTrue();

        Card toughnessMatchingCard = createCreature("Toughness match", CardColor.GREEN);
        toughnessMatchingCard.setPower(4);
        toughnessMatchingCard.setToughness(2);
        StackEntry toughnessMatchingEntry = new StackEntry(toughnessMatchingCard, player2Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, toughnessMatchingEntry,
                new StackEntryPowerOrToughnessAtMostPredicate(2), player1Id)).isTrue();

        Card nonmatchingCard = createCreature("No match", CardColor.GREEN);
        nonmatchingCard.setPower(3);
        nonmatchingCard.setToughness(3);
        StackEntry nonmatchingEntry = new StackEntry(nonmatchingCard, player2Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, nonmatchingEntry,
                new StackEntryPowerOrToughnessAtMostPredicate(2), player1Id)).isFalse();
    }

    @Test
    @DisplayName("A base power and toughness the spell got on the stack is what a power-or-toughness predicate reads")
    void powerOrToughnessAtMostReadsBasePowerToughnessSetOnTheStack() {
        Card card = createCreature("Big", CardColor.GREEN);
        card.setPower(4);
        card.setToughness(4);
        StackEntry entry = new StackEntry(card, player2Id);
        entry.setBasePowerOverrideOnEntry(1);
        entry.setBaseToughnessOverrideOnEntry(1);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryPowerOrToughnessAtMostPredicate(2), player1Id)).isTrue();
    }

    @Test
    @DisplayName("A colour and a subtype the spell gained on the stack count for colour and subtype predicates")
    void colourAndSubtypeGainedOnTheStackCount() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player2Id);
        entry.getGrantedColorsOnEntry().add(CardColor.BLACK);
        entry.getGrantedSubtypesOnEntry().add(CardSubtype.BIRD);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryColorInPredicate(Set.of(CardColor.BLACK)), player1Id)).isTrue();
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryIsMulticoloredPredicate(), player1Id)).isTrue();
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntrySubtypeInPredicate(Set.of(CardSubtype.BIRD)), player1Id)).isTrue();
    }

    @Test
    @DisplayName("StackEntryMaxManaValuePredicate counts the chosen X (CR 107.3a)")
    void maxManaValuePredicateCountsChosenX() {
        Card card = createCreature("X Spell", CardColor.BLUE);
        card.setManaCost("{X}{U}"); // mana value 1 + chosen X
        StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, card, player1Id,
                "X Spell", List.of(), 4);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryMaxManaValuePredicate(4), player2Id))
                .isFalse();
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryMaxManaValuePredicate(5), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("StackEntryManaValueAtMostControllerGraveyardCountPredicate uses the spell controller's graveyard")
    void manaValueAtMostControllerGraveyardCountMatches() {
        Card card = createCreature("Bear", CardColor.GREEN);
        card.setManaCost("{2}");
        StackEntry entry = new StackEntry(StackEntryType.CREATURE_SPELL, card, player1Id,
                "Bear", List.of(), 0);
        gd.playerGraveyards.get(player1Id).add(createCreature("Graveyard Bear", CardColor.GREEN));
        gd.playerGraveyards.get(player1Id).add(createCreature("Graveyard Bear", CardColor.GREEN));

        StackEntryManaValueAtMostControllerGraveyardCountPredicate predicate =
                new StackEntryManaValueAtMostControllerGraveyardCountPredicate();

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry, predicate, player2Id)).isTrue();

        gd.playerGraveyards.get(player1Id).clear();
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry, predicate, player2Id)).isFalse();
    }

    @Test
    @DisplayName("matches StackEntryTargetsYourPermanentPredicate when targeting your permanent")
    void matchesTargetsYourPermanentPredicate() {
        Permanent p1Creature = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
        Card spell = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                spell.getCastingCostsAndSpellEffects(), 0, p1Creature.getId(), Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsYourPermanentPredicate(), player1Id))
                .isTrue();
    }

    @Test
    @DisplayName("rejects StackEntryTargetsYourPermanentPredicate when not targeting your permanent")
    void rejectsTargetsYourPermanentPredicateWhenNotTargetingYours() {
        Permanent p2Creature = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
        Card spell = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Bolt",
                spell.getCastingCostsAndSpellEffects(), 0, p2Creature.getId(), Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsYourPermanentPredicate(), player1Id))
                .isFalse();
    }

    @Test
    @DisplayName("matches StackEntryTargetsYourPermanentPredicate via multi-target")
    void matchesTargetsYourPermanentPredicateViaMultiTarget() {
        Permanent p1Creature = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
        Card spell = createTargetingSpell("Multi", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player2Id, "Multi",
                spell.getCastingCostsAndSpellEffects(), 0, List.of(p1Creature.getId()));

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsYourPermanentPredicate(), player1Id))
                .isTrue();
    }

    @Test
    @DisplayName("matches StackEntryTargetsYouOrCreatureYouControlPredicate when targeting your creature")
    void matchesTargetsYouOrCreatureWhenTargetingYourCreature() {
        Permanent p1Creature = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
        Card spell = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                spell.getCastingCostsAndSpellEffects(), 0, p1Creature.getId(), Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsYouOrCreatureYouControlPredicate(), player1Id))
                .isTrue();
    }

    @Test
    @DisplayName("matches StackEntryTargetsYouOrCreatureYouControlPredicate when targeting you (the player)")
    void matchesTargetsYouOrCreatureWhenTargetingPlayer() {
        Card spell = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                spell.getCastingCostsAndSpellEffects(), 0, player1Id, Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsYouOrCreatureYouControlPredicate(), player1Id))
                .isTrue();
    }

    @Test
    @DisplayName("rejects StackEntryTargetsYouOrCreatureYouControlPredicate when targeting opponent's creature")
    void rejectsTargetsYouOrCreatureWhenTargetingOpponentsCreature() {
        Permanent p2Creature = addPermanent(player2Id, createCreature("Bear", CardColor.GREEN));
        Card spell = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Bolt",
                spell.getCastingCostsAndSpellEffects(), 0, p2Creature.getId(), Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsYouOrCreatureYouControlPredicate(), player1Id))
                .isFalse();
    }

    @Test
    @DisplayName("rejects StackEntryTargetsYouOrCreatureYouControlPredicate when targeting opponent player")
    void rejectsTargetsYouOrCreatureWhenTargetingOpponentPlayer() {
        Card spell = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Bolt",
                spell.getCastingCostsAndSpellEffects(), 0, player2Id, Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsYouOrCreatureYouControlPredicate(), player1Id))
                .isFalse();
    }

    @Test
    @DisplayName("matches StackEntryTargetsSourcePredicate when targeting the source permanent")
    void matchesTargetsSourcePredicate() {
        Permanent source = addPermanent(player1Id, createCreature("Mistfolk", CardColor.BLUE));
        Card spell = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                spell.getCastingCostsAndSpellEffects(), 0, source.getId(), Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsSourcePredicate(), player1Id, source))
                .isTrue();
    }

    @Test
    @DisplayName("rejects StackEntryTargetsSourcePredicate when targeting a different permanent")
    void rejectsTargetsSourcePredicateWhenTargetingOther() {
        Permanent source = addPermanent(player1Id, createCreature("Mistfolk", CardColor.BLUE));
        Permanent other = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
        Card spell = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                spell.getCastingCostsAndSpellEffects(), 0, other.getId(), Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsSourcePredicate(), player1Id, source))
                .isFalse();
    }

    @Test
    @DisplayName("rejects StackEntryTargetsSourcePredicate when source is null")
    void rejectsTargetsSourcePredicateWithoutSource() {
        Permanent creature = addPermanent(player1Id, createCreature("Mistfolk", CardColor.BLUE));
        Card spell = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player2Id, "Bolt",
                spell.getCastingCostsAndSpellEffects(), 0, creature.getId(), Map.of());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsSourcePredicate(), player1Id))
                .isFalse();
    }

    @Test
    @DisplayName("matches StackEntryTargetsYouOrCreatureYouControlPredicate via multi-target")
    void matchesTargetsYouOrCreatureViaMultiTarget() {
        Permanent p1Creature = addPermanent(player1Id, createCreature("Bear", CardColor.GREEN));
        Card spell = createTargetingSpell("Multi", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, spell, player2Id, "Multi",
                spell.getCastingCostsAndSpellEffects(), 0, List.of(p1Creature.getId()));

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryTargetsYouOrCreatureYouControlPredicate(), player1Id))
                .isTrue();
    }

    @Test
    @DisplayName("matches AllOfPredicate when all inner predicates match")
    void matchesAllOfPredicate() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryAllOfPredicate(List.of(
                        new StackEntryTypeInPredicate(Set.of(StackEntryType.CREATURE_SPELL)),
                        new StackEntryColorInPredicate(Set.of(CardColor.GREEN))
                )), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("rejects AllOfPredicate when one inner predicate does not match")
    void rejectsAllOfPredicate() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryAllOfPredicate(List.of(
                        new StackEntryTypeInPredicate(Set.of(StackEntryType.CREATURE_SPELL)),
                        new StackEntryColorInPredicate(Set.of(CardColor.RED))
                )), player2Id))
                .isFalse();
    }

    @Test
    @DisplayName("matches AnyOfPredicate when one inner predicate matches")
    void matchesAnyOfPredicate() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryAnyOfPredicate(List.of(
                        new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL)),
                        new StackEntryColorInPredicate(Set.of(CardColor.GREEN))
                )), player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("rejects AnyOfPredicate when no inner predicate matches")
    void rejectsAnyOfPredicate() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryAnyOfPredicate(List.of(
                        new StackEntryTypeInPredicate(Set.of(StackEntryType.INSTANT_SPELL)),
                        new StackEntryColorInPredicate(Set.of(CardColor.RED))
                )), player2Id))
                .isFalse();
    }

    @Test
    @DisplayName("matches NotPredicate when inner does not match")
    void matchesNotPredicate() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryNotPredicate(new StackEntryColorInPredicate(Set.of(CardColor.RED))),
                player2Id))
                .isTrue();
    }

    @Test
    @DisplayName("rejects NotPredicate when inner matches")
    void rejectsNotPredicate() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player1Id);

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryNotPredicate(new StackEntryColorInPredicate(Set.of(CardColor.GREEN))),
                player2Id))
                .isFalse();
    }

    @Test
    @DisplayName("An ability has the characteristics of the permanent it came from, also once that permanent is gone")
    void abilityIsJudgedByItsSource() {
        Card printed = createCreature("Bear", CardColor.GREEN);
        Card current = createCard("Relic", CardType.ARTIFACT, "{2}", CardColor.RED);
        current.setSubtypes(List.of(CardSubtype.EQUIPMENT));
        Permanent source = addPermanent(player1Id, current);
        StackEntry ability = new StackEntry(StackEntryType.ACTIVATED_ABILITY, printed, player1Id, "ability", List.of(),
                null, source.getId());

        assertJudgedBySource(ability);

        gd.playerBattlefields.get(player1Id).remove(source);
        ability.setSourcePermanentSnapshot(source);
        assertJudgedBySource(ability);
    }

    private void assertJudgedBySource(StackEntry ability) {
        assertThat(matches(ability, new StackEntryColorInPredicate(Set.of(CardColor.RED)))).isTrue();
        assertThat(matches(ability, new StackEntryColorInPredicate(Set.of(CardColor.GREEN)))).isFalse();
        assertThat(matches(ability, new StackEntryCardTypeInPredicate(Set.of(CardType.ARTIFACT)))).isTrue();
        assertThat(matches(ability, new StackEntryCardTypeInPredicate(Set.of(CardType.CREATURE)))).isFalse();
        assertThat(matches(ability, new StackEntrySubtypeInPredicate(Set.of(CardSubtype.EQUIPMENT)))).isTrue();
    }

    private boolean matches(StackEntry entry, StackEntryPredicate predicate) {
        return evaluator.matchesStackEntryPredicate(gd, entry, predicate, player2Id);
    }

    @Test
    @DisplayName("Combat damage on the stack is not an activated or triggered ability")
    void combatDamageIsNoAbility() {
        StackEntry damage = TestStackDoor.triggered(createCreature("Bear", CardColor.GREEN), player1Id,
                "combat damage", List.of(new CombatDamageResolutionEffect()));

        assertThat(evaluator.matchesStackEntryPredicate(gd, damage,
                new StackEntryTypeInPredicate(Set.of(StackEntryType.TRIGGERED_ABILITY)), player2Id)).isFalse();
    }

    @Test
    @DisplayName("A negated predicate about the spell's targets judges the targets")
    void negatedTargetPredicateJudgesTheTargets() {
        Card spell = createTargetingSpell("Bolt", CardColor.RED);
        StackEntry entry = new StackEntry(StackEntryType.INSTANT_SPELL, spell, player1Id, "Bolt",
                spell.getCastingCostsAndSpellEffects(), 0, player2Id, Map.of());
        var targetsNotYou = new StackEntryNotPredicate(new StackEntryTargetsYouPredicate());

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry, targetsNotYou, player2Id)).isFalse();
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry, targetsNotYou, player1Id)).isTrue();
    }

    @Test
    @DisplayName("A perpetual change to a creature card counts for its spell's power and toughness")
    void perpetualChangeCountsForTheSpell() {
        Card card = createCreature("Bear", CardColor.GREEN);
        StackEntry entry = new StackEntry(card, player2Id);
        gd.perpetualCardPowerToughnessModifiers.put(card.getId(), new CardPowerToughnessModifier(1, 1));

        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryPowerOrToughnessAtMostPredicate(2), player1Id)).isFalse();
        assertThat(evaluator.matchesStackEntryPredicate(gd, entry,
                new StackEntryManaValuePowerOrToughnessEqualsPredicate(3), player1Id)).isTrue();
    }
}
