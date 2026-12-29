package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.LandPlay;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.LandPlayLegality;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LandPlayServiceTest {

    @Mock private GameQueryService gameQueryService;
    @Mock private CastingPermissionService castingPermissionService;
    @Mock private LandPlayLegality landPlayLegality;
    @Mock private GameActionAvailabilityService actionAvailabilityService;
    @Mock private ManaSpendRules manaSpendRules;
    @Mock private PlayPermissionUse playPermissionUse;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private TurnProgressionService turnProgressionService;
    @Mock private GameLogService gameLogService;
    @InjectMocks private LandPlayService service;

    private final Player alice = new Player(UUID.randomUUID(), "Alice");
    private final Player bob = new Player(UUID.randomUUID(), "Bob");
    private GameData gd;
    private Card land;

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test", alice.getId(), "Alice");
        gd.status = GameStatus.RUNNING;
        for (Player player : List.of(alice, bob)) {
            gd.playerIdToName.put(player.getId(), player.getUsername());
            gd.playerDecks.put(player.getId(), new ArrayList<>());
            gd.playerGraveyards.put(player.getId(), new ArrayList<>());
            gd.playerManaPools.put(player.getId(), new ManaPool());
        }
        land = land("Test Land");
    }

    private static Card land(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        return card;
    }

    private void allowDuringResolution() {
        when(castingPermissionService.canPlayLandForMadness(eq(gd), eq(alice.getId()), any())).thenReturn(true);
    }

    private Permanent enteredAs(LandPlay play) {
        ArgumentCaptor<Permanent> entered = ArgumentCaptor.forClass(Permanent.class);
        verify(battlefieldEntryService).putLandOntoBattlefield(eq(gd), entered.capture(), eq(play));
        return entered.getValue();
    }

    @Test
    @DisplayName("A land from another player's library top leaves that library and passes priority on")
    void landFromAnotherPlayersLibrary() {
        Card own = land("Own Land");
        gd.playerDecks.get(alice.getId()).add(own);
        gd.playerDecks.get(bob.getId()).add(land);

        service.playFromLibraryTop(gd, alice, bob.getId(), land, 0);

        assertThat(gd.playerDecks.get(bob.getId())).isEmpty();
        assertThat(gd.playerDecks.get(alice.getId())).containsExactly(own);
        assertThat(enteredAs(LandPlay.from(alice.getId(), Zone.LIBRARY)).getOriginalCard()).isSameAs(land);
        verify(turnProgressionService).resolveAutoPass(gd);
    }

    @Test
    @DisplayName("A free play from the library's top pays no mana cost and uses up no once-each-turn permission")
    void freeLibraryPlayPaysNothing() {
        land.setManaCost("{G}");
        gd.playerDecks.get(alice.getId()).add(land);
        when(castingPermissionService.hasLibraryTopCardFreePlayPermission(gd, alice.getId(), land)).thenReturn(true);

        service.playFromLibraryTop(gd, alice, alice.getId(), land, 0);

        verify(landPlayLegality, never()).canPayPlayCost(any(), any(), any(), any());
        verify(castingPermissionService, never()).markOncePerTurnTopLibraryLandPermissionUsed(any(), any(), any());
        enteredAs(LandPlay.from(alice.getId(), Zone.LIBRARY));
    }

    @Test
    @DisplayName("A resolving effect plays a land from the library without passing priority on")
    void resolvingPlayFromLibrary() {
        gd.playerDecks.get(alice.getId()).add(land);
        allowDuringResolution();

        assertThat(service.playDuringResolution(gd, alice, land.getId(), land, Zone.LIBRARY, false)).isTrue();

        assertThat(gd.playerDecks.get(alice.getId())).isEmpty();
        enteredAs(LandPlay.from(alice.getId(), Zone.LIBRARY));
        verify(battlefieldEntryService).processLandETBEffects(gd, alice.getId(), land);
        verifyNoInteractions(turnProgressionService);
    }

    @Test
    @DisplayName("A resolving effect plays a land from a graveyard with the face chosen for it up")
    void resolvingPlayFromGraveyard() {
        Card back = land("Back Land");
        when(gameQueryService.findCardInGraveyardById(gd, land.getId())).thenReturn(land);
        allowDuringResolution();

        assertThat(service.playDuringResolution(gd, alice, land.getId(), back, Zone.GRAVEYARD, false)).isTrue();

        verify(permanentRemovalService).removeCardFromGraveyardById(gd, land.getId());
        Permanent entered = enteredAs(LandPlay.from(alice.getId(), Zone.GRAVEYARD));
        assertThat(entered.getCard()).isSameAs(back);
        assertThat(entered.getOriginalCard()).isSameAs(land);
    }

    @Test
    @DisplayName("A resolving effect plays a land from exile without using up another effect's permission")
    void resolvingPlayFromExile() {
        UUID exiledWith = UUID.randomUUID();
        gd.addToExile(alice.getId(), land, exiledWith);
        allowDuringResolution();

        assertThat(service.playDuringResolution(gd, alice, land.getId(), land, Zone.EXILE, false)).isTrue();

        assertThat(gd.findExiledCard(land.getId())).isNull();
        verifyNoInteractions(playPermissionUse);
        assertThat(enteredAs(new LandPlay(alice.getId(), Zone.EXILE, exiledWith, null, false)).isEnteredFromExile())
                .isTrue();
    }

    @Test
    @DisplayName("A land whose mana cost must be paid and can't be stays where it is")
    void unpayableResolvingPlayIsNotMade() {
        gd.addToExile(alice.getId(), land);
        allowDuringResolution();

        assertThat(service.playDuringResolution(gd, alice, land.getId(), land, Zone.EXILE, true)).isFalse();

        assertThat(gd.findExiledCard(land.getId())).isNotNull();
        verifyNoInteractions(battlefieldEntryService);
    }

    @Test
    @DisplayName("A land that may not be played, or can't enter from its zone, stays where it is")
    void forbiddenResolvingPlayIsNotMade() {
        gd.addToExile(alice.getId(), land);

        assertThat(service.playDuringResolution(gd, alice, land.getId(), land, Zone.EXILE, false)).isFalse();

        allowDuringResolution();
        when(landPlayLegality.cantEnterFrom(gd, land, Zone.EXILE)).thenReturn(true);
        assertThat(service.playDuringResolution(gd, alice, land.getId(), land, Zone.EXILE, false)).isFalse();
        assertThat(gd.findExiledCard(land.getId())).isNotNull();
        verifyNoInteractions(battlefieldEntryService);
    }
}
