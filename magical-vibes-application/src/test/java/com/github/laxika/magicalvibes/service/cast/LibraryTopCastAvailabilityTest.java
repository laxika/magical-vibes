package com.github.laxika.magicalvibes.service.cast;

import com.github.laxika.magicalvibes.cards.a.AlabasterLeech;
import com.github.laxika.magicalvibes.cards.b.BolassCitadel;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.d.DogWalker;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.d.DefiantStand;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.SavannahLions;
import com.github.laxika.magicalvibes.cards.s.StressDream;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.v.VeneratedLoxodon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CastRequest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.GameTestEngineContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/**
 * The casts from the top of a library {@link CastLegality#libraryTopCasts} lists, and the library-top cards the client
 * is offered from them: each is judged as the cast from the top of a library judges it, with its targets
 * (CR 601.2c), the creatures convoke can tap (CR 702.51a), its own timing restriction and the cost the permission
 * that lets it be cast forces.
 */
class LibraryTopCastAvailabilityTest extends BaseCardTest {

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
    @DisplayName("Lists a castable top card under the permission that lets it be cast from the top of the library")
    void listsACastableTopCardUnderItsSourcePermission() {
        harness.addToBattlefield(player1, new FutureSight());
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);

        assertThat(castLegality.libraryTopCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())))
                .singleElement()
                .satisfies(option -> {
                    assertThat(option.cardId()).isEqualTo(bears.getId());
                    assertThat(option.zone()).isEqualTo(Zone.LIBRARY);
                    assertThat(option.zoneOwnerId()).isEqualTo(player1.getId());
                    assertThat(option.index()).isZero();
                    assertThat(option.face()).isEqualTo(CastOption.Face.FRONT);
                    assertThat(option.route()).isEqualTo(CastOption.Route.SOURCE_PERMISSION);
                    assertThat(option.landPlay()).isFalse();
                });
        assertThat(castLegality.legalCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())))
                .anyMatch(option -> option.zone() == Zone.LIBRARY && option.cardId().equals(bears.getId()));
        assertThat(harness.publishedGameState(player1).playableLibraryTopCards())
                .extracting(CardView::name, CardView::libraryOwnerId)
                .containsExactly(tuple("Grizzly Bears", player1.getId()));
    }

    @Test
    @DisplayName("Lists a top land as a land play, and an adventurer card with its Adventure after the card")
    void listsLandPlaysAndAdventures() {
        harness.addToBattlefield(player1, new FutureSight());
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(forest));

        assertThat(castLegality.libraryTopCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())))
                .extracting(CastOption::cardId, CastOption::face, CastOption::landPlay)
                .containsExactly(tuple(forest.getId(), CastOption.Face.FRONT, true));

        Card giant = new BonecrusherGiant();
        harness.setLibrary(player1, List.of(giant));
        harness.addMana(player1, ManaColor.RED, 3);

        assertThat(castLegality.libraryTopCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())))
                .extracting(CastOption::cardId, CastOption::face, CastOption::landPlay)
                .containsExactly(
                        tuple(giant.getId(), CastOption.Face.FRONT, false),
                        tuple(giant.getId(), CastOption.Face.ADVENTURE, false));
        assertThat(harness.publishedGameState(player1).playableLibraryTopCards())
                .extracting(CardView::name, CardView::castAsAdventure)
                .containsExactly(tuple("Bonecrusher Giant", false), tuple("Stomp", true));
    }

    @Test
    @DisplayName("Lists a disguise card cast face down for {3} when only that is affordable")
    void listsAFaceDownCast() {
        harness.addToBattlefield(player1, new FutureSight());
        Card walker = new DogWalker();
        harness.setLibrary(player1, List.of(walker));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        assertThat(castLegality.libraryTopCasts(gd, player1.getId(), gd.playerManaPools.get(player1.getId())))
                .extracting(CastOption::face)
                .containsExactly(CastOption.Face.FACE_DOWN);
        assertThat(playableLibraryTopNames()).containsExactly("Dog Walker");
    }

    @Test
    @DisplayName("Lists nothing for a player who doesn't hold priority")
    void listsNothingWithoutPriority() {
        harness.addToBattlefield(player2, new FutureSight());
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        assertThat(castLegality.libraryTopCasts(gd, player2.getId(), gd.playerManaPools.get(player2.getId())))
                .isEmpty();
        assertThat(castLegality.legalCasts(gd, player2.getId(), gd.playerManaPools.get(player2.getId()))).isEmpty();
    }

    @Test
    @DisplayName("Offers a spell whose only target is optional while nothing could be targeted, and it can be cast")
    void upToOneTargetSpellIsOfferedWithNothingToTarget() {
        harness.addToBattlefield(player1, new FutureSight());
        harness.setLibrary(player1, List.of(new StressDream()));
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.addMana(player1, ManaColor.RED, 3);

        assertThat(playableLibraryTopNames()).containsExactly("Stress Dream");

        harness.castFromLibraryTop(player1);

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Stress Dream"));
    }

    @Test
    @DisplayName("Offers a convoke spell the creatures that could convoke it pay for, and it can be cast that way")
    void convokeSpellIsOfferedWhenCreaturesPayForIt() {
        harness.addToBattlefield(player1, new FutureSight());
        List<java.util.UUID> lions = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            lions.add(harness.addToBattlefieldAndReturn(player1, new SavannahLions()).getId());
        }
        harness.setLibrary(player1, List.of(new VeneratedLoxodon()));

        assertThat(playableLibraryTopNames()).containsExactly("Venerated Loxodon");

        gs.playCardFromLibraryTop(gd, player1, CastRequest.builder().convokeCreatureIds(lions).build());

        assertThat(gd.stack).singleElement()
                .satisfies(entry -> assertThat(entry.getCard().getName()).isEqualTo("Venerated Loxodon"));
    }

    @Test
    @DisplayName("Doesn't offer a convoke spell when the creatures that could convoke it can't pay its color")
    void convokeNeedsCreaturesOfTheSpellsColor() {
        harness.addToBattlefield(player1, new FutureSight());
        for (int i = 0; i < 5; i++) {
            harness.addToBattlefield(player1, new GrizzlyBears());
        }
        harness.setLibrary(player1, List.of(new VeneratedLoxodon()));

        assertThat(playableLibraryTopNames()).isEmpty();
    }

    @Test
    @DisplayName("Doesn't offer a spell outside its own timing restriction, nor lets it be cast")
    void spellTimingRestrictionApplies() {
        harness.addToBattlefield(player1, new FutureSight());
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new DefiantStand()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        // Defiant Stand may be cast only during the declare attackers step.
        assertThat(playableLibraryTopNames()).isEmpty();
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1, bears.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Doesn't offer a spell only a pay-life permission lets be cast when its caster can't pay the life")
    void lifeOnlyPermissionNeedsTheLife() {
        harness.addToBattlefield(player1, new BolassCitadel());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLife(player1, 1);
        harness.addMana(player1, ManaColor.GREEN, 2);

        // Bolas's Citadel has its spells cast for life rather than their mana cost; mana can't pay for them.
        assertThat(playableLibraryTopNames()).isEmpty();
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Offers a spell cast for life only when its cost increases can be paid with mana")
    void castForLifePaysCostIncreases() {
        harness.addToBattlefield(player1, new BolassCitadel());
        harness.setLibrary(player1, List.of(new Divination()));
        assertThat(playableLibraryTopNames()).containsExactly("Divination");

        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        assertThat(playableLibraryTopNames()).isEmpty();
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        assertThat(playableLibraryTopNames()).containsExactly("Divination");
        harness.castFromLibraryTop(player1);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A spell cast for life pays a colored cost increase with mana of that color")
    void castForLifePaysColoredCostIncrease() {
        harness.addToBattlefield(player1, new BolassCitadel());
        harness.addToBattlefield(player1, new AlabasterLeech());
        harness.setLibrary(player1, List.of(new SavannahLions()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        assertThat(playableLibraryTopNames()).isEmpty();
        assertThatThrownBy(() -> harness.castFromLibraryTop(player1))
                .isInstanceOf(IllegalStateException.class);

        harness.addMana(player1, ManaColor.WHITE, 1);
        assertThat(playableLibraryTopNames()).containsExactly("Savannah Lions");
        harness.castFromLibraryTop(player1);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    private List<String> playableLibraryTopNames() {
        return harness.publishedGameState(player1).playableLibraryTopCards().stream().map(CardView::name).toList();
    }
}
