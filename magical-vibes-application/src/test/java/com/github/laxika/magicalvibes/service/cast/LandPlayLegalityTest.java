package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.ControlledCardPlay;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.spell.NotEnoughManaException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LandPlayLegalityTest {

    @Mock private CastingPermissionService castingPermissionService;
    @Mock private GameQueryService gameQueryService;

    private LandPlayLegality legality;
    private GameData gd;
    private UUID playerId;
    private Card land;

    @BeforeEach
    void setUp() {
        legality = new LandPlayLegality(castingPermissionService, gameQueryService, null);
        playerId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", playerId, "Player1");
        gd.activePlayerId = playerId;
        gd.currentStep = TurnStep.PRECOMBAT_MAIN;
        gd.playerManaPools.put(playerId, new ManaPool());
        land = new Card();
        land.setName("Test Land");
        land.setType(CardType.LAND);
        lenient().when(castingPermissionService.canPlayLandDuringResolution(eq(gd), eq(playerId), any()))
                .thenReturn(true);
    }

    private String refusal(Card face, Zone zone) {
        return legality.check(gd, new CastCandidate(playerId, face, zone)).map(GameText::renderPublic).orElse(null);
    }

    private Card creatureLand() {
        Card arbor = new Card();
        arbor.setName("Test Creature Land");
        arbor.setType(CardType.LAND);
        arbor.setAdditionalTypes(Set.of(CardType.CREATURE));
        return arbor;
    }

    private void putSpellOnStack() {
        Card spell = new Card();
        spell.setName("Test Spell");
        spell.setType(CardType.INSTANT);
        gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, spell, playerId, "Test Spell", List.of()));
    }

    @Nested
    @DisplayName("Timing and turn")
    class Timing {

        @Test
        @DisplayName("Lets a land from the hand be played in a main phase with an empty stack")
        void playableInMainPhase() {
            assertThat(refusal(land, Zone.HAND)).isNull();
            assertThatCode(() -> legality.requirePlayable(gd, new CastCandidate(playerId, land, Zone.HAND)))
                    .doesNotThrowAnyException();
        }

        @Test
        @DisplayName("Refuses a card that isn't a land")
        void refusesNonland() {
            Card spell = new Card();
            spell.setType(CardType.SORCERY);

            assertThat(refusal(spell, Zone.HAND)).isEqualTo("Card is not playable");
        }

        @Test
        @DisplayName("Refuses a land with no land play left, off its player's turn or under a restriction")
        void refusesWhenTheRestrictionsPartRefuses() {
            when(castingPermissionService.canPlayLandDuringResolution(gd, playerId, land)).thenReturn(false);

            assertThat(refusal(land, Zone.HAND)).isEqualTo("Card is not playable");
            assertThatThrownBy(() -> legality.requirePlayable(gd, new CastCandidate(playerId, land, Zone.HAND)))
                    .isInstanceOf(GameActionException.class)
                    .hasMessage("Card is not playable");
        }

        @Test
        @DisplayName("Refuses a land outside a main phase")
        void refusesOutsideMainPhase() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;

            assertThat(refusal(land, Zone.HAND)).isEqualTo("Card is not playable");
        }

        @Test
        @DisplayName("Refuses a land while the stack isn't empty")
        void refusesWithNonemptyStack() {
            putSpellOnStack();

            assertThat(refusal(land, Zone.HAND)).isEqualTo("Card is not playable");
        }

        @Test
        @DisplayName("Lets a creature land with flash timing be played during combat with a spell on the stack")
        void creatureLandWithFlashTimingIgnoresMainPhaseAndStack() {
            Card arbor = creatureLand();
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            putSpellOnStack();
            when(castingPermissionService.mayPlayLandWithFlashTiming(gd, playerId, arbor)).thenReturn(true);

            assertThat(refusal(arbor, Zone.HAND)).isNull();
        }

        @Test
        @DisplayName("A creature land with flash timing still needs a land play and its player's turn")
        void creatureLandWithFlashTimingKeepsOtherRestrictions() {
            Card arbor = creatureLand();
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            lenient().when(castingPermissionService.mayPlayLandWithFlashTiming(gd, playerId, arbor)).thenReturn(true);
            when(castingPermissionService.canPlayLandDuringResolution(gd, playerId, arbor)).thenReturn(false);

            assertThat(refusal(arbor, Zone.HAND)).isEqualTo("Card is not playable");
        }

        @Test
        @DisplayName("A creature land without flash timing is still played only in a main phase")
        void creatureLandWithoutFlashTiming() {
            Card arbor = creatureLand();
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;

            assertThat(refusal(arbor, Zone.HAND)).isEqualTo("Card is not playable");
        }

        @Test
        @DisplayName("The land Word of Command makes its player play needs no main phase or empty stack")
        void wordOfCommandLandIgnoresTiming() {
            gd.currentStep = TurnStep.DECLARE_ATTACKERS;
            putSpellOnStack();
            gd.controlledCardPlay = ControlledCardPlay.choosing(UUID.randomUUID(), playerId).playing(land, null, 0);

            assertThat(refusal(land, Zone.HAND)).isNull();
        }
    }

    @Nested
    @DisplayName("Zones")
    class Zones {

        @Test
        @DisplayName("Refuses a land from the hand while playing lands from it is restricted")
        void refusesHandUnderRestriction() {
            when(castingPermissionService.isLandPlayFromHandRestricted(gd, playerId, true)).thenReturn(true);

            assertThat(refusal(land, Zone.HAND)).isEqualTo("Card is not playable");
        }

        @Test
        @DisplayName("Judges a land in another player's hand by the restrictions on playing from that hand")
        void judgesAnotherPlayersHandAsForeign() {
            UUID handOwnerId = UUID.randomUUID();
            when(castingPermissionService.isLandPlayFromHandRestricted(gd, playerId, false)).thenReturn(true);

            assertThat(legality.check(gd, new CastCandidate(playerId, land, Zone.HAND, handOwnerId)).orElseThrow()
                    .renderPublic())
                    .isEqualTo("Card is not playable");
        }

        @Test
        @DisplayName("Refuses a land whose name is forbidden")
        void refusesForbiddenName() {
            when(castingPermissionService.isLandPlayForbiddenByChosenName(gd, land)).thenReturn(true);

            assertThat(refusal(land, Zone.HAND)).isEqualTo("Card is not playable");
        }

        @Test
        @DisplayName("Refuses a graveyard land without a permission to play it from there")
        void refusesGraveyardLandWithoutPermission() {
            assertThat(refusal(land, Zone.GRAVEYARD)).isEqualTo("Card is not playable from graveyard");
        }

        @Test
        @DisplayName("Lets a graveyard land be played with a permission to play lands from graveyards")
        void playsGraveyardLandWithPermission() {
            when(castingPermissionService.canPlayLandFromGraveyard(gd, playerId, land)).thenReturn(true);

            assertThat(refusal(land, Zone.GRAVEYARD)).isNull();
        }

        @Test
        @DisplayName("Refuses a graveyard land while playing lands from graveyards is restricted")
        void refusesGraveyardLandUnderRestriction() {
            when(castingPermissionService.isLandPlayFromGraveyardRestricted(gd, playerId)).thenReturn(true);

            assertThat(refusal(land, Zone.GRAVEYARD)).isEqualTo("Card is not playable from graveyard");
        }

        @Test
        @DisplayName("Refuses an exiled land without a permission to play it, and names a timing refusal apart")
        void exileRefusals() {
            assertThat(refusal(land, Zone.EXILE)).isEqualTo("No permission to play this exiled card");

            when(castingPermissionService.exileLandPlayPermitted(gd, playerId, land)).thenReturn(true);
            gd.currentStep = TurnStep.END_STEP;

            assertThat(refusal(land, Zone.EXILE)).isEqualTo("Cannot play a land from exile now");
        }

        @Test
        @DisplayName("Lets a land outside the game be played only while it may be played from there")
        void outsideGame() {
            assertThat(refusal(land, Zone.OUTSIDE_GAME))
                    .isEqualTo("No permission to play this card from outside the game");

            gd.permitPlayFromOutsideGame("Test Source", null, playerId, List.of(land.getId()), false, false);

            assertThat(refusal(land, Zone.OUTSIDE_GAME)).isNull();
        }

        @Test
        @DisplayName("Refuses a library-top land that can't enter from a library, or that no permission lets be played")
        void libraryRefusals() {
            when(gameQueryService.isCardBlockedFromEnteringFromZone(gd, land, Zone.LIBRARY)).thenReturn(true);

            assertThat(refusal(land, Zone.LIBRARY))
                    .isEqualTo("Card is not playable: it cannot enter the battlefield from a library");

            when(gameQueryService.isCardBlockedFromEnteringFromZone(gd, land, Zone.LIBRARY)).thenReturn(false);

            assertThat(refusal(land, Zone.LIBRARY))
                    .isEqualTo("Card is not playable: no effect allowing play of lands from library top");

            when(castingPermissionService.hasLibraryTopLandPlayPermission(gd, playerId, land)).thenReturn(true);

            assertThat(refusal(land, Zone.LIBRARY)).isNull();
        }
    }

    @Nested
    @DisplayName("Mana cost")
    class ManaCostOfALand {

        @Test
        @DisplayName("Refuses a land with a mana cost its player can't pay, and the check throws not enough mana")
        void refusesUnaffordableCost() {
            land.setManaCost("{G}");

            assertThat(refusal(land, Zone.HAND)).isEqualTo("Not enough mana to play land");
            assertThatThrownBy(() -> legality.requirePlayable(gd, new CastCandidate(playerId, land, Zone.HAND)))
                    .isInstanceOf(NotEnoughManaException.class);
        }

        @Test
        @DisplayName("Lets a land with a mana cost be played when the pool asked about pays it")
        void playsAffordableCost() {
            land.setManaCost("{G}");
            ManaPool pool = new ManaPool();
            pool.add(ManaColor.GREEN, 1);

            when(castingPermissionService.exileLandPlayPermitted(gd, playerId, land)).thenReturn(true);

            assertThat(legality.check(gd, new CastCandidate(playerId, land, Zone.EXILE), pool)).isEmpty();
        }

        @Test
        @DisplayName("Lets an exiled land with a mana cost be played for nothing when it needn't be paid for")
        void playsFreeExileLandWithoutMana() {
            land.setManaCost("{G}");
            when(castingPermissionService.exileLandPlayPermitted(gd, playerId, land)).thenReturn(true);
            when(castingPermissionService.exileCastIsFree(gd, playerId, land.getId(), land)).thenReturn(true);

            assertThat(legality.check(gd, new CastCandidate(playerId, land, Zone.EXILE), new ManaPool())).isEmpty();
        }
    }

    @Test
    @DisplayName("Refuses a land that can't enter the battlefield from the zone it would be played from, judging the card there")
    void refusesLandThatCantEnterFromItsZone() {
        Card inExile = new Card();
        inExile.setName("Front Face");
        gd.addToExile(playerId, inExile);
        Card backFace = inExile.createRuntimeCopyWithFace(land);
        lenient().when(gameQueryService.isCardBlockedFromEnteringFromZone(gd, inExile, Zone.EXILE)).thenReturn(true);

        assertThat(legality.cantEnterFrom(gd, backFace, Zone.EXILE)).isTrue();
        assertThat(refusal(backFace, Zone.EXILE))
                .isEqualTo("Card is not playable: it cannot enter the battlefield from exile");
    }

    @Test
    @DisplayName("A library's top card played without paying its mana cost needs no mana")
    void freeLibraryPlayNeedsNoMana() {
        land.setManaCost("{G}");
        when(castingPermissionService.hasLibraryTopLandPlayPermission(gd, playerId, land)).thenReturn(true);
        when(castingPermissionService.hasLibraryTopCardFreePlayPermission(gd, playerId, land)).thenReturn(true);

        assertThat(refusal(land, Zone.LIBRARY)).isNull();
    }
}
