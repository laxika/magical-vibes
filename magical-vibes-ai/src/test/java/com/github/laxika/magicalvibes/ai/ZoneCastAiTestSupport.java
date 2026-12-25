package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.cards.a.AuguryRaven;
import com.github.laxika.magicalvibes.cards.b.BolassCitadel;
import com.github.laxika.magicalvibes.cards.b.BonecrusherGiant;
import com.github.laxika.magicalvibes.cards.c.CrucibleOfWorlds;
import com.github.laxika.magicalvibes.cards.f.Firebolt;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.f.FutureSight;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.k.KazanduMammoth;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromTopOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.layer.FloatingContinuousEffect;
import com.github.laxika.magicalvibes.testutil.GameTestHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/** The casts from other zones than a hand every AI difficulty makes in a real game, from its own second main phase. */
abstract class ZoneCastAiTestSupport {

    protected GameTestHarness harness;
    protected Player player1;
    protected Player player2;
    protected GameData gd;
    protected AiDecisionEngine ai;

    @BeforeEach
    void playerOnesSecondMainPhase() {
        harness = new GameTestHarness();
        player1 = harness.getPlayer1();
        player2 = harness.getPlayer2();
        gd = harness.getGameData();
        harness.skipMulligan();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.setLibrary(player1, List.of(new Forest(), new Forest(), new Forest()));
        harness.setLibrary(player2, List.of(new Forest(), new Forest(), new Forest()));
        ai = createAi();
        turnTo(TurnStep.POSTCOMBAT_MAIN);
    }

    /** The AI under test, playing for {@link #player1}. */
    protected abstract AiDecisionEngine createAi();

    protected void turnTo(TurnStep step) {
        harness.forceActivePlayer(player1);
        harness.forceStep(step);
        harness.clearPriorityPassed();
    }

    protected void lands(int count, Supplier<Card> land) {
        for (int i = 0; i < count; i++) {
            harness.addToBattlefield(player1, land.get());
        }
    }

    /** Lets the AI act once: it takes its priority and answers what its action asks. */
    protected void act() {
        ai.handleEvent(AiDecisionKind.GAME_STATE);
        answer();
    }

    protected void answer() {
        for (int i = 0; i < 20 && gd.interaction.activeInteraction() != null
                && player1.getId().equals(gd.interaction.activeInteraction().decidingPlayerId()); i++) {
            ai.handleEvent(AiDecisionKind.INTERACTION);
        }
    }

    protected void mayPlayFromExile(Card card, Duration duration) {
        gd.addToExile(player1.getId(), card);
        gd.grantExilePlayPermission(card.getId(), new ExilePlayPermissionEffect(player1.getId()), null,
                player1.getId(), duration);
    }

    protected List<UUID> cardsOnStack() {
        return gd.stack.stream().map(StackEntry::getCard).map(Card::getId).toList();
    }

    @Test
    @DisplayName("Casts a sorcery with flashback from its graveyard at the opponent's creature")
    void castsAFlashbackSorcery() {
        lands(5, Mountain::new);
        Firebolt firebolt = new Firebolt();
        harness.setGraveyard(player1, List.of(new Forest(), firebolt));
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());

        act();

        assertThat(cardsOnStack()).containsExactly(firebolt.getId());
        assertThat(gd.stack.getFirst().getTargetId()).isEqualTo(bears.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).hasSize(1);
    }

    @Test
    @DisplayName("Casts a foretold card from exile")
    void castsAForetoldCard() {
        AuguryRaven raven = new AuguryRaven();
        harness.setHand(player1, List.of(raven));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.foretell(player1, 0);
        gd.turnNumber++;
        turnTo(TurnStep.POSTCOMBAT_MAIN);
        lands(4, Island::new);

        act();

        assertThat(cardsOnStack()).containsExactly(raven.getId());
    }

    @Test
    @DisplayName("Casts a creature card from exile after its Adventure")
    void castsACreatureAfterItsAdventure() {
        BonecrusherGiant giant = new BonecrusherGiant();
        mayPlayFromExile(giant, Duration.PERMANENT);
        lands(3, Mountain::new);

        act();

        assertThat(cardsOnStack()).containsExactly(giant.getId());
    }

    @Test
    @DisplayName("Pays life to cast the top card of its library while it can spare it")
    void castsTheTopCardForLife() {
        harness.addToBattlefield(player1, new BolassCitadel());
        HillGiant giant = new HillGiant();
        harness.setLibrary(player1, List.of(giant, new Forest()));

        act();

        assertThat(cardsOnStack()).containsExactly(giant.getId());
        harness.assertLife(player1, 16);
    }

    @Test
    @DisplayName("Doesn't pay the life that would put it within reach of the opponent's creatures")
    void keepsTheLifeItNeeds() {
        harness.addToBattlefield(player1, new BolassCitadel());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setLibrary(player1, List.of(new HillGiant(), new Forest()));
        harness.setLife(player1, 6);

        act();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 6);
    }

    @Test
    @DisplayName("Never casts a top card it can't see")
    void leavesAHiddenTopCard() {
        lands(2, Forest::new);
        GrizzlyBears bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(bears, new Forest()));
        gd.addFloatingEffect(FloatingContinuousEffect.onPlayer(null, null, player1.getId(),
                AllowCastFromTopOfLibraryEffect.anySpell(), player1.getId(), Duration.PERMANENT));

        act();
        assertThat(gd.stack).isEmpty();

        turnTo(TurnStep.POSTCOMBAT_MAIN);
        harness.setLibrary(player1, List.of(bears, new Forest()));
        harness.addToBattlefield(player1, new FutureSight());
        act();
        assertThat(cardsOnStack()).containsExactly(bears.getId());
    }

    @Test
    @DisplayName("Doesn't begin a cast it gave up again in the same step")
    void doesntRepeatACastItGaveUp() {
        lands(5, Mountain::new);
        Firebolt firebolt = new Firebolt();
        harness.setGraveyard(player1, List.of(firebolt));
        harness.addToBattlefield(player2, new GrizzlyBears());

        AiDecisionEngine.ZoneCast cast = ai.castableZoneCasts(gd,
                ai.manaManager.buildVirtualManaPool(gd, player1.getId()), false).getFirst();
        gd.playerBattlefields.get(player1.getId()).forEach(Permanent::tap);
        assertThat(ai.beginZoneCast(gd, cast, List.of())).isFalse();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(firebolt);

        gd.playerBattlefields.get(player1.getId()).forEach(Permanent::untap);
        ai.handleEvent(AiDecisionKind.GAME_STATE);
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).containsExactly(firebolt);

        gd.turnNumber += 2;
        turnTo(TurnStep.POSTCOMBAT_MAIN);
        act();
        assertThat(cardsOnStack()).containsExactly(firebolt.getId());
    }

    private boolean onBattlefield(Card card) {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .anyMatch(permanent -> permanent.getOriginalCard().getId().equals(card.getId()));
    }

    @Test
    @DisplayName("Plays a land from its graveyard, and no second land once its land play is used")
    void playsALandFromTheGraveyard() {
        harness.addToBattlefield(player1, new CrucibleOfWorlds());
        Forest forest = new Forest();
        Forest second = new Forest();
        harness.setGraveyard(player1, List.of(new GrizzlyBears(), forest, second));
        Mountain inHand = new Mountain();
        harness.setHand(player1, List.of(inHand));

        act();
        assertThat(onBattlefield(forest)).isTrue();

        turnTo(TurnStep.POSTCOMBAT_MAIN);
        act();
        assertThat(onBattlefield(second)).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(inHand);
    }

    @Test
    @DisplayName("Plays the land on top of its library before one from its graveyard")
    void playsTheTopLandOfTheLibrary() {
        harness.addToBattlefield(player1, new BolassCitadel());
        harness.addToBattlefield(player1, new CrucibleOfWorlds());
        Forest inGraveyard = new Forest();
        harness.setGraveyard(player1, List.of(inGraveyard));
        Forest top = new Forest();
        harness.setLibrary(player1, List.of(top, new Forest()));

        act();

        assertThat(onBattlefield(top)).isTrue();
        assertThat(onBattlefield(inGraveyard)).isFalse();
    }

    @Test
    @DisplayName("Plays the land in exile whose permission ends this turn before any other")
    void playsALandFromExile() {
        harness.addToBattlefield(player1, new BolassCitadel());
        Mountain staying = new Mountain();
        mayPlayFromExile(staying, Duration.PERMANENT);
        Mountain thisTurn = new Mountain();
        mayPlayFromExile(thisTurn, Duration.UNTIL_END_OF_TURN);
        harness.setHand(player1, List.of(new Mountain()));

        act();

        assertThat(onBattlefield(thisTurn)).isTrue();
        assertThat(onBattlefield(staying)).isFalse();
    }

    @Test
    @DisplayName("Plays a land from its hand rather than give up the spell of a modal double-faced card in exile")
    void playsAnotherLandBeforeALandFace() {
        KazanduMammoth mammoth = new KazanduMammoth();
        mayPlayFromExile(mammoth, Duration.PERMANENT);
        Mountain inHand = new Mountain();
        harness.setHand(player1, List.of(inHand));

        act();

        assertThat(onBattlefield(inHand)).isTrue();
        assertThat(onBattlefield(mammoth)).isFalse();
    }

    @Test
    @DisplayName("Plays a modal double-faced card in exile as a land without another land to play")
    void playsALandFace() {
        KazanduMammoth mammoth = new KazanduMammoth();
        mayPlayFromExile(mammoth, Duration.PERMANENT);

        act();

        assertThat(onBattlefield(mammoth)).isTrue();
        assertThat(gd.stack).isEmpty();
    }
}
