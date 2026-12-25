package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.rules.AttackEvent;
import com.github.laxika.magicalvibes.model.rules.LifeEvent;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeEvent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.creatureDied;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.enteredEarlierThisTurn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/** What happened this turn, as {@link ConditionEvaluationService} judges the {@link Conditions} about it. */
@ExtendWith(MockitoExtension.class)
class ConditionEvaluationServiceTurnFactTest {

    @Mock
    private GameQueryService gameQueryService;

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    private ConditionEvaluationService service;
    private UUID you;
    private UUID opponent;
    private UUID otherOpponent;
    private GameData gd;

    @BeforeEach
    void setUp() {
        service = new ConditionEvaluationService(gameQueryService, predicateEvaluationService);
        you = UUID.randomUUID();
        opponent = UUID.randomUUID();
        otherOpponent = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", you, "Player1");
        for (UUID player : List.of(you, opponent, otherOpponent)) {
            gd.orderedPlayerIds.add(player);
            gd.playerIds.add(player);
        }
        lenient().when(predicateEvaluationService.matchesCardPredicate(any(), any(), any(), any())).thenReturn(true);
        lenient().when(predicateEvaluationService.matchesCast(any(), any(), any(), any())).thenReturn(true);
    }

    private boolean met(Condition condition) {
        return met(condition, ConditionContext.forCasting(you));
    }

    private boolean met(Condition condition, ConditionContext context) {
        return service.isMet(gd, condition, context);
    }

    private static Card card(CardType type) {
        Card card = new Card();
        card.setName("Test " + type);
        card.setType(type);
        return card;
    }

    private StackEntry spell(Card card) {
        return new StackEntry(StackEntryType.INSTANT_SPELL, card, you, "test spell", List.of());
    }

    @Test
    @DisplayName("Spells cast this turn are compared with the number the card names")
    void spellsCastThreshold() {
        castEarlierThisTurn(gd, you, card(CardType.INSTANT));
        castEarlierThisTurn(gd, you, card(CardType.INSTANT));
        castEarlierThisTurn(gd, opponent, card(CardType.INSTANT));

        assertThat(met(Conditions.spellsCastThisTurnAtLeast(2))).isTrue();
        assertThat(met(Conditions.spellsCastThisTurnAtLeast(3))).isFalse();
        assertThat(met(Conditions.anOpponent(Conditions.spellsCastThisTurnAtLeast(2)))).isFalse();
    }

    @Test
    @DisplayName("A spell cast from exile isn't cast from your hand")
    void castFromHand() {
        castEarlierThisTurn(gd, you, card(CardType.INSTANT), Zone.EXILE);
        assertThat(met(Conditions.castSpellThisTurn())).isTrue();
        assertThat(met(Conditions.castSpellFromHandThisTurn())).isFalse();

        castEarlierThisTurn(gd, you, card(CardType.INSTANT), Zone.HAND);
        assertThat(met(Conditions.castSpellFromHandThisTurn())).isTrue();
    }

    @Test
    @DisplayName("A resolving spell isn't another spell, its card's earlier cast this turn is")
    void anotherSpellThanTheResolvingOne() {
        Card card = card(CardType.INSTANT);
        castEarlierThisTurn(gd, you, card);
        ConditionContext resolving = ConditionContext.forStackEntry(spell(card));
        assertThat(met(Conditions.castAnotherSpellThisTurn(), resolving)).isFalse();

        castEarlierThisTurn(gd, you, card);
        assertThat(met(Conditions.castAnotherSpellThisTurn(), resolving)).isTrue();
    }

    @Test
    @DisplayName("To a copy, which wasn't cast, the spell it copies is another spell")
    void anotherSpellThanACopy() {
        Card card = card(CardType.INSTANT);
        castEarlierThisTurn(gd, you, card);
        StackEntry copy = spell(card);
        copy.setCopy(true);

        assertThat(met(Conditions.castAnotherSpellThisTurn(), ConditionContext.forStackEntry(copy))).isTrue();
    }

    @Test
    @DisplayName("A permanent's own spell isn't another spell, unless the permanent entered without being cast")
    void anotherSpellThanThePermanentWas() {
        Permanent permanent = new Permanent(card(CardType.CREATURE));
        castEarlierThisTurn(gd, you, permanent.getCard());
        ConditionContext context = ConditionContext.forStaticEffect(permanent, you);

        permanent.setCast(true);
        assertThat(met(Conditions.castAnotherSpellThisTurn(), context)).isFalse();

        permanent.setCast(false);
        assertThat(met(Conditions.castAnotherSpellThisTurn(), context)).isTrue();
    }

    @Test
    @DisplayName("For a card about to be cast, its earlier cast this turn is another spell")
    void anotherSpellThanTheOneAboutToBeCast() {
        Card card = card(CardType.CREATURE);
        assertThat(met(Conditions.castAnotherSpellThisTurn(), ConditionContext.forCard(card, you))).isFalse();

        castEarlierThisTurn(gd, you, card);

        assertThat(met(Conditions.castAnotherSpellThisTurn(), ConditionContext.forCard(card, you))).isTrue();
    }

    @Test
    @DisplayName("Only the source's latest entry this turn isn't another permanent's")
    void anotherPermanentEntered() {
        Permanent source = new Permanent(card(CardType.CREATURE));
        ConditionContext context = ConditionContext.forStaticEffect(source, you);
        Condition anotherCreature = Conditions.anotherPermanentEnteredThisTurn(new CardTypePredicate(CardType.CREATURE));

        enteredEarlierThisTurn(gd, you, source);
        assertThat(met(anotherCreature, context)).isFalse();

        enteredEarlierThisTurn(gd, you, source);
        assertThat(met(anotherCreature, context)).isTrue();
    }

    @Test
    @DisplayName("Two opponents losing 1 life each aren't an opponent who lost 2")
    void eachOpponentIsJudgedAlone() {
        gd.recordEarlierThisTurn(new LifeEvent.Lost(opponent, 1));
        gd.recordEarlierThisTurn(new LifeEvent.Lost(otherOpponent, 1));
        assertThat(met(Conditions.anOpponent(Conditions.lostLifeThisTurn()))).isTrue();
        assertThat(met(Conditions.anOpponent(Conditions.lifeLostThisTurnAtLeast(2)))).isFalse();
        assertThat(met(Conditions.didntLoseLifeThisTurn())).isTrue();

        gd.recordEarlierThisTurn(new LifeEvent.Lost(otherOpponent, 1));
        assertThat(met(Conditions.anOpponent(Conditions.lifeLostThisTurnAtLeast(2)))).isTrue();
    }

    @Test
    @DisplayName("\"That player\" of a trigger without a target is the controller of the permanent it is about")
    void thatPlayerControlsTheTriggeringPermanent() {
        Permanent land = new Permanent(card(CardType.LAND));
        lenient().when(gameQueryService.findPermanentController(gd, land.getId())).thenReturn(opponent);
        enteredEarlierThisTurn(gd, opponent, land);
        ConditionContext context = ConditionContext.forCasting(you).withTriggeringPermanentId(land.getId());

        assertThat(met(Conditions.targetPlayer(Conditions.permanentsEnteredThisTurnAtLeast(1, null)), context)).isTrue();
        assertThat(met(Conditions.targetPlayer(Conditions.permanentsEnteredThisTurnAtLeast(2, null)), context)).isFalse();
    }

    @Test
    @DisplayName("A creature attacking in two combats is one creature you attacked with")
    void creaturesAttackedWith() {
        Permanent attacker = new Permanent(card(CardType.CREATURE));
        AttackEvent attack = new AttackEvent(you, List.of(attacker.getId()), Map.of(attacker.getId(), opponent),
                List.of(attacker), Map.of(), Map.of());
        assertThat(met(Conditions.noCreaturesAttackedThisTurn())).isTrue();
        gd.recordEarlierThisTurn(attack);
        gd.recordEarlierThisTurn(attack);

        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        assertThat(met(Conditions.noCreaturesAttackedThisTurn())).isFalse();
        assertThat(met(Conditions.attackedWithCreaturesThisTurnAtLeast(1, creature))).isTrue();
        assertThat(met(Conditions.attackedWithCreaturesThisTurnAtLeast(2, creature))).isFalse();
        assertThat(met(Conditions.attackedWithCreaturesThisTurnAtLeast(2))).isFalse();
    }

    @Test
    @DisplayName("A creature that died is a permanent card and a creature card put into its owner's graveyard")
    void cardsPutIntoGraveyard() {
        creatureDied(gd, you);

        assertThat(met(Conditions.descendedThisTurn())).isTrue();
        assertThat(met(Conditions.creatureCardPutIntoGraveyardThisTurn())).isTrue();
        assertThat(met(Conditions.creatureDiedUnderYourControlThisTurn())).isTrue();
        assertThat(met(Conditions.creaturesDiedThisTurnAtLeast(2))).isFalse();
        assertThat(met(Conditions.anOpponent(Conditions.descendedThisTurn()))).isFalse();
        assertThat(met(Conditions.cardsLeftGraveyardThisTurnAtLeast(1))).isFalse();
    }

    @Test
    @DisplayName("Cards that left your graveyard this turn are counted, tokens aren't")
    void cardsLeftGraveyard() {
        Card token = card(CardType.CREATURE);
        token.setToken(true);
        leftGraveyard(token);
        assertThat(met(Conditions.cardsLeftGraveyardThisTurnAtLeast(1))).isFalse();

        leftGraveyard(card(CardType.CREATURE));
        assertThat(met(Conditions.cardsLeftGraveyardThisTurnAtLeast(1))).isTrue();
        assertThat(met(Conditions.cardsLeftGraveyardThisTurnAtLeast(2))).isFalse();
    }

    private void leftGraveyard(Card card) {
        gd.recordEarlierThisTurn(new ZoneChangeEvent(card, you, Zone.GRAVEYARD, Zone.EXILE, ZoneChangeCause.OTHER,
                null, null));
    }
}
