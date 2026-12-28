package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.GraveyardTargetOperationState.TargetQuestion;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.SpellGraveyardTargets;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.GiftPromised;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards;
import com.github.laxika.magicalvibes.model.effect.CardSubject.TargetGraveyardCards.Together;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.testutil.PrintedCharacteristics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@ExtendWith(MockitoExtension.class)
class GraveyardTargetGroupsTest {

    private static final GraveyardSearchScope OWN = GraveyardSearchScope.CONTROLLERS_GRAVEYARD;
    private static final GraveyardSearchScope ALL = GraveyardSearchScope.ALL_GRAVEYARDS;
    private static final CardTypePredicate CREATURE = new CardTypePredicate(CardType.CREATURE);
    private static final CardTypePredicate ARTIFACT = new CardTypePredicate(CardType.ARTIFACT);

    @Mock private GameQueryService gameQueryService;

    private GraveyardTargetGroups groups;
    private GameData gd;
    private UUID caster;
    private UUID opponent;
    private Card spell;

    @BeforeEach
    void setUp() {
        PredicateEvaluationService predicates = new PredicateEvaluationService(gameQueryService);
        groups = new GraveyardTargetGroups(gameQueryService, predicates,
                new AmountEvaluationService(predicates, gameQueryService));
        caster = UUID.randomUUID();
        opponent = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", caster, "Caster");
        gd.orderedPlayerIds.addAll(List.of(caster, opponent));
        gd.playerIds.addAll(List.of(caster, opponent));
        gd.playerIdToName.put(opponent, "Opponent");
        gd.playerGraveyards.put(caster, new ArrayList<>());
        gd.playerGraveyards.put(opponent, new ArrayList<>());
        spell = card("Spell", CardType.SORCERY);
        lenient().when(gameQueryService.targetableGraveyardCards(any(), any(), any()))
                .thenAnswer(call -> List.copyOf(gd.playerGraveyards.get(call.<UUID>getArgument(1))));
        lenient().when(gameQueryService.findGraveyardOwnerById(any(), any()))
                .thenAnswer(call -> gd.orderedPlayerIds.stream().filter(player -> gd.playerGraveyards.get(player).stream()
                        .anyMatch(card -> card.getId().equals(call.getArgument(1)))).findFirst().orElse(null));
        PrintedCharacteristics.stubCardTypes(gameQueryService);
    }

    @Test
    @DisplayName("A spell without a target group in graveyards is judged without looking at the game")
    void noGroupsAskNothingOfTheGame() {
        SpellGraveyardTargets targets = SpellGraveyardTargets.of(spell, caster, List.of(new DrawCardEffect()), 0, null);

        clearInvocations(gameQueryService);
        assertThat(groups.refusal(gd, targets)).isEmpty();
        assertThat(groups.asks(gd, targets)).isFalse();
        assertThat(groups.greatestX(gd, targets)).isEmpty();
        verifyNoMoreInteractions(gameQueryService);
    }

    @Test
    @DisplayName("Exactly N can be chosen only while N cards it could target are in the graveyards it searches")
    void exactlyNNeedsThatManyCards() {
        TargetGraveyardCards two = TargetGraveyardCards.upTo(CREATURE, OWN, new Fixed(2)).exactly();
        put(caster, card("Own", CardType.CREATURE), card("Artifact", CardType.ARTIFACT));
        put(opponent, card("Foreign", CardType.CREATURE));

        assertThat(groups.refusal(gd, spell(two)).map(GameText::renderPublic))
                .contains("Not enough matching cards in graveyard (need 2, have 1)");

        put(caster, card("Own", CardType.CREATURE));

        assertThat(groups.refusal(gd, spell(two))).isEmpty();
        assertThat(groups.asks(gd, spell(two))).isTrue();
    }

    @Test
    @DisplayName("Exactly N from a single graveyard needs N in one graveyard, all of them chosen from it")
    void exactlyNFromASingleGraveyard() {
        TargetGraveyardCards two = TargetGraveyardCards.upTo(null, ALL, new Fixed(2)).fromASingleGraveyard().exactly();
        Card own = card("Own", CardType.CREATURE);
        Card first = card("First", CardType.CREATURE);
        put(caster, own);
        put(opponent, first);

        assertThat(groups.refusal(gd, spell(two))).isPresent();

        Card second = card("Second", CardType.CREATURE);
        put(opponent, second);

        assertThat(groups.refusal(gd, spell(two))).isEmpty();
        assertThat(answer(two, own, first)).contains("All targets must be in a single graveyard");
        assertThat(answer(two, first, second)).isEmpty();
    }

    @Test
    @DisplayName("Up to N cards need none, and none is asked for when no card fits")
    void upToNNeedsNoCard() {
        TargetGraveyardCards upToTwo = TargetGraveyardCards.upTo(CREATURE, OWN, new Fixed(2));
        put(caster, card("Artifact", CardType.ARTIFACT));

        assertThat(groups.refusal(gd, spell(upToTwo))).isEmpty();
        assertThat(groups.asks(gd, spell(upToTwo))).isFalse();
    }

    @Test
    @DisplayName("The spell itself, still in the graveyard it is cast from, is none of the cards it may take")
    void aSpellIsNoTargetOfItself() {
        Card other = card("Other", CardType.SORCERY);
        put(caster, spell, other);

        assertThat(question(TargetGraveyardCards.upTo(null, OWN, new Fixed(2))).cards()).containsExactly(other);
    }

    @Test
    @DisplayName("X target cards limit X to the cards there are, twice X to half of them")
    void greatestX() {
        put(caster, card("A", CardType.CREATURE), card("B", CardType.CREATURE), card("C", CardType.CREATURE));

        assertThat(groups.greatestX(gd, spell(TargetGraveyardCards.upTo(CREATURE, OWN, new XValue()).exactly())))
                .hasValue(3);
        assertThat(groups.greatestX(gd, spell(TargetGraveyardCards.upTo(CREATURE, OWN, new Scaled(new XValue(), 2))
                .exactly()))).hasValue(1);
        assertThat(groups.greatestX(gd, spell(TargetGraveyardCards.upTo(CREATURE, OWN, new XValue())))).isEmpty();
    }

    @Test
    @DisplayName("X target cards from a target player's graveyard limit X to what that player has, or to the most anyone has")
    void greatestXOfTargetPlayer() {
        put(opponent, card("A", CardType.CREATURE), card("B", CardType.CREATURE));
        List<CardEffect> effects = List.of(new PutCardsIntoHandEffect(
                TargetGraveyardCards.xFromTargetPlayersGraveyard(CREATURE)));

        assertThat(groups.greatestX(gd, SpellGraveyardTargets.of(spell, caster, effects, 0, caster))).hasValue(0);
        assertThat(groups.greatestX(gd, SpellGraveyardTargets.of(spell, caster, effects, 0, opponent))).hasValue(2);
        assertThat(groups.greatestX(gd, SpellGraveyardTargets.of(spell, caster, effects, 0, null))).hasValue(2);
    }

    @Test
    @DisplayName("X target cards with different mana values limit X to the mana values there are")
    void greatestXOfDifferentManaValues() {
        spell.setMultiTargetConstraint(MultiTargetConstraint.DIFFERENT_MANA_VALUES);
        Card one = card("A", CardType.CREATURE);
        Card alsoOne = card("B", CardType.CREATURE);
        one.setManaCost("{1}");
        alsoOne.setManaCost("{G}");
        put(caster, one, alsoOne);
        TargetGraveyardCards x = TargetGraveyardCards.upTo(null, OWN, new XValue()).exactly();

        assertThat(groups.greatestX(gd, spell(x))).hasValue(1);
        assertThat(answer(TargetGraveyardCards.upTo(null, OWN, new Fixed(2)), one, alsoOne))
                .contains("The selected cards must have different mana values");
    }

    @Test
    @DisplayName("Cards that must share a creature type need such a pair, and only cards of a pair may be chosen")
    void sharedCreatureType() {
        Card first = card("First", CardType.CREATURE);
        Card second = card("Second", CardType.CREATURE);
        Card loner = card("Loner", CardType.CREATURE);
        put(caster, first, second, loner);
        TargetGraveyardCards pair = TargetGraveyardCards.upTo(CREATURE, OWN, new Fixed(2)).exactly()
                .choosing(new Together.SharingACreatureType());

        assertThat(groups.refusal(gd, spell(pair))).isPresent();

        lenient().when(gameQueryService.shareCreatureType(gd, first, second)).thenReturn(true);
        lenient().when(gameQueryService.shareCreatureType(gd, second, first)).thenReturn(true);

        assertThat(groups.refusal(gd, spell(pair))).isEmpty();
        assertThat(question(pair).cards()).containsExactly(first, second);
    }

    @Test
    @DisplayName("Up to one card for each of several filters gives every card a filter of its own")
    void oneForEachFilter() {
        Card both = card("Both", CardType.CREATURE);
        both.setAdditionalTypes(Set.of(CardType.ARTIFACT));
        Card creature = card("Creature", CardType.CREATURE);
        Card otherCreature = card("Other creature", CardType.CREATURE);
        put(caster, both, creature, otherCreature);
        TargetGraveyardCards each = TargetGraveyardCards.upTo(null, OWN, new Fixed(2))
                .choosing(new Together.OneForEach(List.of(CREATURE, ARTIFACT)));

        assertThat(answer(each, both, creature)).isEmpty();
        assertThat(answer(each, creature, otherCreature))
                .contains("Cannot choose more than one creature card");
    }

    @Test
    @DisplayName("One card may be the target for each card type a spell needs a target of")
    void oneCardCoversSeveralTypes() {
        Card both = card("Both", CardType.CREATURE);
        both.setAdditionalTypes(Set.of(CardType.ARTIFACT));
        Card creature = card("Creature", CardType.CREATURE);
        put(caster, creature);
        TargetGraveyardCards types = TargetGraveyardCards.upTo(null, OWN, new Fixed(2)).atLeast(new Fixed(1))
                .choosing(new Together.CoveringEach(Set.of(CardType.CREATURE, CardType.ARTIFACT)));

        assertThat(groups.refusal(gd, spell(types)).map(GameText::renderPublic))
                .contains("No artifact card to target in your graveyard");

        put(caster, both);

        assertThat(groups.refusal(gd, spell(types))).isEmpty();
        assertThat(answer(types, both)).isEmpty();
        assertThat(answer(types, creature)).isPresent();
    }

    @Test
    @DisplayName("Cards over a total mana value aren't offered, nor taken together")
    void totalManaValue() {
        Card two = card("Two", CardType.CREATURE);
        two.setManaCost("{2}");
        Card alsoTwo = card("Also two", CardType.CREATURE);
        alsoTwo.setManaCost("{1}{G}");
        Card five = card("Five", CardType.CREATURE);
        five.setManaCost("{5}");
        put(caster, two, alsoTwo, five);
        TargetGraveyardCards capped = TargetGraveyardCards.upTo(CREATURE, OWN, new Fixed(3))
                .choosing(new Together.TotalManaValueAtMost(new Fixed(3)));

        assertThat(question(capped).cards()).containsExactly(two, alsoTwo);
        assertThat(answer(capped, two)).isEmpty();
        assertThat(answer(capped, two, alsoTwo)).contains("Selected cards exceed the total mana value 3 limit");
    }

    @Test
    @DisplayName("The number of cards chosen has to be one the group takes, and no card is taken twice")
    void theNumberChosen() {
        Card a = card("A", CardType.CREATURE);
        Card b = card("B", CardType.CREATURE);
        put(caster, a, b);

        assertThat(answer(TargetGraveyardCards.upTo(null, OWN, new Fixed(1)), a, b))
                .contains("Too many cards selected: 2 > 1");
        assertThat(answer(TargetGraveyardCards.upTo(null, OWN, new Fixed(2)).exactly(), a))
                .contains("Must choose exactly 2 targets, but chose 1");
        assertThat(answer(TargetGraveyardCards.upTo(null, OWN, new Fixed(2)), a, a)).isPresent();
    }

    @Test
    @DisplayName("\"Other target card\" refuses a card an earlier group took, any other group may take it again")
    void otherTargetCard() {
        Card a = card("A", CardType.CREATURE);
        put(caster, a);
        TargetGraveyardCards one = TargetGraveyardCards.upTo(null, OWN, new Fixed(1));
        SpellGraveyardTargets targets = spell(one, one.otherThanEarlierTargets());
        List<TargetQuestion> questions = groups.questions(gd, targets);

        assertThat(groups.refusal(gd, targets, questions.get(1), List.of(List.of(a.getId())), List.of(a.getId())))
                .isPresent();
        assertThat(groups.refusal(gd, targets, questions.get(0), List.of(List.of(a.getId())), List.of(a.getId())))
                .isEmpty();
    }

    @Test
    @DisplayName("A bound target group counts the cards by the kicker")
    void boundGroupCountsByKicker() {
        spell.targetWhenKicked(new GraveyardCardPredicateTargetFilter(CREATURE, OWN), 1, 1, 2, 2);
        List<CardEffect> effects = List.of(new PutCardsIntoHandEffect(
                TargetGraveyardCards.upTo(CREATURE, OWN, new Fixed(2))));
        put(caster, card("A", CardType.CREATURE));

        assertThat(groups.refusal(gd, SpellGraveyardTargets.of(spell, caster, effects, 0, null, false, false, null)))
                .isEmpty();
        assertThat(groups.refusal(gd, SpellGraveyardTargets.of(spell, caster, effects, 0, null, true, false, null)))
                .isPresent();
    }

    @Test
    @DisplayName("What a spell does only with its gift promised has its targets only then, and the gift may allow more")
    void giftDecidesTheGroup() {
        spell.addStaticEffect(new GiftEffect(2));
        spell.target(new GraveyardCardPredicateTargetFilter(CREATURE, OWN), 0, 3);
        List<CardEffect> effects = List.of(
                new ConditionalEffect(new GiftPromised(), new PutCardsIntoHandEffect(
                        TargetGraveyardCards.upTo(CREATURE, OWN, new Fixed(3)))),
                new ConditionalEffect(new NotCondition(new GiftPromised()), new PutCardsIntoHandEffect(
                        TargetGraveyardCards.upTo(CREATURE, OWN, new Fixed(2)))));

        assertThat(groups.questions(gd, SpellGraveyardTargets.of(spell, caster, effects, 0, null, false, true, null)))
                .extracting(TargetQuestion::max).containsExactly(3);
        assertThat(groups.questions(gd, SpellGraveyardTargets.of(spell, caster, effects, 0, null, false, false, null)))
                .extracting(TargetQuestion::max).containsExactly(2);
    }

    @Test
    @DisplayName("A chosen creature type limits the cards to that type")
    void chosenCreatureType() {
        Card elf = card("Elf", CardType.CREATURE);
        elf.setSubtypes(List.of(CardSubtype.ELF));
        lenient().when(gameQueryService.cardHasSubtype(any(), any(), any(), any())).thenAnswer(call ->
                call.<Card>getArgument(0).getSubtypes().contains(call.<CardSubtype>getArgument(1)));
        put(caster, elf, card("Bear", CardType.CREATURE));
        List<CardEffect> effects = List.of(new PutCardsIntoHandEffect(
                TargetGraveyardCards.upTo(CREATURE, OWN, new Fixed(3))));

        assertThat(groups.questions(gd, SpellGraveyardTargets.of(spell, caster, effects, 0, null, false, false,
                CardSubtype.ELF)).getFirst().cards()).containsExactly(elf);
    }

    @Test
    @DisplayName("The prompt says how many cards, which ones and whose graveyard")
    void prompts() {
        assertThat(prompt(TargetGraveyardCards.upTo(CREATURE, OWN, new Fixed(2)).exactly()))
                .isEqualTo("Choose 2 target creature cards from your graveyard.");
        assertThat(prompt(TargetGraveyardCards.upTo(null, OWN, new Fixed(2)).atLeast(new Fixed(1))))
                .isEqualTo("Choose 1 or 2 target cards from your graveyard.");
        assertThat(prompt(TargetGraveyardCards.upTo(null, ALL, new Fixed(3)).fromASingleGraveyard()))
                .isEqualTo("Choose up to 3 target cards from a single graveyard.");
        assertThat(prompt(TargetGraveyardCards.upTo(CREATURE, ALL, TargetGraveyardCards.ANY_NUMBER)))
                .isEqualTo("Choose any number of target creature cards from graveyards.");
        assertThat(prompt(TargetGraveyardCards.upTo(CREATURE, OWN, new Fixed(2)).exactly()
                .choosing(new Together.SharingACreatureType())))
                .isEqualTo("Choose 2 target creature cards that share a creature type from your graveyard.");
        assertThat(prompt(TargetGraveyardCards.upToOfTargetPlayer(null, new Fixed(1))))
                .isEqualTo("Choose up to 1 target card from Opponent's graveyard.");
    }

    private String prompt(TargetGraveyardCards group) {
        SpellGraveyardTargets targets = new SpellGraveyardTargets(spell, caster, List.of(group), 0, opponent, false, false,
                null);
        return groups.prompt(gd, targets, groups.questions(gd, targets).getFirst());
    }

    private TargetQuestion question(TargetGraveyardCards group) {
        return groups.questions(gd, spell(group)).getFirst();
    }

    private Optional<String> answer(TargetGraveyardCards group, Card... cards) {
        return groups.refusal(gd, spell(group), question(group), List.of(), List.of(cards).stream().map(Card::getId)
                .toList()).map(GameText::renderPublic);
    }

    private SpellGraveyardTargets spell(TargetGraveyardCards... of) {
        return new SpellGraveyardTargets(spell, caster, List.of(of), 0, null, false, false, null);
    }

    private void put(UUID player, Card... cards) {
        gd.playerGraveyards.get(player).addAll(List.of(cards));
    }

    private static Card card(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }
}
