package org.bezsahara.kittychat.classes

import org.bezsahara.kittybot.bot.updates.HandlerContext
import org.bezsahara.kittychat.bot.userIdKey

val HandlerContext.userId: UserId get() = get(userIdKey) ?: error("UserId not found")