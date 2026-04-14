package org.bezsahara.kittychat.bot

import org.bezsahara.kittybot.bot.action.route.KeyGeneratorAny
import org.bezsahara.kittybot.bot.dispatchers.AttrKey
import org.bezsahara.kittybot.bot.updates.HandlerContext
import org.bezsahara.kittybot.telegram.classes.core.update.Update
import org.bezsahara.kittychat.classes.Stage
import org.bezsahara.kittychat.classes.UserId

class RoutingStuff(val userAttr: AttrKey<UserId>) : KeyGeneratorAny<Stage> {
    override fun generate(
        update: Update,
        handlerContext: HandlerContext,
    ): Stage? {
        return handlerContext[userAttr]?.user?.stage
    }
}