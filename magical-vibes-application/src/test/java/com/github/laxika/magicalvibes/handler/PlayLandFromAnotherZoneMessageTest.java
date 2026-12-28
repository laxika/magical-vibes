package com.github.laxika.magicalvibes.handler;

import com.github.laxika.magicalvibes.cards.b.BrightclimbPathway;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.w.Wish;
import com.github.laxika.magicalvibes.cards.y.YawgmothsWill;
import com.github.laxika.magicalvibes.cards.z.ZoeticCavern;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;
import com.github.laxika.magicalvibes.networking.message.ErrorMessage;
import com.github.laxika.magicalvibes.networking.message.GameStateMessage;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.isA;
import static org.mockito.Mockito.verify;

/**
 * A card in exile, outside the game, on top of a library or in a graveyard that an effect lets its player play is
 * played as any of its land faces, each offered when it is possible (CR 712.9).
 */
@CardUsed({BrightclimbPathway.class, Forest.class, FutureSight.class, KazanduMammoth.class, Wish.class,
        YawgmothsWill.class, ZoeticCavern.class})
@DisplayName("Playing a land from exile, a library or a graveyard with the message that begins a cast")
class PlayLandFromAnotherZoneMessageTest extends BeginCastMessageTestBase {

    /** The spells player one cast to make the card playable. */
    private int spellsCast;

    /** Puts {@code card} in {@code zone}, where player one may play it. */
    private void playableFrom(Zone zone, Card card) {
        harness.setHand(player1, List.of());
        switch (zone) {
            case GRAVEYARD -> {
                harness.setGraveyard(player1, List.of(card));
                resolve(new YawgmothsWill(), ManaColor.BLACK);
            }
            case EXILE -> {
                gd.addToExile(player1.getId(), card);
                gd.grantExilePlayPermission(card.getId(), new ExilePlayPermissionEffect(player1.getId()), null,
                        player1.getId(), Duration.PERMANENT);
            }
            case OUTSIDE_GAME -> {
                gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(card)));
                resolve(new Wish(), ManaColor.RED);
            }
            case LIBRARY -> {
                harness.addToBattlefield(player1, new FutureSight());
                harness.setLibrary(player1, List.of(card, new Forest()));
            }
            default -> throw new IllegalArgumentException(zone.name());
        }
        spellsCast = gd.getSpellsCastThisTurnCount(player1.getId());
    }

    private void resolve(Card sorcery, ManaColor color) {
        harness.setHand(player1, List.of(sorcery));
        harness.addMana(player1, color, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        mainPhaseOf(player1);
    }

    /** What the client sends for a click on {@code card} in {@code zone}, face down when {@code faceDown}. */
    private static BeginCastRequest request(Zone zone, Card card, String alternativeCostId, Boolean faceDown) {
        boolean exile = zone == Zone.EXILE || zone == Zone.OUTSIDE_GAME;
        boolean graveyard = zone == Zone.GRAVEYARD;
        boolean cast = Boolean.TRUE.equals(faceDown);
        return new BeginCastRequest(0, null, graveyard && !cast ? true : null, exile ? card.getId() : null,
                zone == Zone.LIBRARY ? true : null, null, null, alternativeCostId, null, graveyard && cast ? true : null,
                null, null, null, null, faceDown);
    }

    private void click(Zone zone, Card card) throws Exception {
        begin(player1, request(zone, card, null, null));
    }

    private void useLandPlay() {
        harness.setHand(player1, List.of(new Forest()));
        harness.playLand(player1, 0);
    }

    /** Whether the published state offers the card in {@code zone}, which is played from there as a land. */
    private boolean offered(Zone zone) {
        GameStateMessage state = harness.publishedGameState(player1);
        return switch (zone) {
            case GRAVEYARD -> state.playableGraveyardLandIndices().contains(0);
            case LIBRARY -> !state.playableLibraryTopCards().isEmpty();
            default -> !state.playableExileCards().isEmpty();
        };
    }

    @ParameterizedTest
    @EnumSource(value = Zone.class, names = {"EXILE", "OUTSIDE_GAME", "LIBRARY", "GRAVEYARD"})
    @DisplayName("A modal double-faced land asks which face is played and plays the back face")
    void bothFacesAreLands(Zone zone) throws Exception {
        BrightclimbPathway pathway = new BrightclimbPathway();
        playableFrom(zone, pathway);
        assertThat(offered(zone)).isTrue();

        click(zone, pathway);

        assertThat(harness.optionLabels(player1)).containsExactly("Play Brightclimb Pathway", "Play Grimclimb Pathway");
        harness.handleListChoice(player1, "Play Grimclimb Pathway");
        assertPlayed("Grimclimb Pathway");
    }

    @ParameterizedTest
    @EnumSource(value = Zone.class, names = {"EXILE", "OUTSIDE_GAME", "LIBRARY", "GRAVEYARD"})
    @DisplayName("A modal double-faced land plays its front face when that is chosen")
    void frontLandFace(Zone zone) throws Exception {
        BrightclimbPathway pathway = new BrightclimbPathway();
        playableFrom(zone, pathway);

        click(zone, pathway);
        harness.handleListChoice(player1, "Play Brightclimb Pathway");

        assertPlayed("Brightclimb Pathway");
    }

    @ParameterizedTest
    @EnumSource(value = Zone.class, names = {"EXILE", "OUTSIDE_GAME", "LIBRARY", "GRAVEYARD"})
    @DisplayName("Only the land on the back of a creature card it can't pay for is left, so it is played unasked")
    void unaffordableSpellLeavesTheLand(Zone zone) throws Exception {
        KazanduMammoth mammoth = new KazanduMammoth();
        playableFrom(zone, mammoth);
        assertThat(offered(zone)).isTrue();

        click(zone, mammoth);

        assertPlayed("Kazandu Valley");
    }

    @ParameterizedTest
    @EnumSource(value = Zone.class, names = {"EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("A creature card with a land on its back asks whether it is cast or played, and plays the land")
    void spellOrLandPlaysTheLand(Zone zone) throws Exception {
        KazanduMammoth mammoth = new KazanduMammoth();
        playableFrom(zone, mammoth);
        harness.addMana(player1, ManaColor.GREEN, 3);

        click(zone, mammoth);

        assertThat(harness.optionLabels(player1)).containsExactly("Cast Kazandu Mammoth", "Play Kazandu Valley");
        harness.handleListChoice(player1, "Play Kazandu Valley");
        assertPlayed("Kazandu Valley");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isEqualTo(3);
    }

    @ParameterizedTest
    @EnumSource(value = Zone.class, names = {"EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("A creature card with a land on its back is cast when that is chosen, and its mana is asked for")
    void spellOrLandCastsTheSpell(Zone zone) throws Exception {
        KazanduMammoth mammoth = new KazanduMammoth();
        playableFrom(zone, mammoth);
        harness.addMana(player1, ManaColor.GREEN, 3);

        begin(player1, request(zone, mammoth, HandAlternativeCost.MANA_COST_ID, null));
        harness.handleListChoice(player1, "Cast Kazandu Mammoth");

        assertNoError();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Kazandu Mammoth"));
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
        assertThat(gd.announcedAlternativeCostId).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = Zone.class, names = {"EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("Only the spell is left once the turn's land play is used up, so it is cast unasked")
    void usedLandPlayLeavesTheSpell(Zone zone) throws Exception {
        KazanduMammoth mammoth = new KazanduMammoth();
        playableFrom(zone, mammoth);
        useLandPlay();
        harness.addMana(player1, ManaColor.GREEN, 3);
        assertThat(offered(zone)).isTrue();

        click(zone, mammoth);

        assertNoError();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Kazandu Mammoth"));
    }

    @ParameterizedTest
    @EnumSource(value = Zone.class, names = {"EXILE", "OUTSIDE_GAME", "LIBRARY", "GRAVEYARD"})
    @DisplayName("A land isn't offered once the turn's land play is used up, and playing it is refused")
    void usedLandPlayRefusesTheLand(Zone zone) throws Exception {
        BrightclimbPathway pathway = new BrightclimbPathway();
        playableFrom(zone, pathway);
        useLandPlay();
        assertThat(offered(zone)).isFalse();

        click(zone, pathway);

        verify(connection).sendMessage(isA(ErrorMessage.class));
        harness.assertNotOnBattlefield(player1, "Brightclimb Pathway");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = Zone.class, names = {"EXILE", "OUTSIDE_GAME", "LIBRARY", "GRAVEYARD"})
    @DisplayName("Giving up the choice of a face leaves the card where it is, its land play unused")
    void givingUpTheFace(Zone zone) throws Exception {
        BrightclimbPathway pathway = new BrightclimbPathway();
        playableFrom(zone, pathway);

        click(zone, pathway);
        harness.getGameService().cancelCast(gd, player1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
        assertThat(offered(zone)).isTrue();
    }

    @ParameterizedTest
    @EnumSource(value = Zone.class, names = {"EXILE", "OUTSIDE_GAME", "LIBRARY", "GRAVEYARD"})
    @DisplayName("A land with morph is cast face down when its message says so, and isn't a land play")
    void landWithMorphIsCastFaceDown(Zone zone) throws Exception {
        ZoeticCavern cavern = new ZoeticCavern();
        playableFrom(zone, cavern);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        begin(player1, request(zone, cavern, null, true));

        assertNoError();
        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isCastFaceDown()).isTrue());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isZero();
    }

    @ParameterizedTest
    @EnumSource(value = Zone.class, names = {"EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("A land with morph lists each way it can be used now, and no other")
    void landWithMorphListsItsUses(Zone zone) {
        playableFrom(zone, new ZoeticCavern());
        assertThat(view(zone).landOnlyFaceDown()).isFalse();
        assertThat(view(zone).hasAlternateCastingCost()).isFalse();

        harness.addMana(player1, ManaColor.COLORLESS, 3);
        assertThat(view(zone).landOnlyFaceDown()).isFalse();
        assertThat(view(zone).hasAlternateCastingCost()).isTrue();

        useLandPlay();
        assertThat(view(zone).landOnlyFaceDown()).isTrue();
        assertThat(view(zone).hasAlternateCastingCost()).isTrue();
    }

    private CardView view(Zone zone) {
        GameStateMessage state = harness.publishedGameState(player1);
        return (zone == Zone.LIBRARY ? state.playableLibraryTopCards() : state.playableExileCards()).getFirst();
    }

    private void assertPlayed(String name) throws Exception {
        assertNoError();
        harness.assertOnBattlefield(player1, name);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.getSpellsCastThisTurnCount(player1.getId())).isEqualTo(spellsCast);
    }
}
