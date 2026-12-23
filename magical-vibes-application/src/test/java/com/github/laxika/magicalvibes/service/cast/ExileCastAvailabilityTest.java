package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.d.DefiantStand;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.d.DjinnOfFoolsFall;
import com.github.laxika.magicalvibes.cards.d.DogWalker;
import com.github.laxika.magicalvibes.cards.d.DoomBlade;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.o.OakshadeStalker;
import com.github.laxika.magicalvibes.cards.s.SavannahLions;
import com.github.laxika.magicalvibes.cards.t.TalarasBattalion;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.v.VeneratedLoxodon;
import com.github.laxika.magicalvibes.cards.z.ZoeticCavern;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * The casts from exile {@link CastLegality#exileCasts} lists, and the exile cards the client is offered from them:
 * each is judged as the cast from exile judges it, with its targets (CR 601.2c), the colors convoke can pay, its own
 * timing restriction and cast condition, the "as though it had flash" surcharge and a plotted card's turn and timing
 * (CR 702.170d).
 */
class ExileCastAvailabilityTest extends BaseCardTest {

    private CastLegality castLegality;

    @BeforeEach
    void setUpMainPhase() {
        castLegality = GameTestEngineContext.get().getBean(CastLegality.class);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player1, List.of());
    }

    @Test
    @DisplayName("Lists a castable exiled card under the permission that lets it be cast from exile")
    void listsACastableCardUnderItsSourcePermission() {
        Card bears = exileWithPlayPermission(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThat(castLegality.exileCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())))
                .singleElement()
                .satisfies(option -> {
                    assertThat(option.cardId()).isEqualTo(bears.getId());
                    assertThat(option.zone()).isEqualTo(Zone.EXILE);
                    assertThat(option.face()).isEqualTo(CastOption.Face.FRONT);
                    assertThat(option.route()).isEqualTo(CastOption.Route.SOURCE_PERMISSION);
                    assertThat(option.landPlay()).isFalse();
                });
        assertThat(playableExileNames()).containsExactly("Grizzly Bears");
    }

    @Test
    @DisplayName("Lists an exiled land a permission lets be played as a land play, and an adventurer card with its Adventure")
    void listsLandPlaysAndAdventures() {
        Card forest = exileWithPlayPermission(player1, new Forest());
        Card giant = exileWithPlayPermission(player1, new BonecrusherGiant());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.addMana(player1, ManaColor.RED, 3);

        assertThat(castLegality.exileCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())))
                .extracting(CastOption::cardId, CastOption::face, CastOption::landPlay)
                .containsExactly(
                        tuple(forest.getId(), CastOption.Face.FRONT, true),
                        tuple(giant.getId(), CastOption.Face.FRONT, false),
                        tuple(giant.getId(), CastOption.Face.ADVENTURE, false));
        assertThat(harness.publishedGameState(player1).playableExileCards())
                .extracting(CardView::name, CardView::castAsAdventure)
                .containsExactly(tuple("Forest", false), tuple("Bonecrusher Giant", false),
                        tuple("Stomp", true));
    }

    @Test
    @DisplayName("Lists a disguise card cast face down from exile for {3} when only that is affordable, and casts it")
    void listsAFaceDownCast() {
        Card walker = exileWithPlayPermission(player1, new DogWalker());
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThat(castLegality.exileCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())))
                .extracting(CastOption::face)
                .containsExactly(CastOption.Face.FACE_DOWN);
        assertThat(playableExileNames()).containsExactly("Dog Walker");

        gs.playCardFromExile(gd, player1, CastRequest.forCard(walker.getId()).castFaceDown(true).build());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .satisfies(permanent -> assertThat(permanent.isFaceDown()).isTrue());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A permission to cast only nonland spells lets a morph land be cast face down but not played")
    void morphLandIsCastFaceDownNotPlayed() {
        Card cavern = new ZoeticCavern();
        gd.addToExile(player1.getId(), cavern);
        gd.grantExilePlayPermission(cavern.getId(), new ExilePlayPermissionEffect(player1.getId())
                .withSpellFilter(new CardNotPredicate(new CardTypePredicate(CardType.LAND))), null, player1.getId(),
                Duration.PERMANENT);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThat(castLegality.exileCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())))
                .extracting(CastOption::face, CastOption::landPlay)
                .containsExactly(tuple(CastOption.Face.FACE_DOWN, false));
        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1, CastRequest.forCard(cavern.getId()).build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A permission to cast a card without paying its mana cost doesn't let it be cast face down")
    void freePermissionAllowsNoFaceDownCast() {
        Card walker = new DogWalker();
        gd.addToExile(player1.getId(), walker);
        gd.grantExilePlayPermission(walker.getId(), new ExilePlayPermissionEffect(player1.getId())
                .withWithoutPayingManaCost(true), null, player1.getId(), Duration.PERMANENT);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThat(castLegality.exileCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())))
                .extracting(CastOption::face).containsExactly(CastOption.Face.FRONT);
        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1,
                CastRequest.forCard(walker.getId()).castFaceDown(true).build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A card without morph or disguise can't be cast face down from exile")
    void cardWithoutMorphIsNotCastFaceDown() {
        Card bears = exileWithPlayPermission(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.GREEN, 3);

        assertThatThrownBy(() -> gs.playCardFromExile(gd, player1,
                CastRequest.forCard(bears.getId()).castFaceDown(true).build()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Lists nothing for a player who doesn't hold priority")
    void listsNothingWithoutPriority() {
        exileWithPlayPermission(player2, new GrizzlyBears());
        harness.addMana(player2, ManaColor.GREEN, 2);

        assertThat(castLegality.exileCasts(gd, player2.getId(), gd.playerManaPools.get(player2.getId()))).isEmpty();
        assertThat(castLegality.legalCasts(gd, player2.getId(), gd.playerManaPools.get(player2.getId()))).isEmpty();
    }

    @Test
    @DisplayName("Doesn't offer a targeted spell from exile while it has no legal target, and offers it once it has")
    void targetedSpellNeedsALegalTarget() {
        exileWithPlayPermission(player1, new DoomBlade());
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThat(playableExileNames()).isEmpty();

        harness.addToBattlefield(player2, new GrizzlyBears());

        assertThat(playableExileNames()).containsExactly("Doom Blade");
    }

    @Test
    @DisplayName("Doesn't offer a convoke spell from exile when the creatures that could convoke it can't pay its color")
    void convokeNeedsCreaturesOfTheSpellsColor() {
        // Venerated Loxodon costs {4}{W}: five green creatures can pay the {4} but not the {W}.
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new GrizzlyBears());
        }
        exileWithPlayPermission(player1, new VeneratedLoxodon());

        assertThat(playableExileNames()).isEmpty();

        harness.addToBattlefield(player1, new SavannahLions());

        assertThat(playableExileNames()).containsExactly("Venerated Loxodon");
    }

    @Test
    @DisplayName("Doesn't offer a spell from exile outside its own timing restriction, nor lets it be cast")
    void spellTimingRestrictionApplies() {
        harness.addToBattlefield(player1, new GrizzlyBears());
        Card stand = exileWithPlayPermission(player1, new DefiantStand());
        exileWithPlayPermission(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.GREEN, 2);

        // Defiant Stand may be cast only during the declare attackers step; the Bears may be cast now.
        assertThat(playableExileNames()).containsExactly("Grizzly Bears");
        assertThatThrownBy(() -> harness.castFromExile(player1, stand.getId(),
                gd.playerBattlefields.get(player1.getId()).getFirst().getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Offers a spell from exile only once its cast condition is met")
    void castConditionApplies() {
        Card battalion = exileWithPlayPermission(player1, new TalarasBattalion());
        harness.setHand(player1, List.of(new LlanowarElves()));
        harness.addMana(player1, ManaColor.GREEN, 3);

        // "Cast this spell only if you've cast another green spell this turn."
        assertThat(playableExileNames()).isEmpty();
        assertThatThrownBy(() -> harness.castFromExile(player1, battalion.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(playableExileNames()).containsExactly("Talara's Battalion");
    }

    @Test
    @DisplayName("Offers a spell cast from exile as though it had flash only when its flash surcharge is affordable too")
    void flashSurchargeIsPriced() {
        exileWithPlayPermission(player1, new OakshadeStalker());
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.addMana(player1, ManaColor.GREEN, 3);

        // {2}{G}, and {2} more to cast it as though it had flash.
        assertThat(playableExileNames()).isEmpty();

        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThat(playableExileNames()).containsExactly("Oakshade Stalker");
    }

    @Test
    @DisplayName("Doesn't offer a plotted card on the turn it became plotted, and offers it in a main phase of a later turn")
    void plottedCardWaitsForALaterTurn() {
        harness.setHand(player1, List.of(new DjinnOfFoolsFall()));
        harness.setHand(player2, List.of());
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castWithAlternateCost(player1, 0, List.of());

        // A plotted card may be cast during any turn after the one it became plotted in.
        assertThat(playableExileNames()).isEmpty();

        harness.passUntil(player2, TurnStep.PRECOMBAT_MAIN);
        harness.passUntil(player1, TurnStep.PRECOMBAT_MAIN);

        assertThat(playableExileNames()).containsExactly("Djinn of Fool's Fall");
    }

    @Test
    @DisplayName("Offers a free cast from exile only when its cost increases can be paid")
    void freeCastPaysCostIncreases() {
        Card divination = exileWithPlayPermission(player1, new Divination());
        gd.setExilePlayWithoutPayingManaCost(divination.getId(), true);
        assertThat(playableExileNames()).containsExactly("Divination");

        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        assertThat(playableExileNames()).isEmpty();
        assertThatThrownBy(() -> harness.castFromExile(player1, divination.getId()))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThat(playableExileNames()).containsExactly("Divination");
        harness.castFromExile(player1, divination.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    private List<String> playableExileNames() {
        return harness.publishedGameState(player1).playableExileCards().stream().map(CardView::name).toList();
    }
}
