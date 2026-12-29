package com.github.laxika.magicalvibes.service.filter;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.filter.CardIsSelfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.CombinedPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentBasePowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCharacteristicPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentCombatPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledContinuouslySinceBeginningOfTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHistoryPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsDamagedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTappedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentMinManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerToughnessPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentStatePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryNotPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryTruePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;

/** {@link PredicateEvaluationService} has each family of predicates judged. */
@ExtendWith(MockitoExtension.class)
class PredicateFamiliesTest {

    @Mock
    private GameQueryService gameQueryService;

    private final UUID you = UUID.randomUUID();
    private final GameData gameData = new GameData(UUID.randomUUID(), "test", you, "You");
    private Permanent permanent;
    private FilterContext context;
    private PredicateEvaluationService service;

    /**
     * The permanent is the source: a tapped, attacking 2/2 creature token with mana value 3, under your control since
     * the turn began.
     */
    @BeforeEach
    void setUp() {
        service = new PredicateEvaluationService(gameQueryService);
        Card card = new Card();
        card.setName("Test creature");
        card.setType(CardType.CREATURE);
        card.setPower(2);
        card.setToughness(2);
        card.setToken(true);
        permanent = new Permanent(card);
        permanent.tap();
        permanent.setAttacking(true);
        permanent.setSummoningSick(false);
        context = FilterContext.of(new GameData(UUID.randomUUID(), "test", you, "Player1"))
                .withSourcePermanentId(permanent.getId());
        lenient().when(gameQueryService.getPermanentManaValue(any(), any())).thenReturn(3);
        lenient().when(gameQueryService.computeStaticBonus(any(), any())).thenReturn(GameQueryService.StaticBonus.NONE);
    }

    static Stream<Arguments> families() {
        return Stream.of(
                arguments(CombinedPermanentPredicate.class, new PermanentTruePredicate(),
                        new PermanentNotPredicate(new PermanentTruePredicate())),
                arguments(PermanentCharacteristicPredicate.class, new PermanentIsTokenPredicate(),
                        new PermanentIsLandPredicate()),
                arguments(PermanentRelationPredicate.class, new PermanentIsSourceCardPredicate(),
                        new PermanentIsTargetCardPredicate()),
                arguments(PermanentStatePredicate.class, new PermanentIsTappedPredicate(),
                        new PermanentIsDamagedPredicate()),
                arguments(PermanentCombatPredicate.class, new PermanentIsAttackingPredicate(),
                        new PermanentIsBlockingPredicate()),
                arguments(PermanentPowerToughnessPredicate.class, new PermanentBasePowerAtMostPredicate(2),
                        new PermanentBasePowerAtMostPredicate(1)),
                arguments(PermanentManaValuePredicate.class, new PermanentMaxManaValuePredicate(3),
                        new PermanentMinManaValuePredicate(4)),
                arguments(PermanentHistoryPredicate.class,
                        new PermanentControlledContinuouslySinceBeginningOfTurnPredicate(),
                        new PermanentAttackedThisTurnPredicate()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("families")
    @DisplayName("A permanent predicate of each family is judged by what the permanent is")
    void judgesEachFamily(Class<? extends PermanentPredicate> family, PermanentPredicate matching,
                          PermanentPredicate other) {
        assertThat(family).isAssignableFrom(matching.getClass()).isAssignableFrom(other.getClass());
        assertThat(service.matchesPermanentPredicate(permanent, matching, context)).isTrue();
        assertThat(service.matchesPermanentPredicate(permanent, other, context)).isFalse();
    }

    @Test
    @DisplayName("The families of permanent predicates judged here are all there are")
    void coversEveryFamily() {
        assertThat(families().map(family -> family.get()[0]))
                .containsExactlyInAnyOrder((Object[]) PermanentPredicate.class.getPermittedSubclasses());
    }

    @Test
    @DisplayName("A static filter is judged for the source it belongs to, as a single leaf without one")
    void judgesStaticFilters() {
        assertThat(service.matchesStaticFilter(permanent, new PermanentIsSourceCardPredicate(), context)).isTrue();
        assertThat(service.matchesStaticFilter(permanent, new PermanentIsSourceCardPredicate(), FilterContext.empty()))
                .isFalse();
        assertThat(service.matchesStaticLeaf(permanent, new PermanentIsTappedPredicate())).isTrue();
        assertThat(service.matchesStaticLeaf(permanent, new PermanentIsBlockingPredicate())).isFalse();
    }

    @Test
    @DisplayName("Card predicates are judged by the card and the source")
    void judgesCardPredicates() {
        Card card = permanent.getCard();
        assertThat(service.matchesCardPredicate(card, new CardIsTokenPredicate(), null, null)).isTrue();
        assertThat(service.matchesCardPredicate(card, new CardIsSelfPredicate(), card.getId(), null)).isTrue();
        assertThat(service.matchesCardPredicate(card, new CardIsSelfPredicate(), UUID.randomUUID(), null)).isFalse();
    }

    @Test
    @DisplayName("Stack entry predicates are judged by the entry")
    void judgesStackEntryPredicates() {
        StackEntry spell = new StackEntry(StackEntryType.CREATURE_SPELL, permanent.getCard(), you, "test spell",
                List.of());
        StackEntryTruePredicate always = new StackEntryTruePredicate();
        assertThat(service.matchesStackEntryPredicate(gameData, spell, always, you)).isTrue();
        assertThat(service.matchesStackEntryPredicate(gameData, spell, new StackEntryNotPredicate(always), you)).isFalse();
    }
}
