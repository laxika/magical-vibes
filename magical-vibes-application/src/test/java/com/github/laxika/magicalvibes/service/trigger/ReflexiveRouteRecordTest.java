package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.cards.a.AirElemental;
import com.github.laxika.magicalvibes.cards.a.AnointedProcession;
import com.github.laxika.magicalvibes.cards.e.EleshNornMotherOfMachines;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.TorporOrb;
import com.github.laxika.magicalvibes.model.effect.EarthbendTargetLandEffect;
import com.github.laxika.magicalvibes.model.effect.FightTargetsEffect;
import com.github.laxika.magicalvibes.model.effect.ExertAsItAttacksEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsEffect;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenThenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentControlledByPlayerToHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueAtMostEventValuePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

/**
 * A reflexive triggered ability an effect handler builds ("when you do, ...") records what the ability that made it
 * was about, whichever way it reaches the stack: with nothing to choose, with a target or with a graveyard card
 * chosen as it is put there (CR 603.12, CR 603.3d), so an effect of it reads the event: "that spell's mana value" is the
 * mana value of the spell the ability that made it triggered for.
 *
 * <p>Each case puts a fixture creature with "Whenever this creature deals combat damage to a player, [continuation]"
 * on the battlefield, lets it deal combat damage, keeps a copy of the triggered ability's entry, resolves it, answers
 * the choices the reflexive ability asks, and compares the reflexive entry's record of the trigger event, field by
 * field, with the entry that made it. The continuations are the effect handlers' ("when you do" after a counter is
 * removed, cards are exiled or drawn) and the choice handlers' follow-ups (after a card is discarded, a permanent is
 * returned to its owner's hand, another creature is sacrificed, a permanent is exiled), the accepted "you may" of
 * the resolving ability, a paid cost's "if you do", and a target group of the card walked target by target.</p>
 */
@CardUsed({GrizzlyBears.class, AirElemental.class, AnointedProcession.class, Divination.class, Forest.class,
        EleshNornMotherOfMachines.class, TorporOrb.class})
class ReflexiveRouteRecordTest extends BaseCardTest {

    private static final Pattern RECORD_FIELD_NAME = Pattern.compile("^(triggering|event)[A-Z].*|.*AtTrigger$");

    private static final Set<String> NAMED_RECORD_FIELDS = Set.of(
            "attackedTargetId", "attackingPermanentSnapshots", "defendingPlayerId", "grantingPermanentId",
            "dyingPermanentManaValue", "linkedExiledCardId", "attachedPermanentSnapshot", "sourceGraveyardEntryVersion",
            "sourcePermanentSnapshot", "xValue", "alternateCost", "producedManaColors");

    private static final List<Field> RECORD_FIELDS = Arrays.stream(StackEntry.class.getDeclaredFields())
            .filter(field -> !Modifier.isStatic(field.getModifiers()) && !field.isSynthetic())
            .filter(field -> RECORD_FIELD_NAME.matcher(field.getName()).matches()
                    || NAMED_RECORD_FIELDS.contains(field.getName()))
            .sorted(Comparator.comparing(Field::getName))
            .peek(field -> field.setAccessible(true))
            .toList();

    enum Continuation {
        QUEUE_REFLEXIVE(QueueReflexiveAbilityEffect::new),
        REMOVE_COUNTER(effect -> SequenceEffect.of(RemoveCountersEffect.fromSelf(CounterType.PLUS_ONE_PLUS_ONE, 1),
                new ConditionalEffect(HappenedThisWay.removedCounters(), new QueueReflexiveAbilityEffect(effect)))),
        EXILE_GRAVEYARD_CARDS(effect -> SequenceEffect.of(ExileCardsEffect.fromOwnGraveyard(2, null),
                new ConditionalEffect(HappenedThisWay.atLeast(StepKind.EXILE, 2), new QueueReflexiveAbilityEffect(effect)))),
        DRAW_THEN(effect -> SequenceEffect.of(new DrawCardEffect(1),
                new ConditionalEffect(HappenedThisWay.drew(), new QueueReflexiveAbilityEffect(effect)))),
        DISCARD_THEN(effect -> SequenceEffect.of(
                DiscardEffect.matching(1, Subjects.you(), new CardTypePredicate(CardType.CREATURE)),
                new ConditionalEffect(HappenedThisWay.discarded(), new QueueReflexiveAbilityEffect(effect)))),
        BOUNCE_THEN(effect -> SequenceEffect.of(
                ReturnPermanentControlledByPlayerToHandEffect.controller(new PermanentIsCreaturePredicate(), "creature"),
                new ConditionalEffect(HappenedThisWay.returned(), new QueueReflexiveAbilityEffect(effect)))),
        SACRIFICE_THEN(effect -> SequenceEffect.of(
                new SacrificePermanentsEffect(1, new PermanentIsCreaturePredicate(), Subjects.you()),
                new ConditionalEffect(HappenedThisWay.sacrificed(), new QueueReflexiveAbilityEffect(effect)))),
        EXILE_THEN_EXILE_MATCHING(effect -> SequenceEffect.of(
                ChoosePermanentsEffect.exactly(1,
                        Subjects.controlledBy(Subjects.you(), new PermanentIsCreaturePredicate()), "a creature"),
                new ExileTargetPermanentEffect(Subjects.thisWay(StepKind.CHOOSE)),
                new ConditionalEffect(HappenedThisWay.exiled(), new QueueReflexiveAbilityEffect(
                        ExileTargetPermanentEffect.all(new PermanentIsCreaturePredicate()))))),
        CREATE_TOKEN_THEN(effect -> new CreateTokenThenEffect(CreateTokenEffect.ofTreasureToken(1), effect)),
        CREATE_TOKEN_ABOUT_THAT_TOKEN(effect -> CreateTokenThenEffect.aboutThatToken(
                CreateTokenEffect.ofTreasureToken(1), effect)),
        EXILE_OWN_GRAVEYARD_CARD(effect -> new MayEffect(SequenceEffect.of(
                ExileCardsEffect.fromOwnGraveyard(1, new CardTypePredicate(CardType.CREATURE)),
                new ConditionalEffect(HappenedThisWay.exiled(), new QueueReflexiveAbilityEffect(effect))),
                "Exile a creature card?")),
        MAY_THEN(effect -> new MayEffect(new QueueReflexiveAbilityEffect(effect), "Do it?")),
        PAID_COST_THEN(effect -> UnlessPaysEffect.youMayPayLife(1, new QueueReflexiveAbilityEffect(effect))),
        WHEN_IT_ENTERS(effect -> SequenceEffect.of(
                LookAtTopCardsEffect.mayPutMatchingOntoBattlefieldRestOnBottomRandom(3,
                        new CardTypePredicate(CardType.CREATURE)),
                QueueReflexiveAbilityEffect.whenEnters(new MayEffect(effect, "Follow up?"),
                        Subjects.returnedThisResolution(), null))),
        AFTER_CAST(effect -> CastCardEffect.of(Subjects.targetCard(new CardAllOfPredicate(List.of(CardPredicateUtils.instantOrSorcery(), new CardTypePredicate(CardType.SORCERY))), GraveyardSearchScope.CONTROLLERS_GRAVEYARD)).withoutPayingItsManaCost().ifCast(new QueueReflexiveAbilityEffect(effect)));

        private final Function<CardEffect, CardEffect> wrap;

        Continuation(Function<CardEffect, CardEffect> wrap) {
            this.wrap = wrap;
        }
    }

    enum Route {
        PLAIN, TARGET, GRAVEYARD_CARD, TARGET_GROUP;

        CardEffect effect() {
            return switch (this) {
                case PLAIN -> new GainLifeEffect(1);
                case TARGET, TARGET_GROUP -> new DestroyTargetPermanentEffect();
                case GRAVEYARD_CARD -> ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.HAND)
                        .filter(new CardTypePredicate(CardType.CREATURE))
                        .targetGraveyard(true)
                        .build();
            };
        }
    }

    static Stream<Arguments> cases() {
        return Stream.of(
                Arguments.of(Continuation.QUEUE_REFLEXIVE, Route.PLAIN),
                Arguments.of(Continuation.QUEUE_REFLEXIVE, Route.TARGET),
                Arguments.of(Continuation.QUEUE_REFLEXIVE, Route.GRAVEYARD_CARD),
                Arguments.of(Continuation.REMOVE_COUNTER, Route.PLAIN),
                Arguments.of(Continuation.REMOVE_COUNTER, Route.TARGET),
                Arguments.of(Continuation.REMOVE_COUNTER, Route.GRAVEYARD_CARD),
                Arguments.of(Continuation.EXILE_GRAVEYARD_CARDS, Route.PLAIN),
                Arguments.of(Continuation.EXILE_GRAVEYARD_CARDS, Route.GRAVEYARD_CARD),
                Arguments.of(Continuation.DRAW_THEN, Route.TARGET),
                Arguments.of(Continuation.DISCARD_THEN, Route.PLAIN),
                Arguments.of(Continuation.DISCARD_THEN, Route.TARGET),
                Arguments.of(Continuation.DISCARD_THEN, Route.GRAVEYARD_CARD),
                Arguments.of(Continuation.BOUNCE_THEN, Route.TARGET),
                Arguments.of(Continuation.SACRIFICE_THEN, Route.TARGET),
                Arguments.of(Continuation.EXILE_THEN_EXILE_MATCHING, Route.PLAIN),
                Arguments.of(Continuation.CREATE_TOKEN_THEN, Route.PLAIN),
                Arguments.of(Continuation.CREATE_TOKEN_THEN, Route.TARGET),
                Arguments.of(Continuation.CREATE_TOKEN_THEN, Route.GRAVEYARD_CARD),
                Arguments.of(Continuation.CREATE_TOKEN_ABOUT_THAT_TOKEN, Route.PLAIN),
                Arguments.of(Continuation.CREATE_TOKEN_ABOUT_THAT_TOKEN, Route.TARGET),
                Arguments.of(Continuation.EXILE_OWN_GRAVEYARD_CARD, Route.PLAIN),
                Arguments.of(Continuation.EXILE_OWN_GRAVEYARD_CARD, Route.TARGET),
                Arguments.of(Continuation.EXILE_OWN_GRAVEYARD_CARD, Route.GRAVEYARD_CARD),
                Arguments.of(Continuation.QUEUE_REFLEXIVE, Route.TARGET_GROUP),
                Arguments.of(Continuation.REMOVE_COUNTER, Route.TARGET_GROUP),
                Arguments.of(Continuation.MAY_THEN, Route.PLAIN),
                Arguments.of(Continuation.MAY_THEN, Route.TARGET),
                Arguments.of(Continuation.MAY_THEN, Route.GRAVEYARD_CARD),
                Arguments.of(Continuation.PAID_COST_THEN, Route.PLAIN),
                Arguments.of(Continuation.PAID_COST_THEN, Route.TARGET),
                Arguments.of(Continuation.PAID_COST_THEN, Route.GRAVEYARD_CARD),
                Arguments.of(Continuation.WHEN_IT_ENTERS, Route.PLAIN),
                Arguments.of(Continuation.WHEN_IT_ENTERS, Route.TARGET),
                Arguments.of(Continuation.AFTER_CAST, Route.PLAIN),
                Arguments.of(Continuation.AFTER_CAST, Route.TARGET));
    }

    private Permanent target;
    private Permanent fodder;

    @ParameterizedTest(name = "{0} / {1}")
    @MethodSource("cases")
    @DisplayName("A reflexive ability records the trigger event of the ability that made it on every route")
    void reflexiveAbilityRecordsTheTriggerEventOfTheAbilityThatMadeIt(Continuation continuation, Route route) {
        Card fixture = new Card();
        fixture.setName("Reflexive Fixture " + continuation + " " + route);
        fixture.setType(CardType.CREATURE);
        fixture.setManaCost("{1}");
        fixture.setPower(2);
        fixture.setToughness(2);
        CardEffect reflexiveEffect = route.effect();
        if (route == Route.TARGET_GROUP) {
            // "Up to two target creatures": the card's group, walked target by target as the ability goes on the stack.
            fixture.target(TargetFilters.creature(), 0, 2).addTrigger(Triggers.dealsCombatDamageToPlayer(),
                    continuation.wrap.apply(reflexiveEffect));
        } else {
            fixture.addTrigger(Triggers.dealsCombatDamageToPlayer(), continuation.wrap.apply(reflexiveEffect));
        }

        List<Card> graveyard = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            graveyard.add(new GrizzlyBears());
        }
        if (continuation == Continuation.AFTER_CAST) {
            graveyard.add(new Divination());
        }
        harness.setGraveyard(player1, graveyard);
        if (continuation == Continuation.WHEN_IT_ENTERS) {
            harness.setLibrary(player1, new ArrayList<>(List.of(new GrizzlyBears(), new GrizzlyBears(),
                    new GrizzlyBears(), new GrizzlyBears())));
        }
        Card inHand = new GrizzlyBears();
        harness.setHand(player1, List.of(inHand));
        target = addCreatureReady(player2, new GrizzlyBears());
        target.tap();
        fodder = addCreatureReady(player1, new GrizzlyBears());
        Permanent source = addCreatureReady(player1, fixture);
        source.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 1);
        source.setAttacking(true);
        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> resolveCombat());
        // "Cast target sorcery card from your graveyard": the card is chosen as the ability goes on the stack.
        for (int round = 0; round < 2 && gd.interaction.isAwaitingInput(); round++) {
            answerOnce();
        }

        List<StackEntry> made = entriesOf(fixture);
        assertThat(made).as("the combat damage ability on the stack").hasSize(1);
        StackEntry parent = new StackEntry(made.getFirst());
        assertThat(parent.getEventValue()).as("the damage the ability records").isEqualTo(3);
        assertThat(parent.getTriggeringPlayerId()).as("the player the ability records").isEqualTo(player2.getId());

        harness.passBothPriorities();
        for (int round = 0; round < 8 && gd.interaction.isAwaitingInput(); round++) {
            answerOnce();
        }

        List<StackEntry> reflexive = entriesOf(fixture).stream()
                .filter(candidate -> candidate.getEntryType() == StackEntryType.TRIGGERED_ABILITY).toList();
        assertThat(reflexive)
                .as("the reflexive ability on the stack; the game is waiting for %s", gd.interaction.activeInteraction())
                .hasSize(1);
        StackEntry entry = reflexive.getFirst();
        assertThat(entry).as("the reflexive ability is a new stack object").isNotSameAs(made.getFirst());
        if (route != Route.PLAIN) {
            assertThat(entry.getTargetId() != null
                    || entry.getTargetCardIds() != null && !entry.getTargetCardIds().isEmpty()
                    || !entry.getTargetIds().isEmpty())
                    .as("the %s route chose a target", route).isTrue();
        }

        Map<String, String> expected = record(parent);
        Map<String, String> actual = record(entry);
        if (continuation == Continuation.DISCARD_THEN) {
            // "That card" of a "when you do" after a discard is the card discarded, on every route: the reflexive
            // ability carries the discard step of the resolution that made it.
            assertThat(entry.getResolutionResults().outcome(StepKind.DISCARD).objectIds()).as("the card discarded")
                    .containsExactly(inHand.getId());
        }
        if (continuation == Continuation.CREATE_TOKEN_ABOUT_THAT_TOKEN || continuation == Continuation.WHEN_IT_ENTERS) {
            // "That token", or the permanent that entered this way, is the reflexive ability's triggering permanent, with
            // nothing left of the one the maker's event was about; everything else, the source included, is the maker's
            // record.
            Permanent about = gd.playerBattlefields.get(player1.getId()).stream()
                    .filter(permanent -> continuation == Continuation.CREATE_TOKEN_ABOUT_THAT_TOKEN
                            ? permanent.getCard().isToken()
                            : entry.getResolutionResults().outcome(StepKind.RETURN).objectIds()
                                    .contains(permanent.getId()))
                    .findFirst().orElseThrow();
            assertThat(entry.getTriggeringPermanentId()).as("the permanent it is about").isEqualTo(about.getId());
            assertThat(entry.getTriggeringPermanentSnapshot().getId()).isEqualTo(about.getId());
            assertThat(entry.getTriggeringPermanentPowerAtTrigger()).isNull();
            assertThat(entry.getTriggeringPermanentControllerId()).isNull();
            assertThat(entry.getSourcePermanentId()).as("the object whose ability made it")
                    .isEqualTo(parent.getSourcePermanentId());
            expected.keySet().removeIf(field -> field.startsWith("triggeringPermanent"));
        }
        List<String> differences = new ArrayList<>();
        expected.forEach((field, value) -> {
            if (!value.equals(actual.get(field))) {
                differences.add(field + ": " + value + " -> " + actual.get(field));
            }
        });
        if (!differences.isEmpty()) {
            fail(continuation + " / " + route + ": the reflexive ability records the trigger event differently from the"
                    + " ability that made it (field: ability -> reflexive ability):\n  "
                    + String.join("\n  ", differences));
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("exertRoutes")
    @DisplayName("The \"when you do\" of exerting a creature as it attacks records the exerted creature on every route")
    void exertReflexiveAbilityRecordsTheAttack(Route route) {
        Card fixture = new Card();
        fixture.setName("Exert Fixture " + route);
        fixture.setType(CardType.CREATURE);
        fixture.setManaCost("{1}");
        fixture.setPower(2);
        fixture.setToughness(2);
        fixture.addStaticEffect(new ExertAsItAttacksEffect());
        fixture.addTrigger(Triggers.exertedAsItAttacks(), route.effect());
        harness.setGraveyard(player1, new ArrayList<>(List.of(new GrizzlyBears())));
        fodder = addCreatureReady(player1, new GrizzlyBears());
        addCreatureReady(player1, fixture);
        target = addCreatureReady(player2, new GrizzlyBears());
        declareAttackers(player1, List.of(1));
        for (int round = 0; round < 8 && gd.interaction.isAwaitingInput(); round++) {
            answerOnce();
        }

        List<StackEntry> reflexive = entriesOf(fixture);
        assertThat(reflexive)
                .as("the reflexive ability on the stack; the game is waiting for %s", gd.interaction.activeInteraction())
                .hasSize(1);
        StackEntry entry = reflexive.getFirst();
        assertThat(entry.getSourcePermanentSnapshot()).as("the exerted creature as it attacked").isNotNull();
        assertThat(entry.getSourcePermanentSnapshot().getCard().getName()).isEqualTo(fixture.getName());
        if (route != Route.PLAIN) {
            assertThat(entry.getTargetId() != null
                    || entry.getTargetCardIds() != null && !entry.getTargetCardIds().isEmpty())
                    .as("the %s route chose a target", route).isTrue();
        }
    }

    static Stream<Route> exertRoutes() {
        return Stream.of(Route.PLAIN, Route.TARGET, Route.GRAVEYARD_CARD);
    }

    @Test
    @DisplayName("A \"when you do\" whose two target groups, one optional, are the card's records the trigger event")
    void reflexiveAbilityWithTwoTargetGroupsRecordsTheTriggerEvent() {
        Card fixture = new Card();
        fixture.setName("Reflexive Earthbend Fixture");
        fixture.setType(CardType.CREATURE);
        fixture.setManaCost("{1}");
        fixture.setPower(2);
        fixture.setToughness(2);
        EarthbendTargetLandEffect earthbend = new EarthbendTargetLandEffect(1);
        FightTargetsEffect fight = new FightTargetsEffect(1, 2);
        fixture.addTrigger(Triggers.dealsCombatDamageToPlayer(), earthbend, new QueueReflexiveAbilityEffect(fight));
        fixture.target(TargetFilters.landYouControl()).bindEffect(earthbend);
        fixture.target(TargetFilters.creatureYouControl(), 0, 1).bindEffect(fight);
        fixture.target(TargetFilters.creatureAnOpponentControls()).bindEffect(fight);
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        target = addCreatureReady(player2, new GrizzlyBears());
        target.tap();
        fodder = addCreatureReady(player1, new GrizzlyBears());
        Permanent source = addCreatureReady(player1, fixture);
        source.setAttacking(true);
        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> resolveCombat());
        if (gd.interaction.isAwaitingInput()) {
            harness.handlePermanentChosen(player1, land.getId());
        }
        StackEntry parent = new StackEntry(entriesOf(fixture).getFirst());

        harness.passBothPriorities();
        for (int round = 0; round < 8 && gd.interaction.isAwaitingInput(); round++) {
            answerOnce();
        }

        List<StackEntry> reflexive = entriesOf(fixture);
        assertThat(reflexive)
                .as("the fight on the stack; the game is waiting for %s", gd.interaction.activeInteraction())
                .hasSize(1);
        assertThat(reflexive.getFirst().getTargetIds()).as("the fighting creatures").contains(target.getId());
        Map<String, String> expected = record(parent);
        Map<String, String> actual = record(reflexive.getFirst());
        assertThat(actual).as("the fight records the earthbend ability's event").isEqualTo(expected);
    }

    @Test
    @DisplayName("Each token a doubler adds to a one-token action triggers its \"when you do\" once, on the same record")
    void doubledTokenTriggersTheReflexiveAbilityForEachToken() {
        Card fixture = new Card();
        fixture.setName("Reflexive Token Fixture");
        fixture.setType(CardType.CREATURE);
        fixture.setManaCost("{1}");
        fixture.setPower(2);
        fixture.setToughness(2);
        fixture.addTrigger(Triggers.dealsCombatDamageToPlayer(), new CreateTokenThenEffect(
                CreateTokenEffect.ofTreasureToken(1), new GainLifeEffect(1)));
        harness.addToBattlefield(player1, new AnointedProcession());
        Permanent source = addCreatureReady(player1, fixture);
        source.setAttacking(true);
        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> resolveCombat());
        StackEntry parent = new StackEntry(entriesOf(fixture).getFirst());

        harness.passBothPriorities();

        // Ajani, Nacatl Avenger's ruling: two Treasures, two reflexive abilities (CR 603.12).
        List<StackEntry> reflexive = entriesOf(fixture);
        assertThat(reflexive).as("one reflexive ability for each Treasure").hasSize(2);
        assertThat(reflexive).allSatisfy(entry -> assertThat(record(entry)).isEqualTo(record(parent)));
    }

    @Test
    @DisplayName("A reflexive ability with a target reads \"that spell's mana value\" from the spell its maker triggered for")
    void targetedReflexiveAbilityReadsTheTriggeringSpell() {
        Card fixture = new Card();
        fixture.setName("Reflexive Spell Watcher");
        fixture.setType(CardType.ENCHANTMENT);
        fixture.setManaCost("{1}");
        fixture.addTrigger(Triggers.youCastSpell(), new QueueReflexiveAbilityEffect(
                DealDamageEffect.toAnyTarget(new TargetSpellManaValue())));
        harness.addToBattlefield(player1, fixture);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        int lifeBefore = gd.getLife(player2.getId());

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        assertThat(gd.interaction.isAwaitingInput()).as("the reflexive ability asks for its target").isTrue();
        harness.handlePermanentChosen(player1, player2.getId());
        List<StackEntry> reflexive = entriesOf(fixture);
        assertThat(reflexive).as("the reflexive ability on the stack").hasSize(1);
        assertThat(reflexive.getFirst().getTargetId()).isEqualTo(player2.getId());
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).as("damage equal to the spell's mana value").isEqualTo(lifeBefore - 2);
    }

    @Test
    @DisplayName("One reflexive ability for each permanent tapped this way, each about its permanent and the player it"
            + " was chosen for")
    void oneReflexiveAbilityForEachTappedPermanent() {
        Card fixture = new Card();
        fixture.setName("Reflexive Tap Fixture");
        fixture.setType(CardType.ENCHANTMENT);
        fixture.setManaCost("{1}");
        fixture.addTrigger(Triggers.youCastSpell(), SequenceEffect.of(
                ChoosePermanentsEffect.upToOneOfThemForEach(Subjects.eachPlayer(),
                        Subjects.controlledBy(Subjects.you(), new PermanentIsCreaturePredicate()), "a creature"),
                new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)),
                QueueReflexiveAbilityEffect.eachAbout(new GainLifeEffect(1), Subjects.thisWay(StepKind.TAP))));
        harness.addToBattlefield(player1, fixture);
        Permanent forYou = addCreatureReady(player1, new GrizzlyBears());
        Permanent forThem = addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of(forYou.getId()));
        assertThat(forYou.isTapped()).as("every choice is made before anything is tapped").isFalse();
        harness.handleMultiplePermanentsChosen(player1, List.of(forThem.getId()));

        assertThat(forYou.isTapped()).isTrue();
        assertThat(forThem.isTapped()).isTrue();
        List<StackEntry> reflexive = entriesOf(fixture);
        assertThat(reflexive).as("one ability for each creature tapped").hasSize(2);
        assertThat(reflexive).extracting(StackEntry::getTriggeringPermanentId)
                .containsExactlyInAnyOrder(forYou.getId(), forThem.getId());
        assertThat(reflexive).allSatisfy(entry -> assertThat(entry.getTriggeringPlayerId())
                .isEqualTo(entry.getTriggeringPermanentId().equals(forYou.getId())
                        ? player1.getId() : player2.getId()));
    }

    @Test
    @DisplayName("With nothing tapped this way, no reflexive ability is made")
    void noReflexiveAbilityWithNothingTapped() {
        Card fixture = new Card();
        fixture.setName("Reflexive Tap Fixture");
        fixture.setType(CardType.ENCHANTMENT);
        fixture.setManaCost("{1}");
        fixture.addTrigger(Triggers.youCastSpell(), SequenceEffect.of(
                ChoosePermanentsEffect.upToOneOfThemForEach(Subjects.eachPlayer(),
                        Subjects.controlledBy(Subjects.you(), new PermanentIsCreaturePredicate()), "a creature"),
                new TapPermanentsEffect(Subjects.thisWay(StepKind.CHOOSE)),
                QueueReflexiveAbilityEffect.eachAbout(new GainLifeEffect(1), Subjects.thisWay(StepKind.TAP))));
        harness.addToBattlefield(player1, fixture);
        addCreatureReady(player1, new GrizzlyBears());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castFromHand(player1, new GrizzlyBears(), "{1}{G}");
        harness.passBothPriorities();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handleMultiplePermanentsChosen(player1, List.of());

        assertThat(entriesOf(fixture)).isEmpty();
    }

    @Test
    @DisplayName("A reflexive ability's target restricted by \"that much\" is chosen and judged against the event's value, not an X")
    void reflexiveTargetRestrictedByTheEventValue() {
        Card fixture = new Card();
        fixture.setName("Reflexive Event Value Fixture");
        fixture.setType(CardType.CREATURE);
        fixture.setManaCost("{1}");
        fixture.setPower(2);
        fixture.setToughness(2);
        fixture.addTrigger(Triggers.dealsCombatDamageToPlayer(), new QueueReflexiveAbilityEffect(
                new DestroyTargetPermanentEffect(new PermanentManaValueAtMostEventValuePredicate())));
        Permanent cheap = addCreatureReady(player2, new GrizzlyBears());
        Permanent costly = addCreatureReady(player2, new AirElemental());
        cheap.tap();
        costly.tap();
        Permanent source = addCreatureReady(player1, fixture);
        source.setAttacking(true);
        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> resolveCombat());
        assertThat(entriesOf(fixture)).as("the combat damage ability on the stack").hasSize(1);
        assertThat(entriesOf(fixture).getFirst().getEventValue()).as("the damage dealt").isEqualTo(2);

        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).as("the reflexive ability asks for its target").isTrue();
        var choice = gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(choice).as("a permanent choice").isNotNull();
        assertThat(choice.validPermanentIds()).as("mana value 2 or less: the damage dealt")
                .contains(cheap.getId()).doesNotContain(costly.getId());
        harness.handlePermanentChosen(player1, cheap.getId());
        List<StackEntry> reflexive = entriesOf(fixture);
        assertThat(reflexive).as("the reflexive ability on the stack").hasSize(1);
        assertThat(reflexive.getFirst().getXValue()).as("the ability has no X").isZero();
        assertThat(reflexive.getFirst().getEventValue()).as("that much").isEqualTo(2);
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player2.getId())).as("the target within the value is destroyed")
                .doesNotContain(cheap).contains(costly);
    }

    @Test
    @DisplayName("\"That card's mana value\" of a \"when you do\" after a discard is the discarded card's, whatever is discarded before it resolves")
    void discardFollowUpReadsTheCardDiscardedForIt() {
        Card fixture = new Card();
        fixture.setName("Reflexive Discard Fixture");
        fixture.setType(CardType.CREATURE);
        fixture.setManaCost("{1}");
        fixture.setPower(2);
        fixture.setToughness(2);
        fixture.addTrigger(Triggers.dealsCombatDamageToPlayer(), SequenceEffect.of(
                new DiscardEffect(1, Subjects.you()),
                new ConditionalEffect(HappenedThisWay.discarded(), QueueReflexiveAbilityEffect.withEventValue(
                        DealDamageEffect.toAnyTarget(new EventValue()), AmountThisWay.discardedManaValue()))));
        harness.setHand(player1, List.of(new GrizzlyBears()));
        Permanent source = addCreatureReady(player1, fixture);
        source.setAttacking(true);
        harness.withAutoStop(TurnStep.COMBAT_DAMAGE, () -> resolveCombat());
        harness.passBothPriorities();
        for (int round = 0; round < 4 && gd.interaction.isAwaitingInput(); round++) {
            try {
                harness.handleCardChosen(player1, 0);
            } catch (RuntimeException | AssertionError notACardChoice) {
                harness.handlePermanentChosen(player1, player2.getId());
            }
        }
        List<StackEntry> reflexive = entriesOf(fixture);
        assertThat(reflexive).as("the reflexive ability on the stack; the game is waiting for %s",
                gd.interaction.activeInteraction()).hasSize(1);
        assertThat(reflexive.getFirst().getTargetId()).isEqualTo(player2.getId());
        int lifeBefore = gd.getLife(player2.getId());

        // Another card is discarded before the ability resolves.
        gd.lastDiscardedCardManaValue = 7;
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).as("damage equal to the mana value of the card discarded for it")
                .isEqualTo(lifeBefore - 2);
    }

    enum EntrySuppressor {
        NONE(null, true),
        TORPOR_ORB_ANYONES(TorporOrb::new, false),
        ELESH_NORN_OPPONENTS(EleshNornMotherOfMachines::new, false);

        private final Supplier<Card> card;
        private final boolean triggers;

        EntrySuppressor(Supplier<Card> card, boolean triggers) {
            this.card = card;
            this.triggers = triggers;
        }
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(EntrySuppressor.class)
    @DisplayName("A permanent's \"when that permanent enters\" about a creature it returned is made only when that entry"
            + " causes its abilities to trigger")
    void entersTriggerAboutReturnedPermanentIsMadeOnlyWhenTheEntryCausesTriggers(EntrySuppressor suppressor) {
        Card fixture = new Card();
        fixture.setName("Returned Entry Fixture");
        fixture.setType(CardType.ENCHANTMENT);
        fixture.setManaCost("{1}");
        fixture.addTrigger(Triggers.youCastSpell(), SequenceEffect.of(
                ReturnCardFromGraveyardEffect.builder()
                        .destination(GraveyardChoiceDestination.BATTLEFIELD)
                        .filter(new CardTypePredicate(CardType.CREATURE))
                        .returnAll(true)
                        .build(),
                QueueReflexiveAbilityEffect.whenEnters(new GainLifeEffect(1), Subjects.returnedThisResolution(),
                        null)));
        harness.addToBattlefield(player1, fixture);
        if (suppressor.card != null) {
            // Torpor Orb stops every player's abilities; Elesh Norn only those of her controller's opponents.
            harness.addToBattlefield(suppressor == EntrySuppressor.ELESH_NORN_OPPONENTS ? player2 : player1,
                    suppressor.card.get());
        }
        harness.setGraveyard(player1, List.of(new AirElemental()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        int lifeBefore = gd.getLife(player1.getId());

        harness.castFromHand(player1, new Divination(), "{2}{U}");
        for (int round = 0; round < 8 && !gd.stack.isEmpty(); round++) {
            if (gd.interaction.isAwaitingInput()) {
                answerOnce();
            } else {
                harness.passBothPriorities();
            }
        }

        harness.assertOnBattlefield(player1, "Air Elemental");
        assertThat(gd.getLife(player1.getId())).as("the enters trigger about the returned creature gains 1 life")
                .isEqualTo(lifeBefore + (suppressor.triggers ? 1 : 0));
    }

    private void answerOnce() {
        List<Runnable> answers = new ArrayList<>();
        // A creature of its controller's is what a "return", "sacrifice" or "exile a creature you control" asks for;
        // once it is gone the opponent's creature is the target.
        answers.add(() -> harness.handlePermanentChosen(player1, fodder.getId()));
        answers.add(() -> harness.handleMultiplePermanentsChosen(player1, List.of(fodder.getId())));
        answers.add(() -> harness.handlePermanentChosen(player1, target.getId()));
        answers.add(() -> harness.handleCardChosen(player1, 0));
        answers.add(() -> harness.handleMultiplePermanentsChosen(player1, List.of(target.getId())));
        List<UUID> graveyardCreature = gd.playerGraveyards.get(player1.getId()).stream()
                .filter(card -> card.hasType(CardType.CREATURE))
                .map(Card::getId)
                .limit(1)
                .toList();
        answers.add(() -> harness.handleMultipleCardsChosen(player1, graveyardCreature));
        answers.add(() -> harness.handleGraveyardCardChosen(player1, 0));
        answers.add(() -> harness.handleMayAbilityChosen(player1, true));
        // A library card or graveyard card the active choice offers: the first it allows.
        var libraryChoice = gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        if (libraryChoice != null && !libraryChoice.validCardIds().isEmpty()) {
            answers.addFirst(() -> harness.handleMultipleCardsChosen(player1,
                    List.of(libraryChoice.validCardIds().getFirst())));
        }
        var multiGraveyardChoice = gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
        if (multiGraveyardChoice != null && !multiGraveyardChoice.cards().isEmpty()) {
            answers.addFirst(() -> harness.handleMultipleCardsChosen(player1,
                    List.of(multiGraveyardChoice.cards().getFirst().getId())));
        }
        var graveyardChoice = gd.interaction.activeInteraction(PendingInteraction.GraveyardChoice.class);
        if (graveyardChoice != null && !graveyardChoice.validIndices().isEmpty()) {
            answers.addFirst(() -> harness.handleGraveyardCardChosen(player1,
                    graveyardChoice.validIndices().getFirst()));
        }
        for (Runnable answer : answers) {
            try {
                answer.run();
                return;
            } catch (RuntimeException | AssertionError refused) {
                // The next kind of answer is tried.
            }
        }
        fail("no answer was accepted for " + gd.interaction.activeInteraction());
    }

    private List<StackEntry> entriesOf(Card fixture) {
        return gd.stack.stream()
                .filter(entry -> entry.getCard() != null && fixture.getName().equals(entry.getCard().getName()))
                .toList();
    }

    private Map<String, String> record(StackEntry entry) {
        Map<String, String> record = new LinkedHashMap<>();
        for (Field field : RECORD_FIELDS) {
            try {
                record.put(field.getName(), normalize(field.get(entry)));
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        return record;
    }

    private String normalize(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Permanent permanent) {
            return "P(" + permanent.getCard().getName() + ")";
        }
        if (value instanceof StackEntry) {
            return "S";
        }
        if (value instanceof Card card) {
            return "C(" + card.getName() + ")";
        }
        if (value instanceof Collection<?> collection) {
            return collection.stream().map(this::normalize).sorted().toList().toString();
        }
        if (value instanceof Map<?, ?> map) {
            return "M" + map.size();
        }
        return value.toString();
    }
}
