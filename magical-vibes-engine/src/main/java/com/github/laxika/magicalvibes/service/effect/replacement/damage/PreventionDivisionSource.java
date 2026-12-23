package com.github.laxika.magicalvibes.service.effect.replacement.damage;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.DamagePortion;
import com.github.laxika.magicalvibes.model.replacement.ReplacementOption;
import com.github.laxika.magicalvibes.model.replacement.UndividedPrevention;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.replacement.ReplacementCandidateSource;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Asks whose damage a prevention effect prevents when it prevents only part of what several sources would deal at the
 * same time: the player, or the controller of the permanent, that the damage would be dealt to chooses (CR 615.7). One
 * source is decided at a time, each option an amount of its damage, and nothing else applies to the event until all of
 * it is divided.
 */
@Component
@RequiredArgsConstructor
public class PreventionDivisionSource implements ReplacementCandidateSource<DamageEvent> {

    private static final String FAMILY = "PreventionDivision";

    private final GameQueryService gameQueryService;

    @Override
    public Class<DamageEvent> eventType() {
        return DamageEvent.class;
    }

    @Override
    public List<ReplacementOption> applicable(GameData gameData, DamageEvent event) {
        UndividedPrevention undivided = event.undivided();
        if (undivided == null) {
            return List.of();
        }
        DamagePortion source = event.portions().get(undivided.nextPortion());
        int others = 0;
        List<DamagePortion> otherSources = new ArrayList<>();
        for (int i = event.nextPreventablePortion(undivided.nextPortion() + 1); i >= 0;
             i = event.nextPreventablePortion(i + 1)) {
            others += event.portions().get(i).amount();
            otherSources.add(event.portions().get(i));
        }
        List<ReplacementOption> options = new ArrayList<>();
        for (int prevented = Math.min(source.amount(), undivided.amount());
             prevented >= Math.max(0, undivided.amount() - others); prevented--) {
            // The applied keys only grow while the damage is divided, so no two divisions share a key.
            options.add(new ReplacementOption(FAMILY + ":" + event.appliedKeys().size() + ":" + prevented,
                    label(gameData, source, prevented, otherSources, undivided.amount() - prevented),
                    ReplacementOption.Kind.DIVISION, true));
        }
        return options;
    }

    /** "Prevent 3 damage from X and 2 from Y" when that leaves nothing to choose, "Prevent 3 damage from X" else. */
    private GameText label(GameData gameData, DamagePortion source, int prevented, List<DamagePortion> otherSources,
                           int left) {
        GameText.Builder label = GameText.builder().text("Prevent " + prevented + " damage from ")
                .ref(sourceName(gameData, source));
        if (otherSources.size() == 1) {
            label.text(" and " + left + " from ").ref(sourceName(gameData, otherSources.getFirst()));
        }
        return label.build();
    }

    private GameText.ObjectRef sourceName(GameData gameData, DamagePortion portion) {
        Permanent source = gameQueryService.findPermanentById(gameData, portion.sourceId());
        if (source == null) {
            source = portion.sourceSnapshot();
        }
        return source != null ? FaceDownVisibility.ref(gameData, source)
                : FaceDownVisibility.ref(gameData, portion.own().entry());
    }

    @Override
    public DamageEvent transform(GameData gameData, DamageEvent event, ReplacementOption option) {
        return event.withPreventedFromNext(Integer.parseInt(option.key().substring(option.key().lastIndexOf(':') + 1)));
    }

    @Override
    public ApplyResult<DamageEvent> apply(GameData gameData, DamageEvent event, ReplacementOption option) {
        return new ApplyResult.Applied<>(transform(gameData, event, option));
    }
}
