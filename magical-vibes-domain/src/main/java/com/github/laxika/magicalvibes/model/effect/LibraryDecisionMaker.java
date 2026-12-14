package com.github.laxika.magicalvibes.model.effect;

/** Which player decides the order of cards in a library-inspection effect. */
public enum LibraryDecisionMaker {
    /** The controller of the spell or ability, whoever's library it is. */
    CONTROLLER,
    /** The targeted player. */
    TARGET_PLAYER,
    /** The player whose library it is ("an opponent scries 2"). */
    LIBRARY_OWNER
}
