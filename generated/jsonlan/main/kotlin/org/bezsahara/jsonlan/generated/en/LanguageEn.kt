package org.bezsahara.jsonlan.generated.en

import org.bezsahara.jsonlan.generated.Comm
import org.bezsahara.jsonlan.generated.Language

class LanguageEn : Language() {
    override val youAreRegistered: String get() = "Now you are registered!"
    
    override val wrongPass: String get() = "Wrong password!"
    
    override val wrongRegistration: String get() = "You need to register first to interact with the bot. Send `/start [pass]`"
    
    override fun aboutMe(name: String?, id: Long, now: Long, max: Long): String = "Hi, ${name}. Your id: ${id}. Tokens left: ${now}/${max}"
    
    override val changeLangQ: String get() = "Choose which language you want!"
    
    override val langName: String get() = "English"
    
    override val newLang: String get() = "Changed to English"
    
    override val convNotStarted: String get() = "You do not have an active conversation! Start it with /talk"
    
    override val groupMediaNotSupported: String get() = "Several images in one message are not supported! Send one photo per message."
    
    override val generatingResp: String get() = "AI is generating response, wait ...."
    
    override val cancel: String get() = "Cancel"
    
    override val cannotCancelResp: String get() = "Cannot cancel this response!"
    
    override val cancelled: String get() = "Response cancelled!"
    
    override val respInProgress: String get() = "You need to wait until response is created! You can cancel it if u want"
    
    override val thinkEnabled: String get() = "You enabled thinking mode. To cancel it send /cancel_think"
    
    override val thinkCancelled: String get() = "You cancelled thinking mode."
    
    override val respCancelTry: String get() = "There is nothing to cancel"
    
    override val commands: List<Comm> = listOf(CommEn(), CommEn2(), CommEn3(), CommEn4(), CommEn5())
    
    override val convAlreadyStarted: String get() = "You already have an active conversation! You can cancel it with /stop"
    
    override val convBegin: String get() = "Conversation began, send messages or photos (up to 3 per message). And patently wait for AI replies!"
    
    override val convStop: String get() = "Conversation is stopped! To restart it send /talk"
    
    override val outOfTokens: String get() = "You have used up your tokens! Come back later."
}