package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HagraMauling;
import com.github.laxika.magicalvibes.cards.h.HengegatePathway;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.r.ResoundingThunder;
import com.github.laxika.magicalvibes.cards.r.ReturnOfTheWildspeaker;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.cards.t.ThaliaGuardianOfThraben;
import com.github.laxika.magicalvibes.cards.z.ZanarkandAncientMetropolis;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.YesNoContext;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BrilliantUltimatum.class, BoneSplinters.class, Forest.class, GrizzlyBears.class, Island.class,
        LlanowarElves.class, Plains.class, ResoundingThunder.class, Swamp.class})
class BrilliantUltimatumTest extends BaseCardTest {

    private void addCastingMana() {
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.addMana(player1, ManaColor.BLACK, 3);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Shatter.class, Mountain.class})
    @DisplayName("A chosen spell with no legal target isn't cast and its cost increase is never asked for")
    void spellWithoutLegalTargetIsNotAskedForItsCostIncrease() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card shatter = new Shatter();
        harness.setLibrary(player1, List.of(shatter, new Forest(), new Swamp(), new Island(), new Plains()));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        harness.addMana(player1, ManaColor.WHITE, 3); // {W}{W}{U}{U}{U}{B}{B} plus Thalia's {1}
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(shatter.getId()));
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(shatter.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == shatter);
        assertThat(gd.findExiledCard(shatter.getId())).isNotNull();
        assertThat(mountain.isTapped()).isFalse();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Shock.class, Mountain.class})
    @DisplayName("A chosen targeted spell chooses its target before its payment, cost increase included, is asked")
    void targetIsChosenBeforeTheCostIncrease() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock, new Forest(), new Swamp(), new Island(), new Plains()));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        harness.addMana(player1, ManaColor.WHITE, 3); // {W}{W}{U}{U}{U}{B}{B} plus Thalia's {1}
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(shock.getId()));
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == shock
                && player2.getId().equals(entry.getTargetId()));
        assertThat(gd.findExiledCard(shock.getId())).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, Shock.class, Mountain.class})
    @DisplayName("Not casting at the payment step after the target is chosen leaves the spell uncast in exile")
    void declinedAfterTheTargetLeavesTheSpellInExile() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Mountain());
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock, new Forest(), new Swamp(), new Island(), new Plains()));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(shock.getId()));
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == shock);
        assertThat(gd.findExiledCard(shock.getId())).isNotNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, ReturnOfTheWildspeaker.class, Mountain.class})
    @DisplayName("A chosen modal spell chooses its mode before its payment, cost increase included, is asked")
    void modeIsChosenBeforeTheCostIncrease() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        Permanent mountain = harness.addToBattlefieldAndReturn(player1, new Mountain());
        Card wildspeaker = new ReturnOfTheWildspeaker();
        harness.setLibrary(player1, List.of(wildspeaker, new Forest(), new Swamp(), new Island(), new Plains()));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(wildspeaker.getId()));
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(wildspeaker.getId()));

        assertThat(gd.interaction.activeInteraction()).isNotInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleListChoice(player1, "Non-Human creatures you control get +3/+3 until end of turn");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly(CastAnnouncer.PAY, CastAnnouncer.DONT_PAY);
        harness.tapPermanent(player1, gd.playerBattlefields.get(player1.getId()).indexOf(mountain));
        harness.handleListChoice(player1, CastAnnouncer.PAY);

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getId().equals(wildspeaker.getId()));
        assertThat(gd.findExiledCard(wildspeaker.getId())).isNull();
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @CardUsed({ThaliaGuardianOfThraben.class, ReturnOfTheWildspeaker.class, Mountain.class})
    @DisplayName("Not casting at the payment step after the mode is chosen leaves the modal spell uncast in exile")
    void declinedAfterTheModeLeavesTheSpellInExile() {
        harness.addToBattlefield(player2, new ThaliaGuardianOfThraben());
        harness.addToBattlefield(player1, new Mountain());
        Card wildspeaker = new ReturnOfTheWildspeaker();
        harness.setLibrary(player1, List.of(wildspeaker, new Forest(), new Swamp(), new Island(), new Plains()));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        harness.addMana(player1, ManaColor.WHITE, 3);
        harness.addMana(player1, ManaColor.BLUE, 3);
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(wildspeaker.getId()));
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(wildspeaker.getId()));
        harness.handleListChoice(player1, "Non-Human creatures you control get +3/+3 until end of turn");
        harness.handleListChoice(player1, CastAnnouncer.DONT_PAY);

        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(wildspeaker.getId()));
        assertThat(gd.findExiledCard(wildspeaker.getId())).isNotNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @DisplayName("With two opponents, the caster chooses after the exile which opponent separates the piles")
    void casterChoosesTheOpponentAfterTheExile() {
        Player player3 = harness.addOpponent("Charlie");
        Card forest = new Forest();
        List<Card> library = List.of(forest, new GrizzlyBears(), new Swamp(), new Island(), new Plains());
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(forest.getId())).isNotNull();
        PendingInteraction.PermanentChoice opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(opponentChoice.playerId()).isEqualTo(player1.getId());
        assertThat(opponentChoice.validPlayerIds()).containsExactlyInAnyOrder(player2.getId(), player3.getId());
        harness.handlePermanentChosen(player1, player3.getId());

        assertThat(gd.interaction.activeInteraction(
                PendingInteraction.CardPick.class).playerId())
                .isEqualTo(player3.getId());
        assertThat(gd.peekPendingInteraction(PendingPileSeparation.class).targetPlayerId())
                .isEqualTo(player3.getId());
    }

    @Test
    @DisplayName("Resolving exiles the top five cards and prompts the opponent to separate them")
    void resolutionExilesTopFiveAndPromptsOpponent() {
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        Card swamp = new Swamp();
        Card island = new Island();
        Card plains = new Plains();
        harness.setLibrary(player1, List.of(forest, bears, swamp, island, plains));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();

        harness.castAndResolveSorcery(player1, 0, 0);

        // All five cards are exiled from the library
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(forest.getId())).isNotNull();
        assertThat(gd.findExiledCard(bears.getId())).isNotNull();

        // Opponent (player2) is prompted to separate them into piles
        assertThat(gd.hasPendingInteraction(PendingPileSeparation.class)).isTrue();
        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(
                        PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validCardIds()).hasSize(5);
    }

    @Test
    @DisplayName("Chosen pile: the controller plays a land and casts a creature for free; the other pile stays exiled")
    void controllerPlaysLandAndCastsSpellFromChosenPile() {
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        Card swamp = new Swamp();
        Card island = new Island();
        Card plains = new Plains();
        harness.setLibrary(player1, List.of(forest, bears, swamp, island, plains));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();

        harness.castAndResolveSorcery(player1, 0, 0);

        // Opponent puts forest + bears in Pile 1
        harness.handleMultipleCardsChosen(player2, List.of(forest.getId(), bears.getId()));

        // Controller chooses Pile 1
        assertThat(gd.interaction.activeInteraction(PendingInteraction.YesNoPick.class).context())
                .isInstanceOf(YesNoContext.PlayFromPile.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.YesNoPick.class).prompt().renderPublic())
                .contains(forest.getName(), bears.getName());
        harness.handleMayAbilityChosen(player1, true);

        // Controller is offered the pile's cards to play
        PendingInteraction.CardPick playChoice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(playChoice).isNotNull();
        assertThat(playChoice.validCardIds()).containsExactlyInAnyOrder(forest.getId(), bears.getId());

        // Controller plays both
        harness.handleMultipleCardsChosen(player1, List.of(forest.getId(), bears.getId()));

        // The land is on the battlefield and used the land play
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(forest.getId()));
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);

        // The creature was cast for free — it is on the stack; resolve it
        assertThat(gd.stack).anyMatch(e -> e.getCard().getId().equals(bears.getId()));
        harness.passBothPriorities();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(bears.getId()));

        // The unchosen pile (swamp, island, plains) remains exiled
        assertThat(gd.findExiledCard(swamp.getId())).isNotNull();
        assertThat(gd.findExiledCard(island.getId())).isNotNull();
        assertThat(gd.findExiledCard(plains.getId())).isNotNull();

        assertThat(gd.hasPendingInteraction(PendingPileSeparation.class)).isFalse();
    }

    @Test
    @DisplayName("Declining the pile choice plays from the other pile")
    void controllerChoosesPileTwo() {
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        Card swamp = new Swamp();
        Card island = new Island();
        Card plains = new Plains();
        harness.setLibrary(player1, List.of(bears, elves, swamp, island, plains));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();

        harness.castAndResolveSorcery(player1, 0, 0);

        // Opponent puts bears in Pile 1, everything else in Pile 2
        harness.handleMultipleCardsChosen(player2, List.of(bears.getId()));

        // Controller chooses Pile 2 (elves + the lands)
        harness.handleMayAbilityChosen(player1, false);

        PendingInteraction.CardPick playChoice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(playChoice.validCardIds())
                .containsExactlyInAnyOrder(elves.getId(), swamp.getId(), island.getId(), plains.getId());

        // Cast elves only from the chosen pile
        harness.handleMultipleCardsChosen(player1, List.of(elves.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(elves.getId()));
        // Bears was in the pile the controller did not choose — it stays exiled
        assertThat(gd.findExiledCard(bears.getId())).isNotNull();
    }

    @Test
    @DisplayName("A land can't be played if one was already played this turn; it stays exiled")
    void secondLandCannotBePlayed() {
        Card forest = new Forest();
        Card swamp = new Swamp();
        Card bears = new GrizzlyBears();
        Card island = new Island();
        Card plains = new Plains();
        harness.setLibrary(player1, List.of(forest, swamp, bears, island, plains));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();
        // Controller has already played their land for the turn
        gd.payLandDrop(player1.getId());

        harness.castAndResolveSorcery(player1, 0, 0);

        harness.handleMultipleCardsChosen(player2, List.of(forest.getId()));
        harness.handleMayAbilityChosen(player1, true);
        harness.handleMultipleCardsChosen(player1, List.of(forest.getId()));

        // The land could not be played (limit reached) — it stays exiled, not on the battlefield
        assertThat(gd.findExiledCard(forest.getId())).isNotNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getId().equals(forest.getId()));
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    void fewerThanFiveCardsAreAllExiled() {
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(forest, bears));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.findExiledCard(forest.getId())).isNotNull();
        assertThat(gd.findExiledCard(bears.getId())).isNotNull();
        assertThat(gd.interaction.activeInteraction(
                PendingInteraction.CardPick.class).validCardIds())
                .containsExactlyInAnyOrder(forest.getId(), bears.getId());
    }

    @Test
    void emptyLibraryFinishesWithoutAChoice() {
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();

        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .anyMatch(card -> card instanceof BrilliantUltimatum);
    }

    @Test
    void choosingAnEmptyPileLeavesAllCardsExiled() {
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();
        harness.castAndResolveSorcery(player1, 0, 0);

        harness.handleMultipleCardsChosen(player2, List.of());
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.findExiledCard(bears.getId())).isNotNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void controllerMayDeclineToPlayEveryCard() {
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(bears.getId()));
        harness.handleMayAbilityChosen(player1, true);

        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.findExiledCard(bears.getId())).isNotNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    void multipleSelectedLandsStillUseOnlyOneLandPlay() {
        Card forest = new Forest();
        Card swamp = new Swamp();
        harness.setLibrary(player1, List.of(forest, swamp));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(forest.getId(), swamp.getId()));
        harness.handleMayAbilityChosen(player1, true);

        harness.handleMultipleCardsChosen(player1, List.of(forest.getId(), swamp.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(p -> p.getCard().getId().equals(forest.getId()))
                .noneMatch(p -> p.getCard().getId().equals(swamp.getId()));
        assertThat(gd.findExiledCard(swamp.getId())).isNotNull();
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
    }

    @Test
    void spellsAreStackedInTheControllersChosenOrder() {
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        harness.setLibrary(player1, List.of(bears, elves));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(bears.getId(), elves.getId()));
        harness.handleMayAbilityChosen(player1, true);

        harness.handleMultipleCardsChosen(player1, List.of(elves.getId(), bears.getId()));

        assertThat(gd.stack).extracting(entry -> entry.getCard().getId())
                .containsExactly(elves.getId(), bears.getId());
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    void cannotPlayACardFromTheUnchosenPile() {
        Card forest = new Forest();
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(forest, bears));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(forest.getId()));
        harness.handleMayAbilityChosen(player1, true);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(bears.getId())))
                .isInstanceOf(RuntimeException.class);
        assertThat(gd.findExiledCard(bears.getId())).isNotNull();
        assertThat(gd.stack).noneMatch(entry -> entry.getCard().getId().equals(bears.getId()));
    }

    @Test
    void opponentCannotAnswerTheControllersPlayChoice() {
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(bears.getId()));
        harness.handleMayAbilityChosen(player1, true);

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2, List.of(bears.getId())))
                .isInstanceOf(RuntimeException.class);
        assertThat(gd.findExiledCard(bears.getId())).isNotNull();
    }

    @Test
    @CardUsed({ResoundingThunder.class})
    void spellCanBeCastBeforeTheSelectedLandIsPlayed() {
        Card thunder = new ResoundingThunder();
        Card forest = new Forest();
        harness.setLibrary(player1, List.of(thunder, forest));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(thunder.getId(), forest.getId()));
        harness.handleMayAbilityChosen(player1, true);

        harness.handleMultipleCardsChosen(player1, List.of(thunder.getId(), forest.getId()));

        // Choosing the first spell's target precedes playing the next selected card.
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
        assertThat(gd.findExiledCard(forest.getId())).isNotNull();
        assertThat(gd.playerBattlefields.get(player1.getId()))
                .noneMatch(p -> p.getCard().getId().equals(forest.getId()));
    }

    @Test
    @CardUsed({BoneSplinters.class})
    void payableAdditionalCostsAreOfferedRatherThanSkippingTheSpell() {
        Card splinters = new BoneSplinters();
        harness.addToBattlefield(player1, new LlanowarElves());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(splinters));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(splinters.getId()));
        harness.handleMayAbilityChosen(player1, true);

        harness.handleMultipleCardsChosen(player1, List.of(splinters.getId()));

        // The sacrifice cost is payable and a legal target exists, so casting must prompt
        // for the cost or target instead of silently leaving the selected spell in exile.
        assertThat(gd.interaction.isAwaitingInput()).isTrue();
    }

    @Test
    @CardUsed(BonecrusherGiant.class)
    @DisplayName("An adventurer card of the chosen pile may be cast as its Adventure (CR 716.3)")
    void adventurerCardOfThePileIsCastAsItsAdventure() {
        BonecrusherGiant giant = new BonecrusherGiant();
        choosePileOf(giant);
        harness.handleMultipleCardsChosen(player1, List.of(giant.getId()));

        PendingInteraction.ColorChoice faces = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(faces).isNotNull();
        assertThat(faces.options()).containsExactly("Cast Bonecrusher Giant", "Cast Stomp");
        harness.handleListChoice(player1, "Cast Stomp");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
    }

    @Test
    @CardUsed(ZanarkandAncientMetropolis.class)
    @DisplayName("A land card of the chosen pile with an Adventure may be cast as that Adventure or played as the land")
    void landCardWithAnAdventureIsPlayedOrCast() {
        ZanarkandAncientMetropolis zanarkand = new ZanarkandAncientMetropolis();
        choosePileOf(zanarkand);
        harness.handleMultipleCardsChosen(player1, List.of(zanarkand.getId()));

        PendingInteraction.ColorChoice faces = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(faces).isNotNull();
        assertThat(faces.options())
                .containsExactly("Play Zanarkand, Ancient Metropolis", "Cast Lasting Fayth");
        harness.handleListChoice(player1, "Cast Lasting Fayth");

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Lasting Fayth"));
        harness.assertNotOnBattlefield(player1, "Zanarkand, Ancient Metropolis");
    }

    @Test
    @CardUsed(ZanarkandAncientMetropolis.class)
    @DisplayName("Choosing to play a land card with an Adventure puts the land onto the battlefield")
    void landCardWithAnAdventureIsPlayedAsTheLand() {
        ZanarkandAncientMetropolis zanarkand = new ZanarkandAncientMetropolis();
        choosePileOf(zanarkand);
        harness.handleMultipleCardsChosen(player1, List.of(zanarkand.getId()));
        harness.handleListChoice(player1, "Play Zanarkand, Ancient Metropolis");

        harness.assertOnBattlefield(player1, "Zanarkand, Ancient Metropolis");
        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(zanarkand.getId())).isNull();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed(ZanarkandAncientMetropolis.class)
    @DisplayName("With no land play left, a land card with an Adventure is cast as that Adventure without asking")
    void landCardWithAnAdventureIsCastWhenNoLandCanBePlayed() {
        gd.payLandDrop(player1.getId());
        ZanarkandAncientMetropolis zanarkand = new ZanarkandAncientMetropolis();
        choosePileOf(zanarkand);
        harness.handleMultipleCardsChosen(player1, List.of(zanarkand.getId()));

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Lasting Fayth"));
    }

    /** The first pile holds only {@code card}, and the controller chooses it. */
    private void choosePileOf(Card card) {
        harness.setLibrary(player1, List.of(card, new Forest(), new Swamp(), new Island(), new Plains()));
        harness.setHand(player1, List.of(new BrilliantUltimatum()));
        addCastingMana();
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleMultipleCardsChosen(player2, List.of(card.getId()));
        harness.handleMayAbilityChosen(player1, true);
    }

    @Test
    @CardUsed(HagraMauling.class)
    @DisplayName("A modal double-faced card with a land back may be played as that land (CR 712.9)")
    void landBackFaceMayBePlayed() {
        HagraMauling mauling = new HagraMauling();
        harness.addToBattlefield(player2, new GrizzlyBears());
        choosePileOf(mauling);
        harness.handleMultipleCardsChosen(player1, List.of(mauling.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Play Hagra Broodpit", "Cast Hagra Mauling");
        harness.handleListChoice(player1, "Play Hagra Broodpit");

        harness.assertOnBattlefield(player1, "Hagra Broodpit");
        assertThat(gd.findExiledCard(mauling.getId())).isNull();
        assertThat(gd.landDropsUsedThisTurn(player1.getId())).isEqualTo(1);
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed(HagraMauling.class)
    @DisplayName("With no legal target for its front face, a card with a land back is played as the land unasked")
    void landBackFaceIsPlayedWhenTheFrontCantBeCast() {
        HagraMauling mauling = new HagraMauling();
        choosePileOf(mauling);
        harness.handleMultipleCardsChosen(player1, List.of(mauling.getId()));

        harness.assertOnBattlefield(player1, "Hagra Broodpit");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }

    @Test
    @CardUsed(HagraMauling.class)
    @DisplayName("With no land play left, a card with a land back can only be cast as its front face")
    void landBackFaceNeedsALandPlay() {
        gd.payLandDrop(player1.getId());
        HagraMauling mauling = new HagraMauling();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        choosePileOf(mauling);
        harness.handleMultipleCardsChosen(player1, List.of(mauling.getId()));
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard().getName().equals("Hagra Mauling"));
        harness.assertNotOnBattlefield(player1, "Hagra Broodpit");
    }

    @Test
    @CardUsed(HengegatePathway.class)
    @DisplayName("A modal double-faced card that is a land on both faces is played with the face its player chooses")
    void eitherLandFaceMayBePlayed() {
        HengegatePathway pathway = new HengegatePathway();
        choosePileOf(pathway);
        harness.handleMultipleCardsChosen(player1, List.of(pathway.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Play Hengegate Pathway", "Play Mistgate Pathway");
        harness.handleListChoice(player1, "Play Mistgate Pathway");

        harness.assertOnBattlefield(player1, "Mistgate Pathway");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
    }
}
