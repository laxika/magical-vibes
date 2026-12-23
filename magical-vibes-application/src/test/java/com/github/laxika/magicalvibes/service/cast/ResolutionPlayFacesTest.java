package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.model.AdventureCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResolutionPlayFacesTest {

    @Mock private CastingPermissionService castingPermissionService;
    @Mock private GameQueryService gameQueryService;
    @Mock private InteractionHandlerRegistry interactionHandlerRegistry;

    @InjectMocks private ResolutionPlayFaces faces;

    private final Player player = new Player(UUID.randomUUID(), "Alice");
    private GameData gd;

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test", player.getId(), "Alice");
        lenient().when(castingPermissionService.canPlayLandDuringResolution(eq(gd), eq(player.getId()), any()))
                .thenReturn(true);
    }

    private static Card card(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }

    private static Card modal(Card front, Card back) {
        front.setBackFaceCard(back);
        front.setModalDoubleFaced(true);
        return front;
    }

    private Card choose(Card card, boolean spellPlayable) {
        PendingMayAbility offer = new PendingMayAbility(card, player.getId(), List.of(),
                com.github.laxika.magicalvibes.model.text.GameText.plain("Play it?"));
        return faces.choose(gd, player, offer, card, Zone.LIBRARY, face -> spellPlayable);
    }

    @Test
    @DisplayName("A single-faced land is played without asking")
    void singleFacedLandIsNotAsked() {
        Card land = card("Forest", CardType.LAND);

        assertThat(choose(land, false)).isSameAs(land);
        verify(interactionHandlerRegistry, never()).begin(any(), any());
    }

    @Test
    @DisplayName("Two playable land faces are asked for, and the answer is the face played")
    void twoLandFacesAreAsked() {
        Card back = card("Back", CardType.LAND);
        Card land = modal(card("Front", CardType.LAND), back);

        assertThat(choose(land, false)).isNull();
        ArgumentCaptor<PendingInteraction> question = ArgumentCaptor.forClass(PendingInteraction.class);
        verify(interactionHandlerRegistry).begin(eq(gd), question.capture());
        assertThat(((PendingInteraction.ColorChoice) question.getValue()).keys())
                .containsExactly("Play Front", "Play Back");

        gd.resolutionPlayFace = SpellFace.BACK_FACE;
        assertThat(choose(land, false)).isSameAs(back);
        gd.resolutionPlayFace = SpellFace.CARD;
        assertThat(choose(land, false)).isSameAs(land);
    }

    @Test
    @DisplayName("A spell that can't be cast is played as its land back face without asking")
    void uncastableSpellIsPlayedAsItsLand() {
        Card back = card("Back", CardType.LAND);

        assertThat(choose(modal(card("Front", CardType.CREATURE), back), false)).isSameAs(back);
    }

    @Test
    @DisplayName("Only the land face that may be played now is considered, each face judged by itself")
    void facesAreJudgedApart() {
        Card front = card("Front", CardType.LAND);
        when(castingPermissionService.canPlayLandDuringResolution(eq(gd), eq(player.getId()),
                argThat(face -> face != null && face.getName().equals("Back")))).thenReturn(false);

        assertThat(choose(modal(front, card("Back", CardType.LAND)), false)).isSameAs(front);
    }

    @Test
    @DisplayName("The land back of a card that isn't modal double-faced, and a card barred from entering, can't be played")
    void otherBackFacesAndBarredCardsAreNotPlayable() {
        Card transforming = card("Front", CardType.ENCHANTMENT);
        transforming.setBackFaceCard(card("Back", CardType.LAND));
        assertThat(faces.playableAsLand(gd, player.getId(), transforming, Zone.LIBRARY)).isFalse();

        Card land = card("Forest", CardType.LAND);
        assertThat(faces.playableAsLand(gd, player.getId(), land, Zone.LIBRARY)).isTrue();
        when(gameQueryService.isCardBlockedFromEnteringFromZone(gd, land, Zone.LIBRARY)).thenReturn(true);
        assertThat(faces.playableAsLand(gd, player.getId(), land, Zone.LIBRARY)).isFalse();
    }

    @Test
    @DisplayName("A land card with an Adventure is played as the land or cast as the Adventure, if that can be cast")
    void landWithAnAdventureCanBeCastAsTheAdventure() {
        Card adventure = card("Adventure", CardType.SORCERY);
        Card land = card("Town", CardType.LAND);
        land.setBackFaceCard(adventure);
        land.addCastingOption(new AdventureCast("{2}{B}"));

        assertThat(choose(land, false)).isSameAs(land);
        assertThat(choose(land, true)).isNull();
        gd.resolutionPlayFace = SpellFace.ADVENTURE;
        assertThat(choose(land, true)).isSameAs(adventure);
        gd.resolutionPlayFace = null;
        when(castingPermissionService.canPlayLandDuringResolution(any(), any(), any())).thenReturn(false);
        assertThat(choose(land, true)).isSameAs(adventure);
    }
}
