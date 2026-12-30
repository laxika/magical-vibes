package com.github.laxika.magicalvibes.architecture;

import com.github.laxika.magicalvibes.cards.c.ChokingVines;
import com.github.laxika.magicalvibes.cards.c.ConsumedByGreed;
import com.github.laxika.magicalvibes.cards.c.CrimePunishment;
import com.github.laxika.magicalvibes.cards.c.CruelAlliance;
import com.github.laxika.magicalvibes.cards.d.DefilerOfVigor;
import com.github.laxika.magicalvibes.cards.e.EliminateTheCompetition;
import com.github.laxika.magicalvibes.cards.e.Evangelize;
import com.github.laxika.magicalvibes.cards.f.FlameOfAnor;
import com.github.laxika.magicalvibes.cards.f.FoggySwampVisions;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GiantSpider;
import com.github.laxika.magicalvibes.cards.g.GraveExchange;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HeliodsIntervention;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.h.HuntedByTheFamily;
import com.github.laxika.magicalvibes.cards.i.Imperiosaur;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.SerraAngel;
import com.github.laxika.magicalvibes.cards.t.TorrentOfSouls;
import com.github.laxika.magicalvibes.cards.t.TrystansCommand;
import com.github.laxika.magicalvibes.cards.v.VolcanicOffering;
import com.github.laxika.magicalvibes.cards.w.WaterbendersRestoration;
import com.github.laxika.magicalvibes.cards.w.Wasteland;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.service.cast.CastStart;
import com.github.laxika.magicalvibes.service.spell.CastAnnouncer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A cast begun step by step from hand is asked every target its spell needs, those an opponent chooses included, only
 * among the legal ones and never more of them than its X lets it have (CR 601.2c), and stops for its payment whenever
 * its caster could still make the mana it needs (CR 601.2g).
 */
@CardUsed({ChokingVines.class, ConsumedByGreed.class, CrimePunishment.class, CruelAlliance.class, DefilerOfVigor.class,
        EliminateTheCompetition.class, Evangelize.class, FlameOfAnor.class, FoggySwampVisions.class, Forest.class,
        GiantSpider.class, GraveExchange.class, GrizzlyBears.class, HeliodsIntervention.class, HillGiant.class,
        HuntedByTheFamily.class, Imperiosaur.class, LlanowarElves.class, Ornithopter.class, Plains.class,
        SerraAngel.class, TorrentOfSouls.class, TrystansCommand.class, VolcanicOffering.class,
        WaterbendersRestoration.class, Wasteland.class})
@DisplayName("A cast from hand asks step by step for its targets and stops for a payment it could still make")
class HandTargetStepsTest extends BaseCardTest {

    @BeforeEach
    void playerOnesTurn() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
    }

    private void begin(Card spell) {
        harness.setHand(player1, List.of(spell));
        harness.beginCast(player1, CastStart.fromHand(0));
    }

    private Permanent put(Card card) {
        return harness.addToBattlefieldAndReturn(player1, card);
    }

    private Permanent putOpposing(Card card) {
        return harness.addToBattlefieldAndReturn(player2, card);
    }

    private PendingInteraction.PermanentChoice askedTarget() {
        return gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
    }

    private void assertAskedToPay() {
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).keys())
                .contains(CastAnnouncer.PAY);
        assertThat(gd.stack).isEmpty();
    }

    private StackEntry assertCast(Card spell) {
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack.getLast().getCard().getId()).isEqualTo(spell.getId());
        return gd.stack.getLast();
    }

    @Test
    @DisplayName("A mode whose option names its targets' filter is asked only what that filter lets it target")
    void modeOptionsFilter() {
        Permanent ornithopter = putOpposing(new Ornithopter());
        putOpposing(new GrizzlyBears());
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.RED, 2);

        FlameOfAnor flame = new FlameOfAnor();
        begin(flame);
        harness.handleListChoice(player1, "Destroy target artifact");

        assertThat(askedTarget().validIds()).containsExactly(ornithopter.getId());
        harness.handlePermanentChosen(player1, ornithopter.getId());
        assertThat(assertCast(flame).getTargetId()).isEqualTo(ornithopter.getId());
    }

    @Test
    @DisplayName("A mode that targets a player is asked among the players, whatever another mode targets")
    void modeThatTargetsAPlayer() {
        putOpposing(new Ornithopter());
        harness.addMana(player1, ManaColor.WHITE, 5);

        HeliodsIntervention intervention = new HeliodsIntervention();
        begin(intervention);
        harness.handleListChoice(player1, "Target player gains twice X life");
        harness.handleXValueChosen(player1, 3);

        assertThat(askedTarget().validIds()).containsExactlyInAnyOrder(player1.getId(), player2.getId());
        harness.handlePermanentChosen(player1, player1.getId());
        assertCast(intervention);
        harness.passBothPriorities();
        harness.assertLife(player1, 26);
    }

    @Test
    @DisplayName("The target of one mode is kept while another mode's graveyard cards are chosen")
    void keepsATargetBesideGraveyardCards() {
        Permanent spider = putOpposing(new GiantSpider());
        spider.tap();
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.GREEN, 3);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setGraveyard(player1, List.of(bears));

        TrystansCommand command = new TrystansCommand();
        begin(command);
        chooseModeStarting("Return one or two");
        chooseModeStarting("Creatures target player controls");
        harness.handlePermanentChosen(player1, player2.getId());
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        assertCast(command);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(spider.isTapped()).isFalse();
    }

    private void chooseModeStarting(String text) {
        harness.handleListChoice(player1, gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)
                .keys().stream().filter(key -> key.startsWith(text)).findFirst().orElseThrow());
    }

    @Test
    @DisplayName("An X that counts a spell's targets goes no higher than the targets there are")
    void xCappedByLegalTargets() {
        put(new GrizzlyBears());
        put(new HillGiant());
        putOpposing(new GrizzlyBears());
        harness.addMana(player1, ManaColor.BLUE, 10);

        begin(new WaterbendersRestoration());

        PendingInteraction.XValueChoice x = gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class);
        assertThat(x.maxValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("An X that counts target cards in graveyards goes no higher than the cards there are, in them all")
    void xCappedByGraveyardCards() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), new Plains()));
        harness.setGraveyard(player2, List.of(new HillGiant()));
        harness.addMana(player1, ManaColor.BLACK, 12);

        begin(new FoggySwampVisions());

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue()).isEqualTo(2);
    }

    @Test
    @DisplayName("The X of a split card's chosen half is asked, up to what the mana can pay of that half")
    void xOfASplitHalf() {
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.GREEN, 3);

        CrimePunishment punishment = new CrimePunishment();
        begin(punishment);
        PendingInteraction.ColorChoice modes = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        if (modes != null) {
            harness.handleListChoice(player1, modes.keys().stream().filter(key -> key.startsWith("Punishment"))
                    .findFirst().orElseThrow());
        }

        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue()).isEqualTo(4);
        harness.handleXValueChosen(player1, 4);
        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertCast(punishment);
    }

    @Test
    @DisplayName("The number of creatures a cost sacrifices is announced as the X its targets number, before them")
    void sacrificesForTargets() {
        Permanent bears = put(new GrizzlyBears());
        put(new LlanowarElves());
        Permanent giant = putOpposing(new HillGiant());
        harness.addMana(player1, ManaColor.BLACK, 5);

        EliminateTheCompetition eliminate = new EliminateTheCompetition();
        begin(eliminate);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.XValueChoice.class).maxValue()).isEqualTo(2);
        harness.handleXValueChosen(player1, 1);
        harness.handlePermanentChosen(player1, giant.getId());
        PendingInteraction.MultiPermanentChoice sacrifice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(((MultiPermanentChoiceContext.CastStepCosts) sacrifice.context()).minimum()).isEqualTo(1);
        assertThat(sacrifice.maxCount()).isEqualTo(1);
        harness.handleMultiplePermanentsChosen(player1, List.of(bears.getId()));

        assertCast(eliminate);
        harness.assertInGraveyard(player1, "Grizzly Bears");
        harness.passBothPriorities();
        harness.assertInGraveyard(player2, "Hill Giant");
    }

    @Test
    @DisplayName("Optional targets a spell's steps only read are asked like any other")
    void optionalTargetsOfAGroupAlone() {
        Permanent giant = putOpposing(new HillGiant());
        Permanent bears = putOpposing(new GrizzlyBears());
        harness.addMana(player1, ManaColor.BLUE, 7);

        HuntedByTheFamily hunted = new HuntedByTheFamily();
        begin(hunted);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .containsExactlyInAnyOrder(giant.getId(), bears.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(giant.getId(), bears.getId()));

        assertThat(assertCast(hunted).getTargetIds()).containsExactly(giant.getId(), bears.getId());
    }

    @Test
    @DisplayName("A target only a promised gift adds isn't asked of a caster who promised none")
    void noTargetOfAnUnpromisedGift() {
        harness.setGraveyard(player1, List.of(new GrizzlyBears()));
        putOpposing(new HillGiant());
        harness.addMana(player1, ManaColor.BLACK, 3);

        ConsumedByGreed greed = new ConsumedByGreed();
        begin(greed);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(assertCast(greed).getTargetId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("A card in a graveyard and a player are asked as the two targets they are, the player first")
    void playerThenGraveyardCard() {
        Card bears = new GrizzlyBears();
        Card giant = new HillGiant();
        harness.setGraveyard(player1, List.of(bears, giant));
        Permanent opposing = putOpposing(new GrizzlyBears());
        harness.addMana(player1, ManaColor.BLACK, 6);

        GraveExchange exchange = new GraveExchange();
        begin(exchange);
        assertThat(askedTarget().validIds()).containsExactlyInAnyOrder(player1.getId(), player2.getId());
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class).validCardIds())
                .containsExactlyInAnyOrder(bears.getId(), giant.getId());
        harness.handleMultipleCardsChosen(player1, List.of(giant.getId()));

        assertCast(exchange);
        harness.passBothPriorities();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(giant);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(opposing);
    }

    @Test
    @DisplayName("A spell whose graveyard target is optional may be cast with no card in the graveyard")
    void optionalGraveyardTarget() {
        put(new GrizzlyBears());
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.addMana(player1, ManaColor.RED, 2);
        TorrentOfSouls torrent = new TorrentOfSouls();
        harness.setHand(player1, List.of(torrent));

        assertThat(harness.getGameActionAvailabilityService().legalHandCasts(gd, player1.getId(),
                player1.getId(), gd.playerManaPools.get(player1.getId())))
                .anySatisfy(option -> assertThat(option.cardId()).isEqualTo(torrent.getId()));
        begin(torrent);
        harness.handlePermanentChosen(player1, player1.getId());

        assertCast(torrent);
    }

    @Test
    @DisplayName("An opponent is asked the target the spell has them choose, before the caster pays")
    void opponentChoosesTheTarget() {
        Permanent own = put(new HillGiant());
        Permanent bears = putOpposing(new GrizzlyBears());
        Permanent angel = putOpposing(new SerraAngel());
        for (int i = 0; i < 5; i++) {
            put(new Plains());
        }

        Evangelize evangelize = new Evangelize();
        begin(evangelize);
        harness.handlePermanentChosen(player1, player2.getId());
        assertThat(askedTarget().playerId()).isEqualTo(player2.getId());
        assertThat(askedTarget().validIds()).containsExactlyInAnyOrder(bears.getId(), angel.getId())
                .doesNotContain(own.getId());
        harness.handlePermanentChosen(player2, bears.getId());

        assertAskedToPay();
        harness.addMana(player1, ManaColor.WHITE, 5);
        harness.handleListChoice(player1, CastAnnouncer.PAY);
        StackEntry spell = assertCast(evangelize);
        assertThat(spell.getTargetId()).isEqualTo(bears.getId());
        assertThat(spell.getOpponentChosenTargetPlayerId()).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("The caster chooses their own targets, then the opponent theirs")
    void casterThenOpponent() {
        Permanent land = putOpposing(new Wasteland());
        Permanent otherLand = putOpposing(new Wasteland());
        Permanent bears = putOpposing(new GrizzlyBears());
        Permanent giant = putOpposing(new HillGiant());
        harness.addMana(player1, ManaColor.RED, 5);

        VolcanicOffering offering = new VolcanicOffering();
        begin(offering);
        harness.handlePermanentChosen(player1, land.getId());
        harness.handlePermanentChosen(player1, giant.getId());
        while (gd.interaction.activeInteraction() != null) {
            PendingInteraction.PermanentChoice asked = askedTarget();
            UUID choice = asked.playerId().equals(player1.getId()) ? player2.getId()
                    : asked.validIds().contains(otherLand.getId()) ? otherLand.getId() : bears.getId();
            harness.handlePermanentChosen(asked.playerId().equals(player1.getId()) ? player1 : player2, choice);
        }

        assertThat(assertCast(offering).getTargetIds())
                .containsExactly(land.getId(), otherLand.getId(), giant.getId(), bears.getId());
    }

    @Test
    @DisplayName("Attackers become blocked only if they weren't, but an already blocked one may be the target too")
    void blockedAttackerIsATarget() {
        Permanent attacker = put(new HillGiant());
        attacker.setAttacking(true);
        Permanent unblocked = put(new GrizzlyBears());
        unblocked.setAttacking(true);
        Permanent blocker = putOpposing(new GrizzlyBears());
        blocker.setBlocking(true);
        blocker.addBlockingTargetId(attacker.getId());
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.addMana(player1, ManaColor.GREEN, 3);

        begin(new ChokingVines());
        harness.handleXValueChosen(player1, 1);

        assertThat(askedTarget().validIds()).containsExactlyInAnyOrder(attacker.getId(), unblocked.getId());
    }

    @Test
    @DisplayName("A target only teamwork allows is offered to a caster who can pay it, who then has to")
    void teamworkTarget() {
        Permanent angel = putOpposing(new SerraAngel());
        Permanent bears = putOpposing(new GrizzlyBears());
        Permanent own = put(new GrizzlyBears());
        harness.addMana(player1, ManaColor.BLACK, 10);

        CruelAlliance alliance = new CruelAlliance();
        begin(alliance);
        assertThat(askedTarget().validIds()).contains(angel.getId(), bears.getId());
        harness.handlePermanentChosen(player1, angel.getId());

        if (gd.interaction.activeInteraction() != null) {
            harness.handleMultiplePermanentsChosen(player1, List.of(own.getId()));
        }
        assertCast(alliance);
        assertThat(own.isTapped()).isTrue();
    }

    @Test
    @DisplayName("A target only teamwork allows isn't offered to a caster who can't pay it")
    void noTeamworkTargetWithoutCreatures() {
        putOpposing(new SerraAngel());
        Permanent bears = putOpposing(new GrizzlyBears());
        harness.addMana(player1, ManaColor.BLACK, 10);

        begin(new CruelAlliance());

        assertThat(askedTarget().validIds()).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("A spell only basic lands' mana may pay for stops for its payment while there is a basic land to tap")
    void basicLandManaIsAskedFor() {
        for (int i = 0; i < 4; i++) {
            put(new Forest());
        }

        begin(new Imperiosaur());

        assertAskedToPay();
    }

    @Test
    @DisplayName("A spell part of whose coloured mana may be paid with life is begun with only the rest payable")
    void lifeForAColouredSymbol() {
        put(new DefilerOfVigor());
        put(new Forest());
        LlanowarElves elves = new LlanowarElves();

        begin(elves);

        while (gd.interaction.activeInteraction() instanceof PendingInteraction.ColorChoice asked
                && !asked.keys().contains(CastAnnouncer.PAY)) {
            harness.handleListChoice(player1, asked.keys().getFirst());
        }
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }
}
