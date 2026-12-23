package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.a.AberrantManawurm;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.b.BurstLightning;
import com.github.laxika.magicalvibes.cards.c.Capsize;
import com.github.laxika.magicalvibes.cards.d.Divination;
import com.github.laxika.magicalvibes.cards.g.GitaxianProbe;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.t.TimberpackWolf;
import com.github.laxika.magicalvibes.cards.v.VolcanicGeyser;
import com.github.laxika.magicalvibes.cards.w.WildGuess;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.HandAlternativeCost;
import com.github.laxika.magicalvibes.cards.a.AerialBoost;
import com.github.laxika.magicalvibes.cards.t.ThornOfAmethyst;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.networking.message.PlayCardRequest;
import com.github.laxika.magicalvibes.service.PlayCardRequestDispatchService;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Omniscience.class, TimberpackWolf.class, Divination.class, VolcanicGeyser.class, WildGuess.class,
        AberrantManawurm.class, BonecrusherGiant.class, BurstLightning.class, Capsize.class, GitaxianProbe.class,
        GrizzlyBears.class, ThornOfAmethyst.class, AerialBoost.class})
class OmniscienceTest extends BaseCardTest {

    @Nested
    @DisplayName("Declining the free cast")
    class DecliningTheFreeCast {

        @Test
        @DisplayName("A cast naming its mana cost pays that mana")
        void namingManaCostPaysIt() {
            harness.addToBattlefield(player1, new Omniscience());
            harness.setHand(player1, List.of(new Divination()));
            harness.addMana(player1, ManaColor.BLUE, 3);

            castNamingManaCost(() -> harness.castSorcery(player1, 0, 0));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A cast naming its mana cost is refused when that mana can't be paid")
        void namingManaCostWithoutManaIsRefused() {
            harness.addToBattlefield(player1, new Omniscience());
            harness.setHand(player1, List.of(new Divination()));

            assertThatThrownBy(() -> castNamingManaCost(() -> harness.castSorcery(player1, 0, 0)))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();
            harness.assertInHand(player1, "Divination");
        }

        @Test
        @DisplayName("The mana paid counts as mana spent to cast the spell, and a free cast spends none")
        void manaSpentIsSeenByManaSpentReaders() {
            harness.addToBattlefield(player1, new Omniscience());
            Permanent manawurm = harness.addToBattlefieldAndReturn(player1, new AberrantManawurm());
            harness.setHand(player1, List.of(new Divination(), new Divination()));
            harness.setLibrary(player1, List.of(new TimberpackWolf(), new TimberpackWolf(), new TimberpackWolf(),
                    new TimberpackWolf()));
            harness.addMana(player1, ManaColor.BLUE, 3);

            harness.castSorcery(player1, 0, 0);
            harness.passBothPriorities();
            harness.passBothPriorities();
            assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isZero();

            castNamingManaCost(() -> harness.castSorcery(player1, 0, 0));
            harness.passBothPriorities();
            harness.passBothPriorities();
            assertThat(PermanentGrants.powerBoostOf(gd, manawurm)).isEqualTo(3);
        }

        @Test
        @DisplayName("Offers its controller the free cast of a hand card with a mana cost, and not its opponent")
        void handViewOffersTheFreeCast() {
            harness.addToBattlefield(player1, new Omniscience());
            harness.setHand(player1, List.of(new Divination()));
            harness.setHand(player2, List.of(new Divination()));

            assertThat(harness.publishedHand(player1).getFirst().freeCastOffered()).isTrue();
            assertThat(harness.publishedHand(player2).getFirst().freeCastOffered()).isFalse();
        }

        @Test
        @DisplayName("Offers the free cast of a hand adventurer card's Adventure")
        void handViewOffersTheAdventuresFreeCast() {
            harness.addToBattlefield(player1, new Omniscience());
            harness.setHand(player1, List.of(new BonecrusherGiant()));

            assertThat(harness.publishedHand(player1).getFirst().adventure().freeCastOffered()).isTrue();
        }

        @Test
        @DisplayName("An Adventure cast naming no cost is cast free")
        void adventureCastFree() {
            harness.addToBattlefield(player1, new Omniscience());
            harness.setHand(player1, List.of(new BonecrusherGiant()));

            harness.castAdventure(player1, 0, player2.getId());

            assertThat(gd.stack).singleElement()
                    .satisfies(entry -> assertThat(entry.isCastWithAdventure()).isTrue());
            harness.passBothPriorities();
            assertThat(gd.getLife(player2.getId())).isEqualTo(18);
        }

        private void castNamingManaCost(Runnable cast) {
            gs.castForAlternativeCost(gd, HandAlternativeCost.MANA_COST_ID, cast);
        }
    }

    @Nested
    @DisplayName("Optional costs announced with the free cast")
    class OptionalCostsWithTheFreeCast {

        @Test
        @DisplayName("A free cast that announces its kicker pays only the kicker")
        void freeCastPaysOnlyTheKicker() {
            harness.addToBattlefield(player1, new Omniscience());
            harness.setHand(player1, List.of(new BurstLightning()));
            harness.addMana(player1, ManaColor.COLORLESS, 4);

            dispatchFreeCast(player2.getId(), null, true, false);
            harness.passBothPriorities();

            assertThat(gd.getLife(player2.getId())).isEqualTo(16);
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A free cast that announces its kicker is refused when the kicker can't be paid")
        void freeCastWithUnpayableKickerIsRefused() {
            harness.addToBattlefield(player1, new Omniscience());
            harness.setHand(player1, List.of(new BurstLightning()));

            assertThatThrownBy(() -> dispatchFreeCast(player2.getId(), null, true, false))
                    .isInstanceOf(IllegalStateException.class);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("A free cast that announces its buyback pays only the buyback and returns the card to hand")
        void freeCastPaysOnlyTheBuyback() {
            harness.addToBattlefield(player1, new Omniscience());
            harness.addToBattlefield(player2, new GrizzlyBears());
            harness.setHand(player1, List.of(new Capsize()));
            harness.addMana(player1, ManaColor.COLORLESS, 3);

            dispatchFreeCast(harness.getPermanentId(player2, "Grizzly Bears"), null, false, true);
            harness.passBothPriorities();

            harness.assertInHand(player2, "Grizzly Bears");
            harness.assertInHand(player1, "Capsize");
            assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("A free cast pays no life for the Phyrexian mana of the mana cost it doesn't pay")
        void freeCastPaysNoPhyrexianLife() {
            harness.addToBattlefield(player1, new Omniscience());
            harness.setHand(player1, List.of(new GitaxianProbe()));

            dispatchFreeCast(player2.getId(), 1, false, false);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        }

        private void dispatchFreeCast(UUID targetId, Integer phyrexianLifeCount, boolean kicked, boolean buyback) {
            harness.ensurePriority(player1);
            new PlayCardRequestDispatchService(gs).dispatch(gd, player1, PlayCardRequest.forCard(0)
                    .targetId(targetId).phyrexianLifeCount(phyrexianLifeCount).kicked(kicked).buyback(buyback)
                    .build());
        }
    }

    @Test
    @DisplayName("Creature spell can be cast from hand with no mana available")
    void creatureCastForFree() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new TimberpackWolf()));

        harness.castCreature(player1, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Timberpack Wolf");
    }

    @Test
    @CardUsed({OverlordOfTheMistmoors.class})
    @DisplayName("A free cast isn't a cast for the card's own impending cost: the Overlord enters as a creature")
    void freeCastIsNotCastForImpending() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new OverlordOfTheMistmoors()));

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        Permanent overlord = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(permanent -> permanent.getCard().getName().equals("Overlord of the Mistmoors"))
                .findFirst().orElseThrow();
        assertThat(overlord.getCounterCount(CounterType.TIME)).isZero();
        assertThat(gqs.isCreature(gd, overlord)).isTrue();
    }

    @Test
    @DisplayName("Noncreature spell can also be cast from hand for free")
    void sorceryCastForFree() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new Divination()));

        harness.castSorcery(player1, 0, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(gd.stack.getFirst().getCard().getName()).isEqualTo("Divination");
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class})
    @DisplayName("A free cast from hand is offered only when its cost increases can be paid")
    void freeCastIsOfferedOnlyWhenIncreasesArePayable() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.setHand(player1, List.of(new Divination()));
        harness.ensurePriority(player1);

        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId())).isEmpty();

        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThat(harness.getGameActionAvailabilityService().getPlayableCardIndices(gd, player1.getId()))
                .containsExactly(0);
        harness.castSorcery(player1, 0, 0);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Free cast spends no mana from the pool")
    void freeCastSpendsNoMana() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new TimberpackWolf()));
        harness.addMana(player1, ManaColor.GREEN, 4);

        harness.castCreature(player1, 0);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(4);
    }

    @Test
    @DisplayName("Opponent's spells are not made free by your Omniscience")
    void opponentSpellsNotFree() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player2, List.of(new TimberpackWolf()));
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> harness.castCreature(player2, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void freeXSpellDealsZeroDamage() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new VolcanicGeyser()));
        harness.setLife(player2, 20);

        harness.castInstant(player1, 0, 0, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Volcanic Geyser");
    }

    @Test
    void positiveXCannotBeCastWithoutMana() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new VolcanicGeyser()));

        assertThatThrownBy(() -> harness.castInstant(player1, 0, 3, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Volcanic Geyser");
    }

    @Test
    void positiveXCanBeCastByPayingNormalManaCost() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new VolcanicGeyser()));
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 5);

        harness.castInstant(player1, 0, 3, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 17);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
    }

    @Test
    void instantCanBeCastForFreeOnOpponentsTurn() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new VolcanicGeyser()));
        harness.forceActivePlayer(player2);

        harness.castInstant(player1, 0, 0, player2.getId());

        assertThat(gd.stack).hasSize(1);
    }

    @Test
    void sorceryStillRequiresSorceryTiming() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new Divination()));
        harness.forceStep(TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void doesNotGrantPermissionToCastFromGraveyard() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setGraveyard(player1, List.of(new TimberpackWolf()));

        assertThatThrownBy(() -> harness.castFromGraveyard(player1, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Timberpack Wolf");
    }

    @Test
    void mandatoryDiscardIsStillRequired() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new WildGuess(), new TimberpackWolf()));

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, 0))
                .isInstanceOf(IllegalStateException.class);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void mandatoryDiscardCanBePaidWithoutPayingManaCost() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new WildGuess(), new TimberpackWolf()));
        harness.setLibrary(player1, List.of(new Divination(), new VolcanicGeyser()));

        harness.castSorceryWithDiscard(player1, 0, 1);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Timberpack Wolf");
        harness.assertInGraveyard(player1, "Wild Guess");
        harness.assertInHand(player1, "Divination");
        harness.assertInHand(player1, "Volcanic Geyser");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Permission is gone once Omniscience leaves the battlefield")
    void permissionEndsWhenSourceLeaves() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.setHand(player1, List.of(new TimberpackWolf()));

        gd.playerBattlefields.get(player1.getId())
                .removeIf(p -> p.getCard().getName().equals("Omniscience"));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Convoke pays the cost increase of a spell cast free, but no more than it")
    void convokePaysIncreaseOfFreeCast() {
        harness.addToBattlefield(player1, new Omniscience());
        harness.addToBattlefield(player2, new ThornOfAmethyst());
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent helper = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AerialBoost()));

        assertThatThrownBy(() -> harness.castInstantWithConvoke(player1, 0, List.of(target.getId()),
                List.of(target.getId(), helper.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(helper.isTapped()).isFalse();

        harness.castInstantWithConvoke(player1, 0, List.of(target.getId()), List.of(helper.getId()));

        assertThat(helper.isTapped()).isTrue();
        assertThat(gd.stack).hasSize(1);
    }
}
