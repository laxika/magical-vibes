package com.github.laxika.magicalvibes.service.target;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.GraveyardCardPredicateTargetFilter;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;

/** How {@link TargetGroupAssignmentService} gives graveyard targets their "up to one" groups. */
@ExtendWith(MockitoExtension.class)
class TargetGroupAssignmentServiceTest {

    @Mock
    private GameQueryService gameQueryService;
    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    private TargetGroupAssignmentService service;
    private GameData gd;
    private Card spell;

    @BeforeEach
    void setUp() {
        service = new TargetGroupAssignmentService(gameQueryService, predicateEvaluationService);
        gd = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "Player1");
        spell = new Card();
        for (CardType type : List.of(CardType.ARTIFACT, CardType.CREATURE, CardType.LAND)) {
            spell.target(new GraveyardCardPredicateTargetFilter(new CardTypePredicate(type),
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD), 0, 1);
        }
    }

    @Test
    @DisplayName("Targets that fit one group each are assigned to it, whatever order they are named in")
    void assignsTheOnlyWay() {
        Card land = inGraveyard(CardType.LAND);
        Card artifact = inGraveyard(CardType.ARTIFACT);

        var groups = assign(List.of(land.getId(), artifact.getId()), List.of());

        assertThat(groups.assignment().orderedTargetIds()).containsExactly(artifact.getId(), land.getId());
        assertThat(groups.assignment().groupSizes()).containsExactly(1, 0, 1);
    }

    @Test
    @DisplayName("A target that fits two groups is asked about, with the groups it may be chosen for")
    void asksForATargetThatFitsSeveralGroups() {
        Card land = inGraveyard(CardType.LAND);
        Card golem = inGraveyard(CardType.ARTIFACT, CardType.CREATURE);
        List<UUID> targets = List.of(land.getId(), golem.getId());

        var question = assign(targets, List.of());

        assertThat(question.assignment()).isNull();
        assertThat(question.askedTargetId()).isEqualTo(golem.getId());
        assertThat(question.options()).containsExactly(0, 1);
        assertThat(question.chosenGroups()).containsExactly(2);
        assertThat(assign(targets, List.of(2, 1)).assignment().groupSizes()).containsExactly(0, 1, 1);
    }

    @Test
    @DisplayName("A target that fits two groups isn't asked about when another target needs one of them")
    void doesNotAskWhenAnotherTargetTakesAGroup() {
        Card golem = inGraveyard(CardType.ARTIFACT, CardType.CREATURE);
        Card creature = inGraveyard(CardType.CREATURE);

        var groups = assign(List.of(golem.getId(), creature.getId()), List.of());

        assertThat(groups.assignment().orderedTargetIds()).containsExactly(golem.getId(), creature.getId());
    }

    @Test
    @DisplayName("Targets that can't each have a group of their own aren't assigned")
    void refusesTwoTargetsForOneGroup() {
        Card first = inGraveyard(CardType.LAND);
        Card second = inGraveyard(CardType.LAND);

        assertThat(service.assignOptionalGraveyardGroups(gd, spell, List.of(first.getId(), second.getId()), 0,
                List.of())).isEmpty();
    }

    private TargetGroupAssignmentService.GraveyardGroups assign(List<UUID> targets, List<Integer> chosen) {
        return service.assignOptionalGraveyardGroups(gd, spell, targets, 0, chosen).orElseThrow();
    }

    private Card inGraveyard(CardType... types) {
        Card card = new Card();
        lenient().when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
        lenient().when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(UUID.randomUUID());
        for (CardType type : types) {
            CardPredicate filter = new CardTypePredicate(type);
            lenient().when(predicateEvaluationService.matchesCardPredicate(eq(card), eq(filter), any(), any(), any(),
                    any(), any(), anyInt())).thenReturn(true);
        }
        return card;
    }
}
