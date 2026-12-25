package com.github.laxika.magicalvibes.service;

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
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.service.cast.CastLegality;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.cast.CastOption.Face;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Every way {@link CastLegality#legalCasts} lists a card in a graveyard, in exile, outside the game or on top of a
 * library is cast or played as listed by the request {@link CastOptionRequests} makes for it: the cast is begun step
 * by step and finished with the choices it asks for.
 */
@DisplayName("A listed way to cast or play a card is made as it is listed")
class CastOptionRequestsTest extends BaseCardTest {

    private CastLegality castLegality;
    private PlayCardRequestDispatchService dispatch;

    @BeforeEach
    void playerOnesMainPhase() {
        castLegality = GameTestEngineContext.get().getBean(CastLegality.class);
        dispatch = new PlayCardRequestDispatchService(gs);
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
        return castLegality.legalCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())).stream()
                .filter(option -> option.cardId().equals(card.getId()) && option.face() == face)
                .findFirst().orElseThrow();
    }

    private Card characteristics(CastOption option) {
        return castLegality.characteristicsOf(gd, option).orElseThrow();
    }

    private void begin(CastOption option) {
        dispatch.dispatchStepwise(gd, player1, CastOptionRequests.of(option));
    }

    private void play(CastOption option) {
        assertThat(option.landPlay()).isTrue();
        dispatch.dispatch(gd, player1, CastOptionRequests.of(option));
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
    @EnumSource(value = Zone.class, names = {"GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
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
    @EnumSource(value = Zone.class, names = {"GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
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
    @EnumSource(value = Zone.class, names = {"GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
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
    @EnumSource(value = Zone.class, names = {"GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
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
    @EnumSource(value = Zone.class, names = {"GRAVEYARD", "EXILE", "LIBRARY"})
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
    @EnumSource(value = Zone.class, names = {"GRAVEYARD", "EXILE", "LIBRARY"})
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
    @EnumSource(value = Zone.class, names = {"GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
    @DisplayName("A land is played")
    void playsALand(Zone zone) {
        Card forest = new Forest();
        playableFrom(zone, forest);

        play(option(forest, Face.FRONT));

        assertThat(gd.landsPlayedThisTurn(player1.getId())).isEqualTo(1);
        harness.assertOnBattlefield(player1, "Forest");
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(value = Zone.class, names = {"GRAVEYARD", "EXILE", "OUTSIDE_GAME", "LIBRARY"})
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
    @DisplayName("A card in hand and a card cast face down have no such request")
    void refusesHandsAndFaceDownCasts() {
        Card bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        Card walker = new DogWalker();
        playableFrom(Zone.EXILE, walker);
        harness.addMana(player1, ManaColor.GREEN, 3);

        CastOption fromHand = option(bears, Face.FRONT);
        CastOption faceDown = option(walker, Face.FACE_DOWN);

        assertThatThrownBy(() -> CastOptionRequests.of(fromHand)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> castLegality.characteristicsOf(gd, fromHand))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CastOptionRequests.of(faceDown)).isInstanceOf(IllegalArgumentException.class);
    }
}
