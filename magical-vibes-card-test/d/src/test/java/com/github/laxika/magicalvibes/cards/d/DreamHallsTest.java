package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.b.BoulderbornDragon;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.c.Capsize;
import com.github.laxika.magicalvibes.cards.c.CausticExhale;
import com.github.laxika.magicalvibes.cards.c.CaveIn;
import com.github.laxika.magicalvibes.cards.e.EnsnaringBridge;
import com.github.laxika.magicalvibes.cards.e.Evermind;
import com.github.laxika.magicalvibes.cards.f.FanningTheFlames;
import com.github.laxika.magicalvibes.cards.f.Foil;
import com.github.laxika.magicalvibes.cards.f.FortressKinGuard;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.ManaLeak;
import com.github.laxika.magicalvibes.cards.m.MantisRider;
import com.github.laxika.magicalvibes.cards.m.Mulldrifter;
import com.github.laxika.magicalvibes.cards.m.MycosynthLattice;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Sift;
import com.github.laxika.magicalvibes.cards.s.SliverQueen;
import com.github.laxika.magicalvibes.cards.s.SphereOfResistance;
import com.github.laxika.magicalvibes.cards.t.TormentingVoice;
import com.github.laxika.magicalvibes.cards.y.YawgmothsWill;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.networking.model.AlternativeCostView;
import com.github.laxika.magicalvibes.networking.model.CardView;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DreamHalls.class, Divination.class, Opt.class, GrizzlyBears.class,
        TormentingVoice.class, Shock.class, MantisRider.class, Evermind.class, YawgmothsWill.class,
        CaveIn.class, FanningTheFlames.class, ManaLeak.class, EnsnaringBridge.class, MycosynthLattice.class, Sift.class,
        SliverQueen.class, SphereOfResistance.class, Mulldrifter.class, Foil.class, Island.class,
        CausticExhale.class, BoulderbornDragon.class, FortressKinGuard.class, BonecrusherGiant.class,
        BurstLightning.class, Capsize.class})
class DreamHallsTest extends BaseCardTest {

    @Test
    @DisplayName("A spell can be cast by discarding a card that shares its color")
    void castsByDiscardingSharedColor() {
        harness.addToBattlefield(player1, new DreamHalls());
        Divination spell = new Divination();
        Opt discarded = new Opt();
        harness.setHand(player1, List.of(spell, discarded));

        castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The discard alternative is available to an opponent")
    void opponentCanUseDreamHalls() {
        harness.addToBattlefield(player1, new DreamHalls());
        Divination spell = new Divination();
        Opt discarded = new Opt();
        harness.setHand(player2, List.of(spell, discarded));
        harness.forceActivePlayer(player2);

        castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player2, 0, 1));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("A card with a different color cannot pay for the spell")
    void rejectsDifferentColor() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.setHand(player1, List.of(new Divination(), new GrizzlyBears()));

        assertThatThrownBy(() -> castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A spell still pays mana normally when the discard alternative is not selected")
    void canPayManaNormally() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.setHand(player1, List.of(new Divination(), new Opt()));
        harness.addMana(player1, ManaColor.BLUE, 3);

        harness.castSorcery(player1, 0, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("The spell's own additional discard cost is paid separately")
    void paysAdditionalDiscardCostSeparately() {
        harness.addToBattlefield(player1, new DreamHalls());
        TormentingVoice spell = new TormentingVoice();
        Shock sharedDiscard = new Shock();
        Shock additionalDiscard = new Shock();
        harness.setHand(player1, List.of(spell, sharedDiscard, additionalDiscard));

        castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscardAndDiscard(player1, 0, 1, 2));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(sharedDiscard, additionalDiscard);
    }

    @Test
    @DisplayName("A multicolored spell can use a card sharing either color")
    void multicoloredSpellCanUseEitherSharedColor() {
        harness.addToBattlefield(player1, new DreamHalls());
        MantisRider spell = new MantisRider();
        TormentingVoice discarded = new TormentingVoice();
        harness.setHand(player1, List.of(spell, discarded));

        castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("A colored spell with no mana cost is playable through Dream Halls")
    void noManaCostSpellIsPlayableThroughDreamHalls() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.setHand(player1, List.of(new Evermind(), new Opt()));

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).contains(0);
    }

    @Test
    @DisplayName("A spell cast from the graveyard can use the discard alternative")
    void graveyardSpellCanUseSharedColorDiscardAlternative() {
        harness.addToBattlefield(player1, new DreamHalls());
        YawgmothsWill will = new YawgmothsWill();
        Divination spell = new Divination();
        Opt discarded = new Opt();
        harness.setHand(player1, List.of(will, discarded));
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveSorcery(player1, 0, List.of());

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableFlashbackIndices(gd, player1.getId())).contains(0);
    }

    @Test
    @DisplayName("A spell with its own alternative cost can choose Dream Halls instead")
    void canChooseDreamHallsInsteadOfPrintedAlternativeCost() {
        harness.addToBattlefield(player1, new DreamHalls());
        CaveIn spell = new CaveIn();
        Shock discarded = new Shock();
        harness.setHand(player1, List.of(spell, discarded));

        castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Dream Halls does not waive a spell cost increase")
    void cannotSkipSphereOfResistanceCost() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.addToBattlefield(player2, new SphereOfResistance());
        harness.setHand(player1, List.of(new Sift(), new ManaLeak()));

        assertThatThrownBy(() -> castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A spell cost increase is paid along with the Dream Halls discard")
    void paysSphereOfResistanceCost() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.addToBattlefield(player2, new SphereOfResistance());
        Sift spell = new Sift();
        ManaLeak discarded = new ManaLeak();
        harness.setHand(player1, List.of(spell, discarded));
        harness.addMana(player1, ManaColor.BLUE, 1);

        castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A nonzero X cannot be chosen when paying the Dream Halls alternative")
    void rejectsNonzeroXWithDreamHalls() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.setHand(player1, List.of(new FanningTheFlames(), new Shock()));
        harness.ensurePriority(player1);

        assertThatThrownBy(() -> harness.playCardWithAlternativeCostDiscard(player1, 0, 5, player2.getId(),
                false, null, null, 1))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A permitted graveyard spell can actually be cast using Dream Halls")
    void castsPermittedGraveyardSpellWithDreamHalls() {
        harness.addToBattlefield(player1, new DreamHalls());
        Sift spell = new Sift();
        ManaLeak discarded = new ManaLeak();
        harness.setHand(player1, List.of(new YawgmothsWill(), discarded));
        harness.setGraveyard(player1, List.of(spell));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveSorcery(player1, 0, List.of());
        harness.ensurePriority(player1);

        harness.playCardWithAlternativeCostDiscard(player1, 0, 0, null, true, null, null, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(spell, discarded);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(discarded);
    }

    @Test
    @DisplayName("Colorless spells cannot use Dream Halls even with a colorless card to discard")
    void rejectsColorlessSpell() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.setHand(player1, List.of(new EnsnaringBridge(), new EnsnaringBridge()));

        assertThatThrownBy(() -> castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The spell itself cannot be discarded to pay for its cast")
    void rejectsDiscardingTheSpellItself() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.setHand(player1, List.of(new Sift()));

        assertThatThrownBy(() -> castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 0)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("The discard can precede the spell in hand")
    void discardsCardBeforeSpellInHand() {
        harness.addToBattlefield(player1, new DreamHalls());
        ManaLeak discarded = new ManaLeak();
        Sift spell = new Sift();
        harness.setHand(player1, List.of(discarded, spell));

        castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 1, 0));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("A multicolored card can pay for a monocolored spell sharing one color")
    void discardsMulticoloredCardForMonocoloredSpell() {
        harness.addToBattlefield(player1, new DreamHalls());
        Sift spell = new Sift();
        SliverQueen discarded = new SliverQueen();
        harness.setHand(player1, List.of(spell, discarded));

        castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("A colored spell without a mana cost is cast and resolves through Dream Halls")
    void castsAndResolvesSpellWithoutManaCost() {
        harness.addToBattlefield(player1, new DreamHalls());
        Evermind spell = new Evermind();
        ManaLeak discarded = new ManaLeak();
        ManaLeak drawn = new ManaLeak();
        harness.setHand(player1, List.of(spell, discarded));
        harness.setLibrary(player1, List.of(drawn));

        castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1));
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(drawn);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded, spell);
    }

    @Test
    @DisplayName("Dream Halls uses current colors after Mycosynth Lattice makes all cards colorless")
    void cannotDiscardForColorlessSpellUnderMycosynthLattice() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.addToBattlefield(player2, new MycosynthLattice());
        harness.setHand(player1, List.of(new Sift(), new ManaLeak()));

        assertThatThrownBy(() -> castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1)))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerGraveyards.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A spell cast through Dream Halls isn't cast for its own evoke cost")
    void evokeCreatureCastThroughDreamHallsIsNotEvoked() {
        harness.addToBattlefield(player1, new DreamHalls());
        Mulldrifter mulldrifter = new Mulldrifter();
        harness.setHand(player1, List.of(mulldrifter, new Opt()));
        harness.setLibrary(player1, List.of(new Opt(), new Opt()));

        castForDreamHalls(() -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1));
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Mulldrifter");
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(mulldrifter);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("The cast request can name Dream Halls' cost among the card's alternative costs")
    void namesDreamHallsCostAmongAlternativeCosts() {
        harness.addToBattlefield(player1, new DreamHalls());
        CaveIn spell = new CaveIn();
        Shock discarded = new Shock();
        harness.setHand(player1, List.of(spell, discarded));

        gs.castForAlternativeCost(gd, HandAlternativeCost.Source.GRANTED_DISCARD.id(),
                () -> harness.castSorceryWithSharedColorDiscard(player1, 0, 1));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A request naming the card's own discard cost pays that cost, not Dream Halls'")
    void requestNamingPrintedDiscardCostPaysIt() {
        harness.addToBattlefield(player1, new DreamHalls());
        GrizzlyBears bears = new GrizzlyBears();
        harness.setHand(player1, List.of(bears));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.setHand(player2, List.of(new Foil(), new Island(), new Shock()));
        harness.castCreature(player1, 0);
        harness.passPriority(player1);

        gs.castForAlternativeCost(gd, HandAlternativeCost.PRINTED_ID,
                () -> harness.playCardWithAlternativeCostDiscard(player2, 0, 0, bears.getId(), false, null,
                        List.of(2), 1));
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.assertInGraveyard(player2, "Foil");
        harness.assertInGraveyard(player2, "Island");
        harness.assertInGraveyard(player2, "Shock");
    }

    @Test
    @DisplayName("A cast request paying Dream Halls' discard still pays an \"[A] or [B]\" additional cost the way it chose")
    void castRequestKeepsAdditionalCostChoiceWithDreamHallsDiscard() {
        harness.addToBattlefield(player1, new DreamHalls());
        Permanent dragon = harness.addToBattlefieldAndReturn(player1, new BoulderbornDragon());
        harness.addToBattlefield(player2, new FortressKinGuard());
        CausticExhale spell = new CausticExhale();
        CausticExhale discarded = new CausticExhale();
        harness.setHand(player1, List.of(spell, discarded));
        harness.ensurePriority(player1);

        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, new PlayCardRequest(0, null,
                harness.getPermanentId(player2, "Fortress Kin-Guard"), null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, 1,
                null, null, List.of(dragon.getId()), null, null, null, null, null, null, null, null, null, null)
                .withAlternativeCostId(HandAlternativeCost.Source.GRANTED_DISCARD.id()));

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard()).isSameAs(spell);
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Fortress Kin-Guard");
    }

    @Test
    @DisplayName("A cast request forcing Dream Halls' discard onto an adventurer card casts the creature, not its Adventure")
    void forcedDreamHallsDiscardCastsTheAdventurerCreature() {
        harness.addToBattlefield(player1, new DreamHalls());
        BonecrusherGiant giant = new BonecrusherGiant();
        Shock discarded = new Shock();
        harness.setHand(player1, List.of(giant, discarded));
        harness.ensurePriority(player1);

        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, new PlayCardRequest(0, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, 1, null, null, null, null, null, null, null, null, null, null, null, null, true, null, null,
                null, null, null, null, HandAlternativeCost.Source.GRANTED_DISCARD.id(), null, null));

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard()).isSameAs(giant);
            assertThat(entry.isCastWithAdventure()).isFalse();
        });
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
    }

    @Test
    @DisplayName("A cast request naming Dream Halls' discard on an Adventure casts the Adventure for that discard")
    void namedDreamHallsDiscardCastsTheAdventure() {
        harness.addToBattlefield(player1, new DreamHalls());
        Shock discarded = new Shock();
        harness.setHand(player1, List.of(new BonecrusherGiant(), discarded));
        harness.ensurePriority(player1);

        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, new PlayCardRequest(0, null, player2.getId(),
                null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null, null,
                null, null, 1, null, null, null, null, null, null, null, null, null, null, null, true, true, null,
                null, null, null, null, null, HandAlternativeCost.Source.GRANTED_DISCARD.id(), null, null));

        assertThat(gd.stack).singleElement().satisfies(entry -> {
            assertThat(entry.getCard().getName()).isEqualTo("Stomp");
            assertThat(entry.isCastWithAdventure()).isTrue();
        });
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(discarded);
        harness.passBothPriorities();
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("An adventurer card's hand view offers Dream Halls' discard for its Adventure")
    void handViewOffersDreamHallsDiscardForTheAdventure() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.setHand(player1, List.of(new BonecrusherGiant(), new Shock()));

        CardView adventure = harness.publishedHand(player1).getFirst().adventure();

        assertThat(adventure.alternativeCosts()).extracting(AlternativeCostView::id)
                .containsExactly(HandAlternativeCost.Source.GRANTED_DISCARD.id());
        assertThat(adventure.hasAlternateCastingCost()).isTrue();
        assertThat(adventure.alternateCostDiscardsHandCard()).isTrue();
    }

    @Test
    @DisplayName("A spell isn't playable through Dream Halls when its cost increase can't be paid")
    void notPlayableWhenCostIncreaseUnpayable() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.addToBattlefield(player2, new SphereOfResistance());
        harness.setHand(player1, List.of(new Sift(), new ManaLeak()));

        assertThat(harness.getGameActionAvailabilityService()
                .getPlayableCardIndices(gd, player1.getId())).doesNotContain(0);
    }

    @Test
    @DisplayName("A cast naming Dream Halls' discard also pays the kicker it announces")
    void namedDiscardCastPaysItsKicker() {
        harness.addToBattlefield(player1, new DreamHalls());
        Shock discarded = new Shock();
        harness.setHand(player1, List.of(new BurstLightning(), discarded));
        harness.addMana(player1, ManaColor.COLORLESS, 4);

        dispatchNamingDreamHallsDiscard(player2.getId(), true, false);
        harness.passBothPriorities();

        assertThat(gd.getLife(player2.getId())).isEqualTo(16);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(discarded);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    @DisplayName("A cast naming Dream Halls' discard also pays the buyback it announces")
    void namedDiscardCastPaysItsBuyback() {
        harness.addToBattlefield(player1, new DreamHalls());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Capsize(), new Opt()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        dispatchNamingDreamHallsDiscard(harness.getPermanentId(player2, "Grizzly Bears"), false, true);
        harness.passBothPriorities();

        harness.assertInHand(player2, "Grizzly Bears");
        harness.assertInHand(player1, "Capsize");
        harness.assertInGraveyard(player1, "Opt");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    private void dispatchNamingDreamHallsDiscard(UUID targetId, boolean kicked, boolean buyback) {
        harness.ensurePriority(player1);
        new PlayCardRequestDispatchService(gs).dispatch(gd, player1, new PlayCardRequest(0, null, targetId,
                null, null, null, null, null, null, null, null, null, null, kicked, null, null,
                null, null, null, null, null, buyback, 1, null, null, null, null, null, null, null, null,
                null, null, null, null, null, null, null, null, null, null, null,
                HandAlternativeCost.Source.GRANTED_DISCARD.id(), null, null, null, null,
                null, null, null, null));
    }

    private void castForDreamHalls(Runnable cast) {
        harness.castNaming(HandAlternativeCost.Source.GRANTED_DISCARD.id(), cast);
    }
}
