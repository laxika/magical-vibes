package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.spell.FreeCastChecks;
import com.github.laxika.magicalvibes.model.IfNotCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CastCardWithoutPayingManaCostIfAbleEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerTestFixtures;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.SpellCastFinalizer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.springframework.context.annotation.Lazy;

@ExtendWith(MockitoExtension.class)
@DisplayName("CastCardWithoutPayingManaCostIfAbleEffectHandler")
class CastCardWithoutPayingManaCostIfAbleEffectHandlerTest {

    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private ExileFreeCastSupport exileFreeCastSupport;
    @Mock private FreeCastChecks freeCastChecks;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private SpellCastFinalizer spellCastFinalizer;
    @Mock private CastSessionService castSessionService;
    @Mock private AdditionalSpellCostService additionalSpellCostService;
    @Mock private SearchWindowCastSupport searchWindowCastSupport;

    @InjectMocks
    private CastCardWithoutPayingManaCostIfAbleEffectHandler handler;

    private GameData gd;
    private UUID player1Id;
    private final CastCardWithoutPayingManaCostIfAbleEffect effect =
            new CastCardWithoutPayingManaCostIfAbleEffect(Subjects.revealedThisWay());

    @BeforeEach
    void setUp() {
        var game = EffectHandlerTestFixtures.newTwoPlayerGameData(true);
        gd = game.gameData();
        player1Id = game.player1Id();
        // Field-injected (@Lazy) in production, so constructor injection leaves them out.
        ReflectionTestUtils.setField(handler, "castSessionService", castSessionService);
        ReflectionTestUtils.setField(handler, "additionalSpellCostService", additionalSpellCostService);
        ReflectionTestUtils.setField(handler, "freeCastChecks", freeCastChecks);
    }

    private void resolveWithHandCard(Card card) {
        gd.playerHands.get(player1Id).add(card);
        when(subjectResolutionService.locatedCards(eq(gd), any(), eq(effect), any()))
                .thenReturn(List.of(new SubjectResolutionService.LocatedCard(card, Zone.HAND, player1Id)));
        StackEntry entry = EffectHandlerTestFixtures.createEntry(
                EffectHandlerTestFixtures.createCard("Wild Evocation"), player1Id, List.of(effect));
        handler.resolve(gd, entry, effect);
    }

    @Test
    @DisplayName("A card in its caster's hand is cast through the cast session for {0}, staying in the hand if not cast")
    void handCardIsCastThroughTheSession() {
        Card instant = EffectHandlerTestFixtures.createInstantCard("Revealed Bolt");
        when(additionalSpellCostService.satisfiableWithoutManaCost(gd, player1Id, instant)).thenReturn(true);

        resolveWithHandCard(instant);

        verify(castSessionService).castFromHand(eq(gd), any(Player.class), eq(player1Id), eq(instant.getId()),
                argThat(cast -> "{0}".equals(cast.replacementManaCost())
                        && cast.faces().equals(Set.of(SpellFace.CARD))
                        && cast.followUp().notCastDestination() == IfNotCast.HAND
                        && player1Id.equals(cast.followUp().notCastZoneOwnerId())), eq(true));
    }

    @Test
    @DisplayName("A card whose additional cost can't be paid isn't handed to the cast session")
    void unpayableAdditionalCostIsNotHandedToTheSession() {
        Card instant = EffectHandlerTestFixtures.createInstantCard("Revealed Fling");
        when(additionalSpellCostService.satisfiableWithoutManaCost(gd, player1Id, instant)).thenReturn(false);

        resolveWithHandCard(instant);

        verify(castSessionService, never()).castFromHand(any(), any(), any(), any(), any(), anyBoolean());
    }

    @Test
    @DisplayName("A card in a library is cast from there as a face that can be cast")
    void libraryCardIsCastFromTheLibrary() {
        Card instant = EffectHandlerTestFixtures.createInstantCard("Found Bolt");
        when(freeCastChecks.castableFaces(eq(gd), eq(player1Id), eq(instant), eq(Zone.LIBRARY), eq(0), any()))
                .thenReturn(Set.of(SpellFace.CARD));

        SubjectResolutionService.LocatedCard located = resolveWithLibraryCard(instant);

        verify(searchWindowCastSupport).cast(eq(gd), any(Player.class),
                eq(new SearchWindowCastSupport.Offer(located, Set.of(SpellFace.CARD))), eq(0));
    }

    @Test
    @DisplayName("A card in a library no face of which can be cast stays there")
    void uncastableLibraryCardStays() {
        Card instant = EffectHandlerTestFixtures.createInstantCard("Found Bolt");
        when(freeCastChecks.castableFaces(eq(gd), eq(player1Id), eq(instant), eq(Zone.LIBRARY), eq(0), any()))
                .thenReturn(Set.of());

        resolveWithLibraryCard(instant);

        verify(searchWindowCastSupport, never()).cast(any(), any(), any(), anyInt());
    }

    private SubjectResolutionService.LocatedCard resolveWithLibraryCard(Card card) {
        var located = new SubjectResolutionService.LocatedCard(card, Zone.LIBRARY, player1Id);
        when(subjectResolutionService.locatedCards(eq(gd), any(), eq(effect), any())).thenReturn(List.of(located));
        handler.resolve(gd, EffectHandlerTestFixtures.createEntry(
                EffectHandlerTestFixtures.createCard("Sunforger"), player1Id, List.of(effect)), effect);
        return located;
    }
}
