package com.github.laxika.magicalvibes.service.battlefield;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class CloneServiceTest {

    private final UUID casterId = UUID.randomUUID();
    private final UUID gathererId = UUID.randomUUID();
    private final GameQueryService gameQueryService = mock(GameQueryService.class);
    private final PlayerInputService playerInputService = mock(PlayerInputService.class);
    private final PredicateEvaluationService predicateEvaluationService = mock(PredicateEvaluationService.class);
    private final BattlefieldPlacementService placementService = mock(BattlefieldPlacementService.class);
    private final Card clone = new Card();
    private GameData gameData;
    private CloneService service;

    @BeforeEach
    void setUp() {
        service = new CloneService(gameQueryService, predicateEvaluationService, mock(GameLogService.class),
                playerInputService, mock(LegendRuleService.class), mock(BattlefieldEntryService.class),
                mock(PermanentCopierService.class), mock(AmountEvaluationService.class),
                mock(ConditionEvaluationService.class), mock(AuraAttachmentService.class));
        ReflectionTestUtils.setField(service, "battlefieldPlacementService", placementService);
        gameData = new GameData(UUID.randomUUID(), "test", casterId, "Player");
        gameData.orderedPlayerIds.add(casterId);
        clone.setName("Clone");
        clone.setType(CardType.CREATURE);
        clone.addStaticEffect(new CopyPermanentOnEnterEffect(new PermanentIsCreaturePredicate(), "creature"));
        Card bear = new Card();
        bear.setName("Bear");
        bear.setType(CardType.CREATURE);
        gameData.playerBattlefields.put(casterId, new ArrayList<>(List.of(new Permanent(bear))));
        when(predicateEvaluationService.matchesPermanentPredicate(any(Permanent.class), any(), any())).thenReturn(true);
        when(placementService.resolveEnteringController(any(), any(), any())).thenReturn(gathererId);
    }

    @Test
    @DisplayName("Offers a creature that can copy another the copy before it enters")
    void offersTheCopy() {
        assertThat(service.prepareCloneReplacementEffect(gameData, casterId, clone, null, 0)).isTrue();

        verify(playerInputService).processNextMayAbility(gameData);
    }

    @Test
    @DisplayName("Offers no copy to a creature without its abilities under the player it would enter under")
    void offersNoCopyWithoutAbilities() {
        when(gameQueryService.hasLostPrintedAbilitiesAsEntering(eq(gameData), eq(gathererId), any())).thenReturn(true);

        assertThat(service.prepareCloneReplacementEffect(gameData, casterId, clone, null, 0)).isFalse();

        verifyNoInteractions(playerInputService);
        assertThat(gameData.cloneOperation.card).isNull();
    }
}
