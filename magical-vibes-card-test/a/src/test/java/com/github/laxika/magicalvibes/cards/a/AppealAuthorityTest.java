package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.testutil.PermanentGrants;
import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AppealAuthority.class, GrizzlyBears.class, Forest.class})
class AppealAuthorityTest extends BaseCardTest {

    @Test
    @DisplayName("Appeal gives target +X/+X and trample where X = creatures you control")
    void appealPumpsAndGrantsTrample() {
        Permanent own1 = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent own2 = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.addToBattlefield(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveSorcery(player1, 0, own1.getId());

        // X = 2 (own1 + own2); opponent creature ignored
        assertThat(PermanentGrants.powerBoostOf(gd, own1)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, own1)).isEqualTo(2);
        assertThat(gqs.hasKeyword(gd, own1, Keyword.TRAMPLE)).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, own2)).isEqualTo(0);
        assertThat(gqs.hasKeyword(gd, own2, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Appeal boost and trample wear off at end of turn")
    void appealEffectsWearOffAtEndOfTurn() {
        Permanent target = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(0);
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isFalse();
    }

    @Test
    @DisplayName("Appeal cannot target a non-creature")
    void appealCannotTargetNonCreature() {
        Permanent land = harness.addToBattlefieldAndReturn(player1, new Forest());
        harness.setHand(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, land.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Authority taps two opponent creatures and grants vigilance, then exiles")
    void authorityTapsGrantsVigilanceAndExiles() {
        Permanent opp1 = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent opp2 = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castFlashback(player1, 0, List.of(opp1.getId(), opp2.getId()));
        harness.passBothPriorities();

        assertThat(opp1.isTapped()).isTrue();
        assertThat(opp2.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, own, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, opp1, Keyword.VIGILANCE)).isFalse();

        GameData gd = harness.getGameData();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .noneMatch(c -> c.getName().equals("Appeal // Authority"));
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(c -> c.getName().equals("Appeal // Authority"));
    }

    @Test
    @DisplayName("Authority may tap zero creatures and still grants vigilance")
    void authorityWithZeroTargetsStillGrantsVigilance() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castFlashback(player1, 0, List.of());
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, own, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Authority cannot target your own creature")
    void authorityCannotTargetOwnCreature() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, List.of(own.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("opponent");
    }

    @Test
    @DisplayName("Authority vigilance wears off at end of turn")
    void authorityVigilanceWearsOffAtEndOfTurn() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castFlashback(player1, 0, List.of());
        harness.passBothPriorities();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, own, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("Authority requires sorcery timing")
    void authorityRequiresSorceryTiming() {
        Permanent opp = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, List.of(opp.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("sorcery-speed");
    }

    @Test
    @CardUsed({Cancel.class})
    @DisplayName("Authority is exiled when it is countered")
    void counteredAuthorityIsExiled() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        AppealAuthority card = new AppealAuthority();
        harness.setGraveyard(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castFlashback(player1, 0, List.of(opponent.getId()));
        UUID spellId = gd.stack.getFirst().getCard().getId();
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, spellId);

        assertThat(gd.stack).isEmpty();
        assertThat(opponent.isTapped()).isFalse();
        assertThat(gqs.hasKeyword(gd, own, Keyword.VIGILANCE)).isFalse();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(card);
    }

    @Test
    @DisplayName("Authority's mana cost can't be paid to cast the card from hand")
    void authorityCannotBeCastFromHand() {
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castSorcery(player1, 0, opponent.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        assertThat(opponent.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Appeal can target an opponent's creature and grants trample even when X is 0")
    void appealCanTargetOpponentCreatureWithNoCreaturesOfYourOwn() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castAndResolveSorcery(player1, 0, target.getId());

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isZero();
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isZero();
        assertThat(gqs.hasKeyword(gd, target, Keyword.TRAMPLE)).isTrue();
    }

    @Test
    @DisplayName("Appeal counts your creatures as it resolves and X doesn't change afterwards")
    void appealCountsCreaturesOnResolutionAndKeepsThatBoost() {
        Permanent target = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.setHand(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castSorcery(player1, 0, target.getId());
        harness.addToBattlefield(player1, new GrizzlyBears());
        harness.passBothPriorities();

        assertThat(PermanentGrants.powerBoostOf(gd, target)).isEqualTo(2);
        assertThat(PermanentGrants.toughnessBoostOf(gd, target)).isEqualTo(2);
        gd.playerBattlefields.get(player1.getId()).clear();
        assertThat(gqs.getEffectivePower(gd, target)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, target)).isEqualTo(4);
    }

    @Test
    @DisplayName("Authority with every target gone grants no vigilance and is still exiled")
    void authorityWithAllTargetsGoneDoesNotGrantVigilanceAndStillExiles() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        AppealAuthority card = new AppealAuthority();
        harness.setGraveyard(player1, List.of(card));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castFlashback(player1, 0, List.of(opponent.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(opponent);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, own, Keyword.VIGILANCE)).isFalse();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(card);
    }

    @Test
    @DisplayName("Authority with one of two targets gone taps the other and grants vigilance")
    void authorityWithOneRemainingTargetStillResolves() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castFlashback(player1, 0, List.of(first.getId(), second.getId()));
        gd.playerBattlefields.get(player2.getId()).remove(first);
        harness.passBothPriorities();

        assertThat(second.isTapped()).isTrue();
        assertThat(gqs.hasKeyword(gd, own, Keyword.VIGILANCE)).isTrue();
    }

    @Test
    @DisplayName("Authority cannot target more than two creatures")
    void authorityCannotTargetMoreThanTwoCreatures() {
        Permanent first = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent second = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        Permanent third = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0,
                List.of(first.getId(), second.getId(), third.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Authority cannot target an opponent's land")
    void authorityCannotTargetAnOpponentLand() {
        Permanent land = harness.addToBattlefieldAndReturn(player2, new Forest());
        harness.setGraveyard(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.castFlashback(player1, 0, List.of(land.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Authority doesn't grant vigilance to creatures that enter after it resolves")
    void authorityDoesNotGrantVigilanceToCreaturesEnteringLater() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        harness.setGraveyard(player1, List.of(new AppealAuthority()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.castFlashback(player1, 0, List.of());
        harness.passBothPriorities();

        Permanent later = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());

        assertThat(gqs.hasKeyword(gd, own, Keyword.VIGILANCE)).isTrue();
        assertThat(gqs.hasKeyword(gd, later, Keyword.VIGILANCE)).isFalse();
    }

    @Test
    @DisplayName("The same card can be cast as Appeal from hand and then as Authority from the graveyard")
    void appealThenAuthorityUsesBothFacesAndExilesThePhysicalCard() {
        Permanent own = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Permanent opponent = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        AppealAuthority card = new AppealAuthority();
        harness.setHand(player1, List.of(card));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.castAndResolveSorcery(player1, 0, own.getId());
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(card);
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(card);

        harness.castAndResolveFlashback(player1, 0, opponent.getId());

        assertThat(opponent.isTapped()).isTrue();
        assertThat(PermanentGrants.powerBoostOf(gd, own)).isEqualTo(1);
        assertThat(gqs.hasKeyword(gd, own, Keyword.TRAMPLE)).isTrue();
        assertThat(gqs.hasKeyword(gd, own, Keyword.VIGILANCE)).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(card);
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(card);
    }
}
