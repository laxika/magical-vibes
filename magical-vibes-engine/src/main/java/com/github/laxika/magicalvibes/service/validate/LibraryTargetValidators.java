package com.github.laxika.magicalvibes.service.validate;

import com.github.laxika.magicalvibes.model.effect.ExileCardsWithSameNameEffect;
import com.github.laxika.magicalvibes.model.effect.MillBottomOfTargetLibraryConditionalTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.TargetValidationContext;
import com.github.laxika.magicalvibes.service.effect.TargetValidationService;
import com.github.laxika.magicalvibes.service.effect.ValidatesTarget;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LibraryTargetValidators {

    private final TargetValidationService tvs;

    @ValidatesTarget(MillEffect.class)
    public Optional<GameText> validateMill(TargetValidationContext ctx, MillEffect effect) {
        // Only the target-player recipient targets a player; controller / each-opponent take no
        // player target and must not have a player-target requirement forced on them.
        if (effect.player().declaresTarget()) {
            return tvs.checkTargetPlayer(ctx);
        }
        return Optional.empty();
    }

    @ValidatesTarget(RevealTopCardOfLibraryEffect.class)
    public Optional<GameText> validateRevealTopCardOfLibrary(TargetValidationContext ctx, RevealTopCardOfLibraryEffect effect) {
        // Only the target-player owner reveals someone else's top card; the controller's own
        // library takes no player target and must not have one forced on it.
        if (effect.player().declaresTarget()) {
            return tvs.checkTargetPlayer(ctx);
        }
        return Optional.empty();
    }

    @ValidatesTarget(ExileCardsWithSameNameEffect.class)
    public Optional<GameText> validateExileCardsWithSameName(TargetValidationContext ctx, ExileCardsWithSameNameEffect effect) {
        // Only a search for the chosen name declares the player searched.
        if (effect.permanents() == null && effect.cards() == null && effect.searched().declaresTarget()) {
            return tvs.checkTargetPlayer(ctx);
        }
        return Optional.empty();
    }

    @ValidatesTarget(MillBottomOfTargetLibraryConditionalTokenEffect.class)
    public Optional<GameText> validateMillBottomOfTargetLibraryConditionalToken(TargetValidationContext ctx) {
        return tvs.checkTargetPlayer(ctx);
    }
}
