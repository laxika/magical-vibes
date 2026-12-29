package com.github.laxika.magicalvibes.service.cast;

import java.util.Optional;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CastSource;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CastLegalityTest {

    @Mock private CastingPermissionService castingPermissionService;
    @Mock private GameQueryService gameQueryService;

    private CastLegality castLegality;
    private GameData gd;
    private UUID playerId;
    private Card instant;

    @BeforeEach
    void setUp() {
        lenient().when(gameQueryService.withQueryScope(any(), any()))
                .thenAnswer(invocation -> invocation.<Supplier<?>>getArgument(1).get());
        castLegality = new CastLegality(castingPermissionService, gameQueryService, null, null, null, null, null, null, null, null,
                null, null);
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        instant = new Card();
        instant.setName("Test Instant");
        instant.setType(CardType.INSTANT);
        instant.setManaCost("{R}");
    }

    private void castableNow() {
        when(castingPermissionService.canCastWithSpellTimingRestriction(gd, playerId, instant)).thenReturn(true);
        when(castingPermissionService.canCastWithTiming(gd, playerId, instant, false, false, true, 0))
                .thenReturn(true);
        when(castingPermissionService.canCastWithCastCondition(gd, playerId, instant)).thenReturn(true);
    }

    private String reason(CastCandidate candidate) {
        return castLegality.check(gd, candidate, 0).map(GameText::renderPublic).orElse(null);
    }

    @Test
    @DisplayName("Lets a spell nothing stops begin to be cast")
    void noRefusal() {
        castableNow();
        assertThat(castLegality.check(gd, new CastCandidate(playerId, instant, Zone.HAND), 0)).isEmpty();
    }

    @Test
    @DisplayName("Refuses a card cast only from a graveyard when it is cast from a hand")
    void refusesGraveyardOnlyCardFromHand() {
        Card graveyardOnly = new Card();
        graveyardOnly.setName("Graveyard Only");
        graveyardOnly.setType(CardType.CREATURE);
        graveyardOnly.addCastingOption(GraveyardCast.castOnlyFromGraveyard());

        assertThat(reason(new CastCandidate(playerId, graveyardOnly, Zone.HAND)))
                .isEqualTo("Card cannot be cast from hand");
        verify(castingPermissionService, never()).checkSpellProhibitions(gd, playerId, graveyardOnly);
    }

    @Test
    @DisplayName("Refuses a hand cast while casting spells from the hand is restricted")
    void refusesHandCastUnderHandRestriction() {
        when(castingPermissionService.isSpellCastingFromHandRestricted(gd, playerId, true)).thenReturn(true);

        assertThat(reason(new CastCandidate(playerId, instant, Zone.HAND)))
                .isEqualTo("Card is not playable");
    }

    @Test
    @DisplayName("Judges a cast from another player's hand by the restrictions on casting from that hand")
    void judgesAnotherPlayersHandAsForeign() {
        UUID handOwnerId = UUID.randomUUID();
        when(castingPermissionService.isSpellCastingFromHandRestricted(gd, playerId, false)).thenReturn(true);

        assertThat(reason(new CastCandidate(playerId, instant, Zone.HAND, handOwnerId))).isEqualTo("Card is not playable");
        assertThat(gd.foreignHandPlayPlayerId).isNull();
    }

    @Test
    @DisplayName("A restriction on hand casts doesn't stop a cast from the command zone")
    void handRestrictionDoesNotStopCommandCast() {
        castableNow();

        assertThat(castLegality.check(gd, new CastCandidate(playerId, instant, Zone.COMMAND), 0)).isEmpty();
        verify(castingPermissionService, never()).isSpellCastingFromHandRestricted(
                org.mockito.ArgumentMatchers.eq(gd), org.mockito.ArgumentMatchers.eq(playerId),
                org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    @DisplayName("Refuses with the prohibition on the spell")
    void refusesWithSpellProhibition() {
        GameText prohibition = GameText.plain("Card is not playable: a spell with split second is on the stack");
        when(castingPermissionService.checkSpellProhibitions(gd, playerId, instant))
                .thenReturn(Optional.of(prohibition));
        CastCandidate candidate = new CastCandidate(playerId, instant, Zone.HAND);

        assertThat(castLegality.check(gd, candidate, 0)).contains(prohibition);
    }

    @Test
    @DisplayName("Refuses a spell its card type's timing doesn't allow now, with the message of the zone it is cast from")
    void refusesTimingWithTheZonesMessage() {
        when(castingPermissionService.canCastWithSpellTimingRestriction(gd, playerId, instant)).thenReturn(true);

        assertThat(reason(new CastCandidate(playerId, instant, Zone.GRAVEYARD)))
                .isEqualTo("Cannot cast sorcery-speed spell from a graveyard now");
        assertThat(reason(new CastCandidate(playerId, instant, Zone.EXILE)))
                .isEqualTo("Cannot cast sorcery-speed spell from exile now");
        assertThat(reason(new CastCandidate(playerId, instant, Zone.HAND))).isEqualTo("Card is not playable");
    }

    @Test
    @DisplayName("Refuses a spell whose own timing restriction or cast condition isn't met")
    void refusesTimingRestrictionAndCastCondition() {
        CastCandidate candidate = new CastCandidate(playerId, instant, Zone.HAND);

        assertThat(reason(candidate)).isEqualTo("Card is not playable");
        verify(castingPermissionService, never()).canCastWithCastCondition(gd, playerId, instant);

        when(castingPermissionService.canCastWithSpellTimingRestriction(gd, playerId, instant)).thenReturn(true);
        when(castingPermissionService.canCastWithTiming(gd, playerId, instant, false, false, true, 0))
                .thenReturn(true);
        assertThat(reason(candidate)).isEqualTo("Card is not playable");
    }

    @Test
    @DisplayName("A cast an effect makes while it resolves meets no card-type timing, but not while its caster is locked")
    void resolutionCastIgnoresTypeTimingButNotTheLock() {
        CastSource source = new CastSource.Exile(instant.getId(), Zone.EXILE, new CastSource.ResolutionCast(false, false,
                GameData.ResolutionCastFollowUp.UNDO_IF_NOT_CAST));
        CastCandidate candidate = new CastCandidate(playerId, instant, Zone.EXILE, playerId, source);
        when(castingPermissionService.canCastWithSpellTimingRestriction(gd, playerId, instant)).thenReturn(true);
        when(castingPermissionService.canCastWithCastCondition(gd, playerId, instant)).thenReturn(true);
        when(castingPermissionService.canCastDuringResolution(gd, playerId)).thenReturn(true);

        assertThat(castLegality.check(gd, candidate, 0)).isEmpty();

        when(castingPermissionService.canCastDuringResolution(gd, playerId)).thenReturn(false);
        assertThat(reason(candidate))
                .isEqualTo("Card is not playable: you can't cast spells now");
    }

    @Test
    @DisplayName("A cast from the top of a library is timed by the permissions that reach the library's top card")
    void libraryTopCastUsesLibraryTopTiming() {
        CastCandidate candidate = new CastCandidate(playerId, instant, Zone.LIBRARY, playerId,
                new CastSource.LibraryTop(playerId));
        when(castingPermissionService.canCastWithSpellTimingRestriction(gd, playerId, instant)).thenReturn(true);
        when(castingPermissionService.canCastWithTimingFromLibraryTop(gd, playerId, instant, false, false, true, 2))
                .thenReturn(true);
        when(castingPermissionService.canCastWithCastCondition(gd, playerId, instant)).thenReturn(true);

        assertThat(castLegality.check(gd, candidate, 2)).isEmpty();
    }
}
