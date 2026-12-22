package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.FolkOfAnHavva;
import com.github.laxika.magicalvibes.cards.p.PrimalOrder;
import com.github.laxika.magicalvibes.cards.s.SleightOfMind;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

@CardUsed({AnHavvaInn.class, AnabaAncestor.class, FolkOfAnHavva.class, PrimalOrder.class, SleightOfMind.class})
class AnHavvaInnTest extends BaseCardTest {

    @Test
    @DisplayName("Gains 1 life when no green creatures are on the battlefield")
    void gainsOneWithNoGreenCreatures() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player2, new AnabaAncestor());

        harness.castFromHand(player1, new AnHavvaInn(), "{1}{G}{G}");
        harness.passBothPriorities();

        harness.assertLife(player1, 21);
    }

    @Test
    @DisplayName("Counts green creatures on every battlefield, plus one")
    void countsGreenCreaturesOnAllBattlefields() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new FolkOfAnHavva());
        harness.addToBattlefield(player1, new FolkOfAnHavva());
        harness.addToBattlefield(player2, new FolkOfAnHavva());
        harness.addToBattlefield(player2, new AnabaAncestor());

        harness.castFromHand(player1, new AnHavvaInn(), "{1}{G}{G}");
        harness.passBothPriorities();

        harness.assertLife(player1, 24);
    }

    @Test
    @DisplayName("Counts green creatures when the spell resolves")
    void countsGreenCreaturesAtResolution() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new FolkOfAnHavva());

        harness.castFromHand(player1, new AnHavvaInn(), "{1}{G}{G}");
        harness.addToBattlefield(player2, new FolkOfAnHavva());
        harness.passBothPriorities();

        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("Ignores green noncreatures and creatures outside the battlefield")
    void countsOnlyGreenCreaturesOnTheBattlefield() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addToBattlefield(player1, new PrimalOrder());
        harness.addToBattlefield(player2, new PrimalOrder());
        harness.addToBattlefield(player2, new FolkOfAnHavva());
        harness.setHand(player2, List.of(new FolkOfAnHavva()));
        harness.setGraveyard(player1, List.of(new FolkOfAnHavva()));
        harness.setExile(player2, List.of(new FolkOfAnHavva()));

        harness.castFromHand(player1, new AnHavvaInn(), "{1}{G}{G}");
        harness.passBothPriorities();

        harness.assertLife(player1, 22);
        harness.assertLife(player2, 20);
    }

    @Test
    @CardUsed({AnHavvaInn.class, AnabaAncestor.class, FolkOfAnHavva.class, SleightOfMind.class})
    @DisplayName("Changing green to red in the spell's text makes it count red creatures instead of green ones")
    void textChangedSpellCountsTheNewColor() {
        harness.setLife(player1, 20);
        harness.addToBattlefield(player1, new FolkOfAnHavva());
        harness.addToBattlefield(player1, new AnabaAncestor());
        harness.addToBattlefield(player2, new AnabaAncestor());

        harness.castFromHand(player1, new AnHavvaInn(), "{1}{G}{G}");
        UUID spellId = gd.stack.getFirst().getCard().getId();
        harness.setHand(player1, List.of(new SleightOfMind()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, spellId);
        harness.handleListChoice(player1, "GREEN");
        harness.handleListChoice(player1, "RED");
        harness.passBothPriorities();

        harness.assertLife(player1, 23);
    }
}
