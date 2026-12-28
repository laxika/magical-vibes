package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.FirdochCore;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BasriTomorrowsChampion.class, BrimazKingOfOreskos.class, FirdochCore.class, GrizzlyBears.class})
class BasriTomorrowsChampionTest extends BaseCardTest {

    @Test
    @DisplayName("Exerted ability creates a lifelink Cat token")
    void exertedAbilityCreatesCatToken() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        Permanent basri = addCreatureReady(player1, new BasriTomorrowsChampion());
        harness.addMana(player1, ManaColor.WHITE, 1);

        int basriIndex = gd.playerBattlefields.get(player1.getId()).indexOf(basri);
        harness.activateAbility(player1, basriIndex, 0, null, null);
        harness.passBothPriorities();

        Permanent cat = findPermanent(player1, "Cat");
        assertThat(cat.getCard().getColor()).isEqualTo(CardColor.WHITE);
        assertThat(cat.getCard().getSubtypes()).contains(CardSubtype.CAT);
        assertThat(cat.getCard().getPower()).isEqualTo(1);
        assertThat(cat.getCard().getToughness()).isEqualTo(1);
        assertThat(cat.getCard().getKeywords()).contains(Keyword.LIFELINK);
        assertThat(basri.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, basri.getId())).isGreaterThan(0);
    }

    @Test
    @DisplayName("Cycling grants your Cats hexproof and indestructible and draws")
    void cyclingProtectsCatsAndDraws() {
        harness.setHand(player1, List.of(new BasriTomorrowsChampion()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        Permanent ownCat = addCreatureReady(player1, new BrimazKingOfOreskos());
        Permanent ownNonCat = addCreatureReady(player1, new GrizzlyBears());
        Permanent opponentCat = addCreatureReady(player2, new BrimazKingOfOreskos());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, ownCat, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownCat, Keyword.INDESTRUCTIBLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, ownNonCat, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, ownNonCat, Keyword.INDESTRUCTIBLE)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentCat, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, opponentCat, Keyword.INDESTRUCTIBLE)).isFalse();
        harness.assertInGraveyard(player1, "Basri, Tomorrow's Champion");
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Exert is paid before the token ability resolves")
    void exertIsPaidOnActivation() {
        Permanent basri = addCreatureReady(player1, new BasriTomorrowsChampion());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(basri.isTapped()).isTrue();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, basri.getId())).isEqualTo(1);
        assertThat(gd.playerBattlefields.get(player1.getId())).containsExactly(basri);
    }

    @Test
    @DisplayName("Cycling protection resolves separately before drawing the card")
    void cyclingProtectionResolvesBeforeDraw() {
        harness.setHand(player1, List.of(new BasriTomorrowsChampion()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        Permanent cat = addCreatureReady(player1, new BrimazKingOfOreskos());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.assertInGraveyard(player1, "Basri, Tomorrow's Champion");
        harness.assertNotInHand(player1, "Grizzly Bears");
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, cat, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, cat, Keyword.INDESTRUCTIBLE)).isTrue();
        harness.assertNotInHand(player1, "Grizzly Bears");

        harness.passBothPriorities();
        harness.assertInHand(player1, "Grizzly Bears");
    }

    @Test
    @DisplayName("Exert skips only the controller's next untap step")
    void exertSkipsOneUntapStep() {
        Permanent basri = addCreatureReady(player1, new BasriTomorrowsChampion());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        harness.performUntapStep(player2);
        assertThat(basri.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(basri.isTapped()).isTrue();
        harness.performUntapStep(player1);
        assertThat(basri.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Cycling protection expires at end of turn")
    void cyclingProtectionExpires() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.setHand(player1, List.of(new BasriTomorrowsChampion()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        Permanent cat = addCreatureReady(player1, new BrimazKingOfOreskos());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.passBothPriorities();
        assertThat(gqs.hasKeyword(gd, cat, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, cat, Keyword.INDESTRUCTIBLE)).isTrue();

        harness.passUntilWithNoAttackers(player2, TurnStep.UPKEEP);

        assertThat(gqs.hasKeyword(gd, cat, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, cat, Keyword.INDESTRUCTIBLE)).isFalse();
    }

    @Test
    @DisplayName("Cycling protects a noncreature Cat, which keeps the protection when it becomes a creature")
    void cyclingProtectsNoncreatureCat() {
        harness.setHand(player1, List.of(new BasriTomorrowsChampion()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        Permanent core = addCreatureReady(player1, new FirdochCore());
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.addMana(player1, ManaColor.COLORLESS, 4);
        harness.activateAbility(player1, 0, 1, null, null);
        harness.passBothPriorities();

        assertThat(gqs.isCreature(gd, core)).isTrue();
        assertThat(gqs.hasKeyword(gd, core, Keyword.HEXPROOF)).isTrue();
        assertThat(gqs.hasKeyword(gd, core, Keyword.INDESTRUCTIBLE)).isTrue();
    }

    @Test
    @DisplayName("The token ability can't be activated while Basri is summoning sick")
    void tokenAbilityNeedsNoSummoningSickness() {
        Permanent basri = harness.addToBattlefieldAndReturn(player1, new BasriTomorrowsChampion());
        basri.setSummoningSick(true);
        harness.addMana(player1, ManaColor.WHITE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(basri.isTapped()).isFalse();
        assertThat(WaitingEffects.nextUntapStepsSkipped(gd, basri.getId())).isZero();
    }

    @Test
    @DisplayName("Cycling without Cats still draws and does not protect later Cats")
    void cyclingWithoutCatsDoesNotProtectLaterCats() {
        harness.setHand(player1, List.of(new BasriTomorrowsChampion()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertInHand(player1, "Grizzly Bears");
        Permanent laterCat = addCreatureReady(player1, new BrimazKingOfOreskos());
        assertThat(gqs.hasKeyword(gd, laterCat, Keyword.HEXPROOF)).isFalse();
        assertThat(gqs.hasKeyword(gd, laterCat, Keyword.INDESTRUCTIBLE)).isFalse();
    }
}
