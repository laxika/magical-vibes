package com.github.laxika.magicalvibes.service.ability.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MultiplePermanentSacrificeCostHandlerTest {

    @Mock
    private PredicateEvaluationService predicateEvaluationService;

    @Mock
    private PermanentSacrificeAction sacrificeAction;

    private final PermanentPredicate filter = new PermanentIsArtifactPredicate();
    private final SacrificePermanentCost cost = SacrificePermanentCost.of(3, filter);
    private MultiplePermanentSacrificeCostHandler handler;

    private GameData gameData;
    private Player player;
    private UUID playerId;

    @BeforeEach
    void setUp() {
        handler = new MultiplePermanentSacrificeCostHandler(cost, predicateEvaluationService, sacrificeAction, null);
        playerId = UUID.randomUUID();
        player = new Player(playerId, "TestPlayer");
        gameData = new GameData(UUID.randomUUID(), "test", playerId, "TestPlayer");
        gameData.playerBattlefields.put(playerId, new ArrayList<>());
    }

    @Test
    @DisplayName("costEffect returns the sacrifice cost")
    void costEffectReturnsCost() {
        assertThat(handler.costEffect()).isSameAs(cost);
    }

    @Test
    @DisplayName("requiredCount returns count from cost record")
    void requiredCountReturnsCountFromCost() {
        assertThat(handler.requiredCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("getPromptMessage includes remaining count")
    void getPromptMessageIncludesRemaining() {
        assertThat(handler.getPromptMessage(2)).isEqualTo("Choose a permanent to sacrifice (2 remaining).");
    }

    @Test
    @DisplayName("Several permanents count down in the prompt instead of naming the description")
    void multiplePermanentCostCountsDownInsteadOfDescription() {
        MultiplePermanentSacrificeCostHandler landsHandler = new MultiplePermanentSacrificeCostHandler(
                SacrificePermanentCost.of(2, filter, "lands"), predicateEvaluationService, sacrificeAction, null);

        assertThat(landsHandler.getPromptMessage(2)).isEqualTo("Choose a permanent to sacrifice (2 remaining).");
    }

    @Test
    @DisplayName("Refuses a sacrifice count form, which has its own payment path")
    void refusesCountForms() {
        for (SacrificePermanentCost form : List.of(SacrificePermanentCost.anyNumber(filter),
                SacrificePermanentCost.x(filter), SacrificePermanentCost.all(filter),
                SacrificePermanentCost.halfRoundedUp(filter))) {
            assertThatThrownBy(() -> new MultiplePermanentSacrificeCostHandler(
                    form, predicateEvaluationService, sacrificeAction, null))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("exact count");
        }
    }

    @Test
    @DisplayName("Several permanents may include the ability's own source")
    void multiplePermanentCostCanIncludeSource() {
        Permanent source = createPermanent("Source Artifact");
        Permanent other = createPermanent("Other Artifact");
        gameData.playerBattlefields.get(playerId).addAll(List.of(source, other));
        MultiplePermanentSacrificeCostHandler sourceHandler = new MultiplePermanentSacrificeCostHandler(
                SacrificePermanentCost.of(2, filter), predicateEvaluationService, sacrificeAction, source.getId());
        when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class), eq(filter),
                any(FilterContext.class))).thenReturn(true);

        assertThat(sourceHandler.getValidChoiceIds(gameData, playerId))
                .containsExactly(source.getId(), other.getId());
    }

    @Test
    @DisplayName("single permanent cost uses description and requires one choice")
    void singlePermanentCostUsesDescription() {
        SacrificePermanentCost singleCost = new SacrificePermanentCost(filter, "Sacrifice a Goblin");
        MultiplePermanentSacrificeCostHandler singleHandler = new MultiplePermanentSacrificeCostHandler(
                singleCost, predicateEvaluationService, sacrificeAction, null);

        assertThat(singleHandler.costEffect()).isSameAs(singleCost);
        assertThat(singleHandler.requiredCount()).isEqualTo(1);
        assertThat(singleHandler.getPromptMessage(1))
                .isEqualTo("Choose a permanent to sacrifice (Sacrifice a Goblin).");
    }

    @Test
    @DisplayName("single permanent cost can allow sacrificing source")
    void singlePermanentCostCanAllowSource() {
        SacrificePermanentCost singleCost = new SacrificePermanentCost(filter, "Sacrifice a Goblin", false);
        Permanent source = createPermanent("Source Goblin");
        UUID sourceId = source.getId();
        MultiplePermanentSacrificeCostHandler singleHandler = new MultiplePermanentSacrificeCostHandler(
                singleCost, predicateEvaluationService, sacrificeAction, sourceId);
        gameData.playerBattlefields.get(playerId).add(source);

        when(predicateEvaluationService.matchesPermanentPredicate(
                eq(source), eq(filter), any(FilterContext.class))).thenReturn(true);

        assertThat(singleHandler.getValidChoiceIds(gameData, playerId)).containsExactly(sourceId);
    }

    @Test
    @DisplayName("source-dependent filters receive context when source sacrifice is allowed")
    void sourceDependentFilterReceivesContextWhenSourceSacrificeIsAllowed() {
        Permanent source = createPermanent("Source Creature");
        UUID sourceId = source.getId();
        SacrificePermanentCost singleCost = new SacrificePermanentCost(
                new PermanentIsSourcePermanentPredicate(), "this permanent", false);
        MultiplePermanentSacrificeCostHandler singleHandler = new MultiplePermanentSacrificeCostHandler(
                singleCost, predicateEvaluationService, sacrificeAction, sourceId);
        gameData.playerBattlefields.get(playerId).add(source);

        when(predicateEvaluationService.matchesPermanentPredicate(
                eq(source), eq(singleCost.filter()), any(FilterContext.class))).thenReturn(true);

        assertThat(singleHandler.getValidChoiceIds(gameData, playerId)).containsExactly(sourceId);
    }

    // =========================================================================
    // validateCanPay
    // =========================================================================

    @Test
    @DisplayName("validateCanPay throws when not enough matching permanents")
    void validateCanPayThrowsWhenNotEnoughMatching() {
        Permanent artifact1 = createPermanent("Artifact A");
        Permanent artifact2 = createPermanent("Artifact B");
        gameData.playerBattlefields.get(playerId).addAll(List.of(artifact1, artifact2));

        when(predicateEvaluationService.matchesPermanentPredicate(gameData, artifact1, filter)).thenReturn(true);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, artifact2, filter)).thenReturn(true);

        // Only 2 matching but need 3
        assertThatThrownBy(() -> handler.validateCanPay(gameData, playerId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough permanents to sacrifice");
    }

    @Test
    @DisplayName("validateCanPay throws when battlefield is empty")
    void validateCanPayThrowsWhenBattlefieldEmpty() {
        assertThatThrownBy(() -> handler.validateCanPay(gameData, playerId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough permanents to sacrifice");
    }

    @Test
    @DisplayName("validateCanPay succeeds when exact count matches")
    void validateCanPaySucceedsWhenExactCount() {
        Permanent artifact1 = createPermanent("Artifact A");
        Permanent artifact2 = createPermanent("Artifact B");
        Permanent artifact3 = createPermanent("Artifact C");
        gameData.playerBattlefields.get(playerId).addAll(List.of(artifact1, artifact2, artifact3));

        when(predicateEvaluationService.matchesPermanentPredicate(gameData, artifact1, filter)).thenReturn(true);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, artifact2, filter)).thenReturn(true);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, artifact3, filter)).thenReturn(true);

        handler.validateCanPay(gameData, playerId);
        // no exception = success
    }

    @Test
    @DisplayName("validateCanPay does not count non-matching permanents")
    void validateCanPayDoesNotCountNonMatching() {
        Permanent artifact = createPermanent("Artifact A");
        Permanent enchantment = createPermanent("Enchantment A");
        gameData.playerBattlefields.get(playerId).addAll(List.of(artifact, enchantment));

        when(predicateEvaluationService.matchesPermanentPredicate(gameData, artifact, filter)).thenReturn(true);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, enchantment, filter)).thenReturn(false);

        // Only 1 matching but need 3
        assertThatThrownBy(() -> handler.validateCanPay(gameData, playerId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough permanents to sacrifice");
    }

    // =========================================================================
    // getValidChoiceIds
    // =========================================================================

    @Test
    @DisplayName("getValidChoiceIds returns empty list when no matching permanents")
    void getValidChoiceIdsEmptyWhenNoMatching() {
        Permanent enchantment = createPermanent("Enchantment");
        gameData.playerBattlefields.get(playerId).add(enchantment);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, enchantment, filter)).thenReturn(false);

        List<UUID> result = handler.getValidChoiceIds(gameData, playerId);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("getValidChoiceIds returns empty list when battlefield is null")
    void getValidChoiceIdsEmptyWhenBattlefieldNull() {
        UUID otherPlayerId = UUID.randomUUID();

        List<UUID> result = handler.getValidChoiceIds(gameData, otherPlayerId);

        assertThat(result).isEmpty();
    }

    @Test
    @DisplayName("getValidChoiceIds returns only matching permanent IDs")
    void getValidChoiceIdsFiltersToMatching() {
        Permanent artifact1 = createPermanent("Artifact A");
        Permanent enchantment = createPermanent("Enchantment");
        Permanent artifact2 = createPermanent("Artifact B");
        gameData.playerBattlefields.get(playerId).addAll(List.of(artifact1, enchantment, artifact2));

        when(predicateEvaluationService.matchesPermanentPredicate(gameData, artifact1, filter)).thenReturn(true);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, enchantment, filter)).thenReturn(false);
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, artifact2, filter)).thenReturn(true);

        List<UUID> result = handler.getValidChoiceIds(gameData, playerId);

        assertThat(result).containsExactly(artifact1.getId(), artifact2.getId());
    }

    // =========================================================================
    // validateAndPay
    // =========================================================================

    @Test
    @DisplayName("validateAndPay throws when chosen permanent does not match filter")
    void validateAndPayThrowsForNonMatching() {
        Permanent enchantment = createPermanent("Not Matching");
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, enchantment, filter)).thenReturn(false);

        assertThatThrownBy(() -> handler.validateAndPay(gameData, player, enchantment))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Must sacrifice a matching permanent");

        verify(sacrificeAction, never()).sacrifice(any(), any(), any());
    }

    @Test
    @DisplayName("validateAndPay sacrifices the chosen matching permanent")
    void validateAndPaySacrificesMatching() {
        Permanent artifact = createPermanent("Sol Ring");
        when(predicateEvaluationService.matchesPermanentPredicate(gameData, artifact, filter)).thenReturn(true);

        handler.validateAndPay(gameData, player, artifact);

        verify(sacrificeAction).sacrifice(gameData, player, artifact);
    }

    @Test
    @DisplayName("source-dependent filters receive the activating permanent context")
    void sourceDependentFiltersReceiveSourceContext() {
        Permanent host = createPermanent("Enchanted Creature");
        Permanent aura = createPermanent("Aura");
        gameData.playerBattlefields.get(playerId).add(host);
        UUID auraId = aura.getId();
        SacrificePermanentCost hostCost = new SacrificePermanentCost(
                new PermanentIsHostOfSourceAuraPredicate(), "the enchanted creature");
        MultiplePermanentSacrificeCostHandler hostHandler = new MultiplePermanentSacrificeCostHandler(
                hostCost, predicateEvaluationService, sacrificeAction, auraId);

        when(predicateEvaluationService.matchesPermanentPredicate(
                eq(host), eq(hostCost.filter()), any(FilterContext.class))).thenReturn(true);

        assertThat(hostHandler.getValidChoiceIds(gameData, playerId)).containsExactly(host.getId());
        verify(predicateEvaluationService).matchesPermanentPredicate(
                eq(host), eq(hostCost.filter()), any(FilterContext.class));
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    private Permanent createPermanent(String name) {
        Card card = new Card();
        card.setName(name);
        card.setManaCost("{0}");
        return new Permanent(card);
    }
}
