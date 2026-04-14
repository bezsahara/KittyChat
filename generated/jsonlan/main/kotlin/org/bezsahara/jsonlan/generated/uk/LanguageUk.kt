package org.bezsahara.jsonlan.generated.uk

import org.bezsahara.jsonlan.generated.Comm
import org.bezsahara.jsonlan.generated.Language

class LanguageUk : Language() {
    override val youAreRegistered: String get() = "Тепер ви зареєстровані!"
    
    override val wrongPass: String get() = "Неправильний пароль!"
    
    override val wrongRegistration: String get() = "Спочатку потрібно зареєструватися, щоб взаємодіяти з ботом. Надішліть `/start [pass]`"
    
    override fun aboutMe(name: String?, id: Long, now: Long, max: Long): String = "Привіт, ${name}. Ваш id: ${id}. Залишилось токенів: ${now}/${max}"
    
    override val changeLangQ: String get() = "Оберіть мову!"
    
    override val langName: String get() = "Українська"
    
    override val newLang: String get() = "Змінено на українську"
    
    override val convNotStarted: String get() = "У вас немає активної розмови! Почніть її командою /talk"
    
    override val groupMediaNotSupported: String get() = "Кілька зображень в одному повідомленні не підтримуються! Надсилайте по одному фото."
    
    override val generatingResp: String get() = "ШІ генерує відповідь, зачекайте ...."
    
    override val cancel: String get() = "Скасувати"
    
    override val cannotCancelResp: String get() = "Неможливо скасувати цю відповідь!"
    
    override val cancelled: String get() = "Відповідь скасовано!"
    
    override val respInProgress: String get() = "Потрібно зачекати, поки відповідь буде створена! Ви можете її скасувати, якщо хочете"
    
    override val thinkEnabled: String get() = "Ви увімкнули режим мислення. Щоб вимкнути, надішліть /cancel_think"
    
    override val thinkCancelled: String get() = "Ви вимкнули режим мислення."
    
    override val respCancelTry: String get() = "Немає чого скасовувати"
    
    override val commands: List<Comm> = listOf(CommUk(), CommUk2(), CommUk3(), CommUk4(), CommUk5())
    
    override val convAlreadyStarted: String get() = "У вас уже є активна розмова! Ви можете зупинити її командою /stop"
    
    override val convBegin: String get() = "Розмову розпочато, надсилайте повідомлення або фото (до 3 за раз). І терпляче чекайте відповіді ШІ!"
    
    override val convStop: String get() = "Розмову зупинено! Щоб почати знову, надішліть /talk"
    
    override val outOfTokens: String get() = "You have used up your tokens! Come back later."
}