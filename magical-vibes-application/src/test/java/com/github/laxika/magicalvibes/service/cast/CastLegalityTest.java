package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameActionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CastLegalityTest {

    @Mock private CastingPermissionService castingPermissionService;

    private CastLegality castLegality;
    private GameData gd;
    private UUID playerId;
    private Card instant;

    @BeforeEach
    void setUp() {
        castLegality = new CastLegality(castingPermissionService, null, null, null, null, null, null, null);
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        instant = new Card();
        instant.setName("Test Instant");
        instant.setType(CardType.INSTANT);
        instant.setManaCost("{R}");
    }

    @Test
    @DisplayName("Lets a spell nothing stops begin to be cast")
    void noRefusal() {
        assertThat(castLegality.refusal(gd, new CastCandidate(playerId, instant, Zone.HAND))).isNull();
        assertThatCode(() -> castLegality.check(gd, new CastCandidate(playerId, instant, Zone.HAND)))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Refuses a card cast only from a graveyard when it is cast from a hand")
    void refusesGraveyardOnlyCardFromHand() {
        Card graveyardOnly = new Card();
        graveyardOnly.setName("Graveyard Only");
        graveyardOnly.setType(CardType.CREATURE);
        graveyardOnly.addCastingOption(GraveyardCast.castOnlyFromGraveyard());

        assertThat(castLegality.refusal(gd, new CastCandidate(playerId, graveyardOnly, Zone.HAND)).renderPublic())
                .isEqualTo("Card cannot be cast from hand");
        verify(castingPermissionService, never()).spellProhibition(gd, playerId, graveyardOnly);
    }

    @Test
    @DisplayName("Refuses a hand cast while casting spells from the hand is restricted")
    void refusesHandCastUnderHandRestriction() {
        when(castingPermissionService.isSpellCastingFromHandRestricted(gd, playerId, true)).thenReturn(true);

        assertThat(castLegality.refusal(gd, new CastCandidate(playerId, instant, Zone.HAND)).renderPublic())
                .isEqualTo("Card is not playable");
    }

    @Test
    @DisplayName("Judges a cast from another player's hand by the restrictions on casting from that hand")
    void judgesAnotherPlayersHandAsForeign() {
        UUID handOwnerId = UUID.randomUUID();
        when(castingPermissionService.isSpellCastingFromHandRestricted(gd, playerId, false)).thenReturn(true);

        assertThat(castLegality.refusal(gd, new CastCandidate(playerId, instant, Zone.HAND, handOwnerId))
                .renderPublic()).isEqualTo("Card is not playable");
        assertThat(gd.foreignHandPlayPlayerId).isNull();
    }

    @Test
    @DisplayName("A restriction on hand casts doesn't stop a cast from the command zone")
    void handRestrictionDoesNotStopCommandCast() {
        assertThat(castLegality.refusal(gd, new CastCandidate(playerId, instant, Zone.COMMAND))).isNull();
        verify(castingPermissionService, never()).isSpellCastingFromHandRestricted(
                org.mockito.ArgumentMatchers.eq(gd), org.mockito.ArgumentMatchers.eq(playerId),
                org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    @DisplayName("Refuses with the prohibition on the spell, and check throws it")
    void refusesWithSpellProhibition() {
        GameText prohibition = GameText.plain("Card is not playable: a spell with split second is on the stack");
        when(castingPermissionService.spellProhibition(gd, playerId, instant)).thenReturn(prohibition);
        CastCandidate candidate = new CastCandidate(playerId, instant, Zone.HAND);

        assertThat(castLegality.refusal(gd, candidate)).isEqualTo(prohibition);
        assertThatThrownBy(() -> castLegality.check(gd, candidate))
                .isInstanceOf(GameActionException.class)
                .hasMessage("Card is not playable: a spell with split second is on the stack");
    }
}
