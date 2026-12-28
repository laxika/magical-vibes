package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.cards.a.AppealAuthority;
import com.github.laxika.magicalvibes.cards.b.BaithookAngler;
import com.github.laxika.magicalvibes.cards.b.BirgiGodOfStorytelling;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.c.CragcrownPathway;
import com.github.laxika.magicalvibes.cards.c.CrucibleOfWorlds;
import com.github.laxika.magicalvibes.cards.d.DogWalker;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GoringWarplow;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.ThinkTwice;
import com.github.laxika.magicalvibes.cards.w.Wish;
import com.github.laxika.magicalvibes.cards.y.YawgmothsWill;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PrototypeCast;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.networking.message.BeginCastRequest;
import com.github.laxika.magicalvibes.service.cast.CastOption.Face;
import com.github.laxika.magicalvibes.service.cast.CastStart.Source;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Every way {@link CastLegality#legalCasts} lists a card in a hand, in a graveyard, in exile, outside the game or on top
 * of a library is cast or played as listed by the {@link CastStart} made of it, finished with the choices it asks for;
 * and what a client's message names is read as such a start.
 */
@DisplayName("Beginning a cast or a land play as it is listed or as a client names it")
class CastStartTest extends BaseCardTest {

    private CastLegality castLegality;

    @BeforeEach
    void playerOnesMainPhase() {
        castLegality = GameTestEngineContext.get().getBean(CastLegality.class);
        harness.setHand(player1, List.of());
        mainPhase();
    }

    private void mainPhase() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
    }

    /** Puts {@code card} in {@code zone} where player one may cast or play it, with no mana left floating. */
    private void playableFrom(Zone zone, Card card) {
        switch (zone) {
            case HAND -> harness.setHand(player1, List.of(new GrizzlyBears(), card));
            case GRAVEYARD -> {
                harness.setGraveyard(player1, List.of(new Forest(), card));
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
    }

    private void resolve(Card sorcery, ManaColor color) {
        harness.setHand(player1, List.of(sorcery));
        harness.addMana(player1, color, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castSorcery(player1, 0);
        harness.passBothPriorities();
        mainPhase();
    }

    private CastOption option(Card card, Face face) {
        ManaPool pool = gd.playerManaPools.get(player1.getId());
        return Stream.concat(castLegality.legalCasts(gd, player1.getId(), pool).stream(),
                        castLegality.legalCasts(gd, player1.getId(), Zone.HAND, player1.getId(), pool, 0).stream())
                .filter(option -> option.cardId().equals(card.getId()) && option.face() == face)
                .findFirst().orElseThrow();
    }

    private Card characteristics(CastOption option) {
        if (option.zone() == Zone.HAND) {
            Card card = gd.playerHands.get(player1.getId()).get(option.index());
            return switch (option.face()) {
                case BACK, ADVENTURE -> card.getBackFaceCard();
                case PROTOTYPED -> PrototypeCast.prototypedCharacteristics(card);
                default -> card;
            };
        }
        return castLegality.characteristicsOf(gd, option).orElseThrow();
    }

    private void begin(CastOption option) {
        gs.beginCast(gd, player1, CastStart.of(option));
    }

    private void play(CastOption option) {
        assertThat(option.landPlay()).isTrue();
        begin(option);
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    private StackEntry castSpell(Card card) {
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getPhysicalCard().getId()).isEqualTo(card.getId()));
        return gd.stack.getFirst();
    }

    private int floating() {
        return gd.playerManaPools.get(player1.getId()).getTotal();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Zone.class, names = {"HAND", "GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("A modal double-faced card is cast as its front face when the front is chosen")
    void castsTheFrontFace(Zone zone) {
        Card birgi = new BirgiGodOfStorytelling();
        playableFrom(zone, birgi);
        harness.addMana(player1, ManaColor.RED, 5);

        CastOption front = option(birgi, Face.FRONT);
        assertThat(characteristics(front).getName()).isEqualTo("Birgi, God of Storytelling");
        begin(front);

        assertThat(castSpell(birgi).getCard().getName()).isEqualTo("Birgi, God of Storytelling");
        assertThat(floating()).isEqualTo(2);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Birgi, God of Storytelling");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Zone.class, names = {"HAND", "GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("A modal double-faced card is cast as its back face, for that face's cost, when the back is chosen")
    void castsTheBackFace(Zone zone) {
        Card birgi = new BirgiGodOfStorytelling();
        playableFrom(zone, birgi);
        harness.addMana(player1, ManaColor.RED, 5);

        CastOption back = option(birgi, Face.BACK);
        assertThat(characteristics(back).getName()).isEqualTo("Harnfel, Horn of Bounty");
        begin(back);

        castSpell(birgi);
        assertThat(floating()).isZero();
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Harnfel, Horn of Bounty");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Zone.class, names = {"HAND", "GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("A card with prototype is cast prototyped when that is chosen, whatever else is affordable")
    void castsPrototyped(Zone zone) {
        Card warplow = new GoringWarplow();
        playableFrom(zone, warplow);
        harness.addMana(player1, ManaColor.BLACK, 6);

        CastOption prototyped = option(warplow, Face.PROTOTYPED);
        assertThat(characteristics(prototyped).getPower()).isEqualTo(1);
        begin(prototyped);

        castSpell(warplow);
        assertThat(floating()).isEqualTo(4);
        harness.passBothPriorities();
        Permanent permanent = findPermanent(player1, "Goring Warplow");
        assertThat(gqs.getEffectivePower(gd, permanent)).isEqualTo(1);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Zone.class, names = {"HAND", "GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("A card with prototype is cast unprototyped, for its mana cost, when that is chosen")
    void castsUnprototyped(Zone zone) {
        Card warplow = new GoringWarplow();
        playableFrom(zone, warplow);
        harness.addMana(player1, ManaColor.BLACK, 6);

        begin(option(warplow, Face.FRONT));

        castSpell(warplow);
        assertThat(floating()).isZero();
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Zone.class, names = {"HAND", "GRAVEYARD", "EXILE", "LIBRARY"})
    @DisplayName("An adventurer card is cast as its Adventure when that is chosen, and asks its target")
    void castsTheAdventure(Zone zone) {
        Card giant = new BonecrusherGiant();
        playableFrom(zone, giant);
        harness.addMana(player1, ManaColor.RED, 3);

        CastOption adventure = option(giant, Face.ADVENTURE);
        assertThat(characteristics(adventure).getName()).isEqualTo("Stomp");
        begin(adventure);
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gd.stack).isEmpty();
        harness.handlePermanentChosen(player1, player2.getId());

        castSpell(giant);
        assertThat(floating()).isEqualTo(1);
        harness.passBothPriorities();
        harness.assertLife(player2, 18);
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Zone.class, names = {"HAND", "GRAVEYARD", "EXILE", "LIBRARY"})
    @DisplayName("An adventurer card is cast as the creature, without being asked, when the card itself is chosen")
    void castsTheAdventurerCard(Zone zone) {
        Card giant = new BonecrusherGiant();
        playableFrom(zone, giant);
        harness.addMana(player1, ManaColor.RED, 3);

        begin(option(giant, Face.FRONT));

        castSpell(giant);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Bonecrusher Giant");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Zone.class, names = {"HAND", "GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("A land is played")
    void playsALand(Zone zone) {
        Card forest = new Forest();
        playableFrom(zone, forest);

        play(option(forest, Face.FRONT));

        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        harness.assertOnBattlefield(player1, "Forest");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Zone.class, names = {"HAND", "GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("A modal double-faced land is played with the face chosen up")
    void playsTheBackFaceOfALand(Zone zone) {
        Card pathway = new CragcrownPathway();
        playableFrom(zone, pathway);

        CastOption back = option(pathway, Face.BACK);
        assertThat(characteristics(back).getName()).isEqualTo("Timbercrown Pathway");
        play(back);

        harness.assertOnBattlefield(player1, "Timbercrown Pathway");
    }

    @Test
    @DisplayName("A land is played from a graveyard through a permanent's permission")
    void playsALandThroughAPermanentsPermission() {
        harness.addToBattlefield(player1, new CrucibleOfWorlds());
        Card forest = new Forest();
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), forest));

        play(option(forest, Face.FRONT));

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("A card is cast from a graveyard for its flashback cost")
    void castsWithFlashback() {
        Card thinkTwice = new ThinkTwice();
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), thinkTwice));
        harness.addMana(player1, ManaColor.BLUE, 4);

        begin(option(thinkTwice, Face.FRONT));

        castSpell(thinkTwice);
        assertThat(floating()).isEqualTo(1);
    }

    @Test
    @DisplayName("A card with disturb is listed and cast with its back face's characteristics")
    void castsWithDisturb() {
        Card angler = new BaithookAngler();
        harness.setGraveyard(player1, List.of(angler));
        harness.addMana(player1, ManaColor.BLUE, 2);

        CastOption disturb = option(angler, Face.FRONT);
        assertThat(characteristics(disturb).getName()).isEqualTo("Hook-Haunt Drifter");
        begin(disturb);

        castSpell(angler);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Hook-Haunt Drifter");
    }

    @Test
    @DisplayName("An aftermath card is listed and cast from a graveyard as its aftermath half")
    void castsTheAftermathHalf() {
        Card appeal = new AppealAuthority();
        harness.setGraveyard(player1, List.of(appeal));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 2);

        CastOption aftermath = option(appeal, Face.FRONT);
        assertThat(characteristics(aftermath).getName()).isEqualTo("Authority");
        begin(aftermath);
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        castSpell(appeal);
        harness.passBothPriorities();
        assertThat(bears.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A listed card that has left its zone has no characteristics to cast")
    void aCardThatLeftHasNoCharacteristics() {
        Card thinkTwice = new ThinkTwice();
        harness.setGraveyard(player1, List.of(thinkTwice));
        harness.addMana(player1, ManaColor.BLUE, 3);
        CastOption flashback = option(thinkTwice, Face.FRONT);

        harness.setGraveyard(player1, List.of(new GrizzlyBears()));

        assertThat(castLegality.characteristicsOf(gd, flashback)).isEmpty();
    }

    @Test
    @DisplayName("A card's characteristics are asked only of a cast from another zone than a hand")
    void refusesHandCharacteristics() {
        Card bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 3);
        CastOption fromHand = option(bears, Face.FRONT);

        assertThatThrownBy(() -> castLegality.characteristicsOf(gd, fromHand))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A face-down cast listed by the engine is begun as it is listed, and pays {3}")
    void beginsAListedFaceDownCast() {
        Card walker = new DogWalker();
        playableFrom(Zone.EXILE, walker);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.getGameService().beginCast(gd, player1, CastStart.of(option(walker, Face.FACE_DOWN)));

        assertThat(gd.stack).singleElement().satisfies(entry -> assertThat(entry.isCastFaceDown()).isTrue());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A message casting a card face down names no Adventure, prototype or other alternative cost")
    void faceDownNamesNothingElse() {
        assertThat(CastStart.of(message(fields -> fields.faceDown = true)))
                .isEqualTo(new CastStart(new CastStart.Source.Hand(2, null), Face.FACE_DOWN,
                        HandAlternativeCost.PRINTED_ID, null, false));
        assertThat(CastStart.of(message(fields -> {
            fields.faceDown = true;
            fields.fromGraveyard = true;
        })).source()).isEqualTo(new CastStart.Source.Graveyard(2, false));
        for (Consumer<Message> other : List.<Consumer<Message>>of(fields -> fields.adventure = true,
                fields -> fields.prototyped = true, fields -> fields.alternateCost = true,
                fields -> fields.alternativeCostId = HandAlternativeCost.MANA_COST_ID)) {
            assertThatThrownBy(() -> CastStart.of(message(fields -> {
                fields.faceDown = true;
                other.accept(fields);
            }))).isInstanceOf(IllegalArgumentException.class);
        }
    }

    private static BeginCastRequest message(Consumer<Message> fields) {
        Message message = new Message();
        fields.accept(message);
        return new BeginCastRequest(2, message.handOwnerId, message.fromGraveyard, message.fromExileCardId,
                message.fromLibraryTop, message.libraryOwnerId, message.commandCardId, message.alternativeCostId,
                message.castPermissionId, message.flashback, message.adventure, message.grantedAdventure,
                message.alternateCost, message.prototyped, message.faceDown);
    }

    private static final class Message {
        private UUID handOwnerId;
        private Boolean fromGraveyard;
        private UUID fromExileCardId;
        private Boolean fromLibraryTop;
        private UUID libraryOwnerId;
        private UUID commandCardId;
        private String alternativeCostId;
        private String castPermissionId;
        private Boolean flashback;
        private Boolean adventure;
        private Boolean grantedAdventure;
        private Boolean alternateCost;
        private Boolean prototyped;
        private Boolean faceDown;
    }

    @Test
    @DisplayName("A client's message names one zone, and the card there")
    void messageNamesTheZone() {
        UUID id = UUID.randomUUID();

        assertThat(CastStart.of(BeginCastRequest.fromHand(2))).isEqualTo(CastStart.fromHand(2));
        assertThat(CastStart.of(message(m -> m.handOwnerId = id)).source()).isEqualTo(new Source.Hand(2, id));
        assertThat(CastStart.of(message(m -> m.commandCardId = id))).isEqualTo(CastStart.fromCommandZone(id));
        assertThat(CastStart.of(message(m -> m.fromExileCardId = id))).isEqualTo(CastStart.fromExile(id));
        assertThat(CastStart.of(message(m -> {
            m.fromLibraryTop = true;
            m.libraryOwnerId = id;
        })).source()).isEqualTo(new Source.LibraryTop(id));
        assertThat(CastStart.of(message(m -> m.flashback = true))).isEqualTo(CastStart.fromGraveyard(2));
    }

    @Test
    @DisplayName("A graveyard card a client names no way to cast is played as a land")
    void messageFromTheGraveyard() {
        assertThat(CastStart.of(message(m -> m.fromGraveyard = true)).source())
                .isEqualTo(new Source.Graveyard(2, true));
        assertThat(CastStart.of(message(m -> {
            m.fromGraveyard = true;
            m.adventure = true;
        }))).isEqualTo(CastStart.fromGraveyard(2).as(Face.ADVENTURE));
        assertThat(CastStart.of(message(m -> {
            m.fromGraveyard = true;
            m.alternativeCostId = HandAlternativeCost.Source.GRANTED_DISCARD.id();
        })).source()).isEqualTo(new Source.Graveyard(2, false));
    }

    @Test
    @DisplayName("A client's message names the face and the cost, or leaves the face to be asked")
    void messageNamesTheWay() {
        assertThat(CastStart.of(message(m -> { })).face()).isNull();
        assertThat(CastStart.of(message(m -> m.prototyped = false)).face()).isEqualTo(Face.FRONT);
        assertThat(CastStart.of(message(m -> m.prototyped = true)).face()).isEqualTo(Face.PROTOTYPED);
        assertThat(CastStart.of(message(m -> m.adventure = true)).face()).isEqualTo(Face.ADVENTURE);
        assertThat(CastStart.of(message(m -> {
            m.adventure = true;
            m.grantedAdventure = true;
        })).face()).isEqualTo(Face.SECOND_ADVENTURE);
        assertThat(CastStart.of(message(m -> m.alternativeCostId = "printed")).alternativeCostId())
                .isEqualTo("printed");
        assertThat(CastStart.of(message(m -> m.alternateCost = true)).forcesAlternativeCost()).isTrue();
    }

    private static void assertRefused(Consumer<Message> fields) {
        assertThatThrownBy(() -> CastStart.of(message(fields))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("A message that names two zones or two faces is refused")
    void refusesContradictions() {
        UUID id = UUID.randomUUID();
        assertRefused(m -> {
            m.handOwnerId = id;
            m.fromLibraryTop = true;
        });
        assertRefused(m -> {
            m.commandCardId = id;
            m.flashback = true;
        });
        assertRefused(m -> {
            m.fromExileCardId = id;
            m.fromGraveyard = true;
        });
        assertRefused(m -> {
            m.adventure = true;
            m.prototyped = true;
        });
        assertRefused(m -> m.grantedAdventure = true);
        assertRefused(m -> {
            m.fromExileCardId = id;
            m.adventure = true;
            m.grantedAdventure = true;
        });
    }

    @Test
    @DisplayName("A permission or a cost named for a card that can't use it is refused, not ignored")
    void refusesAWayTheZoneDoesNotHave() {
        assertRefused(m -> m.castPermissionId = "flashback");
        assertRefused(m -> {
            m.fromGraveyard = true;
            m.castPermissionId = "flashback";
        });
        assertRefused(m -> {
            m.fromGraveyard = true;
            m.alternativeCostId = "printed";
        });
        assertRefused(m -> {
            m.flashback = true;
            m.alternateCost = true;
        });
        assertRefused(m -> {
            m.fromExileCardId = UUID.randomUUID();
            m.adventure = true;
            m.alternateCost = true;
        });
    }

    @Test
    @DisplayName("A player controlling another plays the land at an index of that player's graveyard")
    void readsTheControlledPlayersGraveyard() {
        harness.addToBattlefield(player1, new CrucibleOfWorlds());
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Forest()));
        harness.setGraveyard(player2, List.of());
        gd.controlPlayer("Test", null, player2.getId(), player1.getId(), Duration.PERMANENT, false);

        gs.beginCast(gd, player2, CastStart.of(option(gd.playerGraveyards.get(player1.getId()).get(1), Face.FRONT)));

        harness.assertOnBattlefield(player1, "Forest");
        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
    }
}
