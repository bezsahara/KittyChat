package org.bezsahara.jsonlan.generated

abstract class Language {
    abstract val youAreRegistered: String
    abstract val wrongPass: String
    abstract val wrongRegistration: String
    abstract fun aboutMe(name: String?, id: Long, now: Long, max: Long): String
    abstract val changeLangQ: String
    abstract val langName: String
    abstract val newLang: String
    abstract val convNotStarted: String
    abstract val groupMediaNotSupported: String
    abstract val generatingResp: String
    abstract val cancel: String
    abstract val cannotCancelResp: String
    abstract val cancelled: String
    abstract val respInProgress: String
    abstract val thinkEnabled: String
    abstract val thinkCancelled: String
    abstract val respCancelTry: String
    abstract val commands: List<Comm>
    abstract val convAlreadyStarted: String
    abstract val convBegin: String
    abstract val convStop: String
    abstract val outOfTokens: String
}

abstract class Comm {
    abstract val name: String
    abstract val des: String
}